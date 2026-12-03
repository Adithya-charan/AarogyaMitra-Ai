package com.hc05.companion.core.ai.runtime

import com.hc05.companion.core.ai.AssistantQuery
import com.hc05.companion.core.ai.ProtocolRetriever
import com.hc05.companion.core.ai.RetrievalAssessment
import com.hc05.companion.core.ai.RetrievedProtocolChunk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlin.math.ln

data class RagTelemetrySnapshot(
    val verifiedChunkCount: Int = 0,
    val importedChunkCount: Int = 0,
    val estimatedIndexBytes: Int = 0,
    val hasSemanticVectors: Boolean = false,
    val lastRetrievalLatencyMs: Long = 0L
)

/**
 * Production offline hybrid retriever optimized for low-end Android CPUs and tight RAM:
 * - Pre-built immutable inverted index for sub-millisecond BM25 scoring.
 * - Section-title / protocol-code / section-ID exact boost.
 * - Optional dense Int8/Float32 cosine similarity fused via Reciprocal Rank Fusion (RRF).
 * - Strict context character budget (`maxTotalExcerptChars`) and insufficient-evidence rejection.
 */
class HybridProtocolRetriever(
    private val embeddingProvider: OfflineEmbeddingProvider? = null,
    initialVerifiedChunks: List<IndexedProtocolChunk> = emptyList(),
    private val minRelevanceThreshold: Float = DEFAULT_MIN_RELEVANCE_THRESHOLD,
    private val maxTotalExcerptChars: Int = DEFAULT_MAX_CONTEXT_EXCERPT_CHARS
) : ProtocolRetriever {

    private data class Posting(val docIndex: Int, val termFrequency: Int)

    private class IndexSnapshot(
        val verifiedChunks: List<IndexedProtocolChunk>,
        val importedChunks: List<IndexedProtocolChunk>,
        val corpus: List<IndexedProtocolChunk>,
        val avgDocLength: Float,
        val invertedIndex: Map<String, List<Posting>>,
        val titleTokenSets: List<Set<String>>,
        val hasVectors: Boolean,
        val estimatedBytes: Int
    )

    @Volatile
    private var snapshot: IndexSnapshot = buildSnapshot(initialVerifiedChunks, emptyList())

    private val _telemetry = MutableStateFlow(computeTelemetry(snapshot, 0L))
    val telemetry: StateFlow<RagTelemetrySnapshot> = _telemetry.asStateFlow()

    fun hasVerifiedCorpus(): Boolean = snapshot.verifiedChunks.isNotEmpty()
    fun hasAnyIndexedChunks(): Boolean = snapshot.corpus.isNotEmpty()

    fun replaceVerifiedCorpus(chunks: List<IndexedProtocolChunk>) {
        val next = buildSnapshot(
            verified = chunks.map { it.copy(isVerifiedOfficial = true) },
            imported = snapshot.importedChunks
        )
        snapshot = next
        _telemetry.value = computeTelemetry(next, _telemetry.value.lastRetrievalLatencyMs)
    }

    fun replaceImportedDocuments(docs: List<RawProtocolDocument>) {
        val chunked = docs.flatMap { SectionAwareProtocolChunker.chunkDocument(it, isVerifiedOfficial = false) }
        replaceImportedChunks(chunked)
    }

    fun replaceImportedChunks(chunks: List<IndexedProtocolChunk>) {
        val next = buildSnapshot(
            verified = snapshot.verifiedChunks,
            imported = chunks
        )
        snapshot = next
        _telemetry.value = computeTelemetry(next, _telemetry.value.lastRetrievalLatencyMs)
    }

    override suspend fun retrieveRelevantChunks(
        query: AssistantQuery,
        maxResults: Int
    ): List<RetrievedProtocolChunk> = retrieveWithAssessment(query, maxResults).chunks

    override suspend fun retrieveWithAssessment(
        query: AssistantQuery,
        maxResults: Int
    ): RetrievalAssessment = withContext(Dispatchers.Default) {
        val startNs = System.nanoTime()
        val current = snapshot
        val corpus = current.corpus
        if (corpus.isEmpty()) {
            val elapsedMs = (System.nanoTime() - startNs) / 1_000_000L
            _telemetry.value = computeTelemetry(current, elapsedMs)
            return@withContext RetrievalAssessment(
                chunks = emptyList(),
                hasSufficientEvidence = false,
                failureReason = "No offline protocol documents are currently indexed."
            )
        }

        val normalized = MultilingualQueryNormalizer.normalize(query.rawText)
        val substantiveQueryTokens = normalized.canonicalTokens
            .filter { it.length >= 2 && it !in STOPWORDS }
            .distinct()

        if (substantiveQueryTokens.isEmpty()) {
            val elapsedMs = (System.nanoTime() - startNs) / 1_000_000L
            _telemetry.value = computeTelemetry(current, elapsedMs)
            return@withContext RetrievalAssessment(
                chunks = emptyList(),
                hasSufficientEvidence = false,
                failureReason = "Query lacks specific clinical or protocol search terms."
            )
        }

        // 1. Sub-millisecond inverted-index BM25 scoring + exact heading/section boost
        val bm25Scores = FloatArray(corpus.size)
        val matchedTermCounts = IntArray(corpus.size)
        val n = corpus.size

        for (term in substantiveQueryTokens) {
            val postings = current.invertedIndex[term] ?: continue
            val df = postings.size
            val idf = ln(1.0 + (n - df + 0.5) / (df + 0.5)).toFloat()

            for (posting in postings) {
                val docIdx = posting.docIndex
                val dl = corpus[docIdx].tokens.size.toFloat()
                val num = posting.termFrequency * (BM25_K1 + 1f)
                val den = posting.termFrequency + BM25_K1 * (1f - BM25_B + BM25_B * (dl / maxOf(1f, current.avgDocLength)))
                val headingBoost = if (term in current.titleTokenSets[docIdx]) TITLE_MATCH_BOOST else 1f
                bm25Scores[docIdx] += idf * (num / den) * headingBoost
                matchedTermCounts[docIdx]++
            }
        }

        val bm25RankedIndices = bm25Scores.indices
            .filter { bm25Scores[it] > 0f }
            .sortedByDescending { bm25Scores[it] }

        // 2. Semantic cosine similarity when an offline embedding provider & vectors exist
        val semanticScores: FloatArray? = if (embeddingProvider != null && current.hasVectors) {
            val rawVec = runCatching { embeddingProvider.embed(normalized.normalizedLower) }.getOrNull()
            rawVec?.let { vec ->
                val normQuery = CompactVectorCodec.l2Normalize(vec)
                FloatArray(corpus.size) { idx ->
                    CompactVectorCodec.cosineSimilarity(normQuery, corpus[idx])
                }
            }
        } else {
            null
        }

        val semanticRankedIndices = semanticScores?.let { scores ->
            scores.indices.filter { scores[it] > SEMANTIC_MIN_COSINE }.sortedByDescending { scores[it] }
        }.orEmpty()

        // 3. Reciprocal Rank Fusion (RRF) with substantive-match guard
        val rrfScores = FloatArray(corpus.size)
        val k = 60f
        bm25RankedIndices.forEachIndexed { rank, docIdx ->
            rrfScores[docIdx] += 1f / (k + rank + 1)
        }
        semanticRankedIndices.forEachIndexed { rank, docIdx ->
            rrfScores[docIdx] += 1.2f / (k + rank + 1)
        }

        val candidateIndices = rrfScores.indices
            .filter { idx ->
                val meetsRrf = rrfScores[idx] >= minRelevanceThreshold
                val semanticScore = semanticScores?.get(idx) ?: 0f
                val hasStrongSemantic = semanticScore >= SEMANTIC_STRONG_FALLBACK
                val bm25 = bm25Scores[idx]
                val hasMeaningfulLexical = matchedTermCounts[idx] > 0 && bm25 >= MIN_SUBSTANTIVE_BM25
                meetsRrf && (hasMeaningfulLexical || hasStrongSemantic)
            }
            .sortedByDescending { rrfScores[it] }

        // 4. Context-budgeted selection to minimize small-LLM prompt tokens & latency
        val selected = mutableListOf<RetrievedProtocolChunk>()
        var accumulatedChars = 0
        for (idx in candidateIndices) {
            if (selected.size >= maxResults) break
            val chunk = corpus[idx]
            val excerptLen = chunk.citation.excerpt.length
            if (selected.isNotEmpty() && accumulatedChars + excerptLen > maxTotalExcerptChars) {
                continue
            }
            selected += RetrievedProtocolChunk(
                citation = chunk.citation,
                relevanceScore = rrfScores[idx]
            )
            accumulatedChars += excerptLen
        }

        val elapsedMs = (System.nanoTime() - startNs) / 1_000_000L
        _telemetry.value = computeTelemetry(current, elapsedMs)

        return@withContext if (selected.isEmpty()) {
            RetrievalAssessment(
                chunks = emptyList(),
                hasSufficientEvidence = false,
                failureReason = "Insufficient relevant protocol evidence found in offline corpus."
            )
        } else {
            RetrievalAssessment(
                chunks = selected,
                hasSufficientEvidence = true
            )
        }
    }

    private fun buildSnapshot(
        verified: List<IndexedProtocolChunk>,
        imported: List<IndexedProtocolChunk>
    ): IndexSnapshot {
        val corpus = verified + imported
        val totalTokens = corpus.sumOf { it.tokens.size }
        val avgDl = if (corpus.isEmpty()) 1f else totalTokens.toFloat() / corpus.size

        val invertedMap = HashMap<String, MutableList<Posting>>(totalTokens / 2 + 16)
        val titleSets = ArrayList<Set<String>>(corpus.size)

        corpus.forEachIndexed { docIdx, chunk ->
            titleSets += chunk.titleTokens.filter { it.length >= 2 }.toSet()
            val tfCounts = HashMap<String, Int>(chunk.tokens.size)
            for (tok in chunk.tokens) {
                if (tok.length >= 2 && tok !in STOPWORDS) {
                    tfCounts[tok] = (tfCounts[tok] ?: 0) + 1
                }
            }
            for ((term, tf) in tfCounts) {
                invertedMap.getOrPut(term) { ArrayList(2) }.add(Posting(docIdx, tf))
            }
        }

        return IndexSnapshot(
            verifiedChunks = verified,
            importedChunks = imported,
            corpus = corpus,
            avgDocLength = avgDl,
            invertedIndex = invertedMap,
            titleTokenSets = titleSets,
            hasVectors = corpus.any { it.int8Vector != null || it.floatVector != null },
            estimatedBytes = corpus.sumOf { it.estimatedMemoryBytes() }
        )
    }

    private fun computeTelemetry(state: IndexSnapshot, lastLatencyMs: Long): RagTelemetrySnapshot =
        RagTelemetrySnapshot(
            verifiedChunkCount = state.verifiedChunks.size,
            importedChunkCount = state.importedChunks.size,
            estimatedIndexBytes = state.estimatedBytes,
            hasSemanticVectors = state.hasVectors,
            lastRetrievalLatencyMs = lastLatencyMs
        )

    companion object {
        const val DEFAULT_MIN_RELEVANCE_THRESHOLD = 0.012f
        const val DEFAULT_MAX_CONTEXT_EXCERPT_CHARS = 1_100
        private const val BM25_K1 = 1.5f
        private const val BM25_B = 0.75f
        private const val TITLE_MATCH_BOOST = 1.35f
        private const val MIN_SUBSTANTIVE_BM25 = 0.45f
        private const val SEMANTIC_MIN_COSINE = 0.25f
        private const val SEMANTIC_STRONG_FALLBACK = 0.45f

        private val STOPWORDS = setOf(
            "the", "and", "for", "with", "that", "this", "from", "what", "when", "where",
            "how", "are", "was", "were", "have", "has", "can", "will", "should", "into",
            "about", "does", "not", "all", "per", "any", "give", "take", "tell", "show",
            "check", "find", "help", "advice", "info", "please", "want", "need", "use",
            "using", "may", "must", "could", "would", "also", "only", "which", "during",
            "within", "every", "each", "more", "than", "then", "them", "they", "their"
        )
    }
}
