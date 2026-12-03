package com.hc05.companion.core.ai.runtime

import com.hc05.companion.core.ai.ProtocolCitation
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.InputStream
import kotlin.math.abs
import kotlin.math.sqrt

data class RawProtocolDocument(
    val protocolId: String,
    val protocolCode: String,
    val documentTitle: String,
    val sourceLabel: String,
    val rawContent: String
)

data class IndexedProtocolChunk(
    val citation: ProtocolCitation,
    val sectionId: String,
    val tokens: List<String>,
    val titleTokens: List<String> = emptyList(),
    val isVerifiedOfficial: Boolean = false,
    val floatVector: FloatArray? = null,
    val int8Vector: ByteArray? = null,
    val int8Scale: Float = 0f
) {
    fun estimatedMemoryBytes(): Int {
        val textBytes = (
            citation.documentTitle.length +
                citation.sectionTitle.length +
                citation.excerpt.length +
                citation.sourceLabel.length +
                (citation.pageReference?.length ?: 0)
            ) * 2
        val tokenBytes = (tokens.size + titleTokens.size) * 24
        val vecBytes = (floatVector?.size ?: 0) * 4 + (int8Vector?.size ?: 0)
        return textBytes + tokenBytes + vecBytes
    }
}

sealed interface DocumentExtractionResult {
    data class Success(val text: String, val detectedPages: Int) : DocumentExtractionResult
    data class UnsupportedOrEmpty(val reason: String) : DocumentExtractionResult
}

/**
 * Pluggable offline embedding interface ready for a supplied local embedding model
 * (e.g., ONNX/LiteRT/MediaPipe/precomputed offline index).
 */
interface OfflineEmbeddingProvider {
    val modelId: String
    val dimensions: Int
    suspend fun embed(text: String): FloatArray
}

/**
 * Pure-Kotlin local document text extractor supporting UTF-8 text/Markdown/JSON/CSV files
 * and basic uncompressed PDF text streams while strictly rejecting compressed/scanned binary
 * PDFs so corrupt bytes never enter the RAG index.
 */
object LocalProtocolTextExtractor {

    private const val MAX_DOCUMENT_CHARS = 512_000
    private val PDF_LITERAL_REGEX = Regex("""\(((?:\\.|[^\\()])*)\)\s*Tj""")
    private val PDF_ARRAY_REGEX = Regex("""\[(.*?)\]\s*TJ""", RegexOption.DOT_MATCHES_ALL)
    private val PDF_PAGE_MARKER = Regex("""/Type\s*/Page\b""")

    fun extractFromStream(
        fileName: String,
        inputStream: InputStream
    ): DocumentExtractionResult {
        val bytes = inputStream.readBytes()
        return extractFromBytes(fileName, bytes)
    }

    fun extractFromBytes(
        fileName: String,
        bytes: ByteArray
    ): DocumentExtractionResult {
        if (bytes.isEmpty()) {
            return DocumentExtractionResult.UnsupportedOrEmpty("Selected file is empty.")
        }

        val isPdfByHeader = bytes.size >= 4 &&
            bytes[0] == '%'.code.toByte() &&
            bytes[1] == 'P'.code.toByte() &&
            bytes[2] == 'D'.code.toByte() &&
            bytes[3] == 'F'.code.toByte()

        if (isPdfByHeader || fileName.lowercase().endsWith(".pdf")) {
            return extractUncompressedPdfText(bytes)
        }

        // Guard against arbitrary binary files (images/archives/executables)
        val sampleSize = minOf(bytes.size, 2048)
        var nullByteCount = 0
        for (i in 0 until sampleSize) {
            if (bytes[i] == 0.toByte()) nullByteCount++
        }
        if (nullByteCount > 2) {
            return DocumentExtractionResult.UnsupportedOrEmpty(
                "Binary file format is unsupported for direct text ingestion."
            )
        }

        val rawText = bytes.toString(Charsets.UTF_8)
            .removePrefix("\uFEFF")
            .take(MAX_DOCUMENT_CHARS)
            .trim()

        if (rawText.isBlank()) {
            return DocumentExtractionResult.UnsupportedOrEmpty("Document contains no readable text.")
        }

        val pageBreaks = rawText.count { it == '\u000C' } + 1
        return DocumentExtractionResult.Success(text = rawText, detectedPages = pageBreaks)
    }

    private fun extractUncompressedPdfText(bytes: ByteArray): DocumentExtractionResult {
        val latin = String(bytes, Charsets.ISO_8859_1)
        val out = StringBuilder()
        var currentPage = 1

        val blocks = latin.split(PDF_PAGE_MARKER)
        for ((idx, block) in blocks.withIndex()) {
            val literals = mutableListOf<String>()
            for (m in PDF_LITERAL_REGEX.findAll(block)) {
                val decoded = unescapePdfLiteral(m.groupValues[1]).trim()
                if (decoded.isNotEmpty()) literals += decoded
            }
            for (arr in PDF_ARRAY_REGEX.findAll(block)) {
                val inner = arr.groupValues[1]
                val joined = StringBuilder()
                for (lit in Regex("""\(((?:\\.|[^\\()])*)\)""").findAll(inner)) {
                    joined.append(unescapePdfLiteral(lit.groupValues[1]))
                }
                val s = joined.toString().trim()
                if (s.isNotEmpty()) literals += s
            }
            if (literals.isNotEmpty()) {
                if (idx > 0) currentPage++
                out.appendLine("--- Page $currentPage ---")
                literals.forEach { out.appendLine(it) }
            }
        }

        val extracted = out.toString().take(MAX_DOCUMENT_CHARS).trim()
        val hasReadableWords = Regex("""[\p{L}]{3,}""").containsMatchIn(extracted)
        return if (!hasReadableWords) {
            DocumentExtractionResult.UnsupportedOrEmpty(
                "Compressed or scanned PDF cannot be parsed without a PDF/OCR extractor. Supply plain text (.txt/.md) or extracted text."
            )
        } else {
            DocumentExtractionResult.Success(text = extracted, detectedPages = currentPage)
        }
    }

    private fun unescapePdfLiteral(raw: String): String =
        raw.replace("\\(", "(")
            .replace("\\)", ")")
            .replace("\\\\", "\\")
            .replace("\\n", "\n")
            .replace("\\r", "")
            .replace("\\t", " ")
}

/**
 * Parses official protocol documents into section-aware bounded chunks while preserving
 * exact document titles, section identifiers, page references, clinical numbers, and source labels.
 */
object SectionAwareProtocolChunker {

    private val MARKDOWN_HEADING_REGEX = Regex("""^(#{1,4})\s+(.+)$""")
    private val SECTION_PREFIX_REGEX = Regex(
        """^(?:Section\s+[A-Za-z0-9._-]+\s*[:\-–].+|\[[A-Z]{2,10}-\d+(?:\.\d+)?\]\s*.+|\d+(?:\.\d+){1,3}\s+[A-Z\u0900-\u097F\u0C00-\u0C7F].+)$""",
        RegexOption.IGNORE_CASE
    )
    private val PAGE_LINE_REGEX = Regex(
        """^(?:[-=]{2,}\s*)?(?:\[?\s*(?:Page|Pg\.?|P\.?)\s*(\d+)(?:\s*(?:/|of)\s*\d+)?\s*\]?)(?:\s*[-=]{2,})?$""",
        RegexOption.IGNORE_CASE
    )
    private val INLINE_PAGE_TAG_REGEX = Regex("""\[\s*Page\s*(\d+)\s*\]""", RegexOption.IGNORE_CASE)
    private val SECTION_ID_REGEX = Regex("""\b((?:[A-Za-z]{2,10}-)+\d+(?:\.\d+)*|\d+(?:\.\d+)+)\b""")

    private data class SectionBuffer(
        val heading: String,
        val startPage: Int,
        var endPage: Int,
        val body: StringBuilder
    )

    fun chunkDocument(
        doc: RawProtocolDocument,
        maxChunkChars: Int = 520,
        isVerifiedOfficial: Boolean = false
    ): List<IndexedProtocolChunk> {
        val rawNormalized = doc.rawContent
            .replace("\r\n", "\n")
            .replace("\u000C", "\n\u000C\n")

        val lines = rawNormalized.lines()
        val sections = mutableListOf<SectionBuffer>()
        var currentPage = 1
        var hasExplicitPageMarkers = rawNormalized.contains('\u000C') ||
            INLINE_PAGE_TAG_REGEX.containsMatchIn(rawNormalized)

        var currentHeading = doc.documentTitle
        var currentStartPage = currentPage
        var currentEndPage = currentPage
        var currentBody = StringBuilder()

        for (rawLine in lines) {
            val trimmed = rawLine.trim()
            if (trimmed == "\u000C") {
                currentPage++
                hasExplicitPageMarkers = true
                continue
            }

            val pageLineMatch = PAGE_LINE_REGEX.matchEntire(trimmed)
            if (pageLineMatch != null) {
                currentPage = pageLineMatch.groupValues[1].toIntOrNull() ?: (currentPage + 1)
                hasExplicitPageMarkers = true
                if (currentBody.isBlank()) {
                    currentStartPage = currentPage
                    currentEndPage = currentPage
                }
                continue
            }

            val mdMatch = MARKDOWN_HEADING_REGEX.matchEntire(trimmed)
            val isHeading = mdMatch != null || SECTION_PREFIX_REGEX.matches(trimmed)
            if (isHeading) {
                if (currentBody.isNotBlank()) {
                    sections += SectionBuffer(currentHeading, currentStartPage, currentEndPage, currentBody)
                }
                val headingText = mdMatch?.groupValues?.get(2)?.trim() ?: trimmed
                val inlinePage = INLINE_PAGE_TAG_REGEX.find(headingText)?.groupValues?.get(1)?.toIntOrNull()
                if (inlinePage != null) {
                    currentPage = inlinePage
                    hasExplicitPageMarkers = true
                }
                currentHeading = headingText
                currentStartPage = currentPage
                currentEndPage = currentPage
                currentBody = StringBuilder()
                continue
            }

            if (trimmed.isNotEmpty() || currentBody.isNotEmpty()) {
                val inlinePage = INLINE_PAGE_TAG_REGEX.find(trimmed)?.groupValues?.get(1)?.toIntOrNull()
                if (inlinePage != null) {
                    currentPage = inlinePage
                    hasExplicitPageMarkers = true
                }
                if (currentBody.isBlank()) {
                    currentStartPage = currentPage
                }
                currentEndPage = currentPage
                currentBody.appendLine(rawLine.trimEnd())
            }
        }

        if (currentBody.isNotBlank()) {
            sections += SectionBuffer(currentHeading, currentStartPage, currentEndPage, currentBody)
        }
        if (sections.isEmpty() && doc.rawContent.isNotBlank()) {
            sections += SectionBuffer(doc.documentTitle, 1, currentPage, StringBuilder(doc.rawContent.trim()))
        }

        val chunks = mutableListOf<IndexedProtocolChunk>()
        var partCounter = 1

        for (section in sections) {
            val body = section.body.toString().trim()
            if (body.isEmpty()) continue
            val sectionId = SECTION_ID_REGEX.find(section.heading)?.value ?: "${doc.protocolCode}-S$partCounter"
            val pageRef = if (hasExplicitPageMarkers) {
                if (section.startPage == section.endPage) {
                    "Page ${section.startPage}"
                } else {
                    "Pages ${section.startPage}-${section.endPage}"
                }
            } else {
                null
            }

            val pieces = splitRespectingParagraphs(body, maxChunkChars)
            for (piece in pieces) {
                val excerptText = piece.trim()
                val titleTokens = MultilingualQueryNormalizer
                    .normalize("${doc.documentTitle} ${doc.protocolCode} $sectionId ${section.heading}")
                    .canonicalTokens
                val normalized = MultilingualQueryNormalizer
                    .normalize("${doc.documentTitle} ${section.heading}\n$excerptText")

                val citation = ProtocolCitation(
                    protocolId = doc.protocolId,
                    protocolCode = doc.protocolCode,
                    sectionTitle = section.heading,
                    excerpt = excerptText,
                    sourceLabel = doc.sourceLabel,
                    documentTitle = doc.documentTitle,
                    sectionId = sectionId,
                    pageReference = pageRef
                )
                chunks += IndexedProtocolChunk(
                    citation = citation,
                    sectionId = sectionId,
                    tokens = normalized.canonicalTokens,
                    titleTokens = titleTokens,
                    isVerifiedOfficial = isVerifiedOfficial
                )
                partCounter++
            }
        }
        return chunks
    }

    private fun splitRespectingParagraphs(text: String, maxChars: Int): List<String> {
        if (text.length <= maxChars) return listOf(text)
        val paragraphs = text.split(Regex("""\n{1,}""")).filter { it.isNotBlank() }
        val results = mutableListOf<String>()
        var current = StringBuilder()

        for (para in paragraphs) {
            val trimmed = para.trim()
            if (current.isNotEmpty() && current.length + 1 + trimmed.length > maxChars) {
                results += current.toString().trim()
                current = StringBuilder()
            }
            if (trimmed.length > maxChars) {
                if (current.isNotEmpty()) {
                    results += current.toString().trim()
                    current = StringBuilder()
                }
                var start = 0
                while (start < trimmed.length) {
                    var end = minOf(trimmed.length, start + maxChars)
                    if (end < trimmed.length) {
                        val lastSpace = trimmed.lastIndexOf(' ', end)
                        if (lastSpace > start + (maxChars / 2)) {
                            end = lastSpace
                        }
                    }
                    results += trimmed.substring(start, end).trim()
                    start = end
                }
            } else {
                if (current.isNotEmpty()) current.append('\n')
                current.append(trimmed)
            }
        }
        if (current.isNotEmpty()) results += current.toString().trim()
        return results
    }
}

/**
 * Compact vector utilities using L2 normalization and optional Int8 scalar quantization
 * (~4x smaller RAM footprint vs Float32 for low-end Android devices).
 */
object CompactVectorCodec {
    private const val BINARY_MAGIC = 0x48433035 // "HC05"
    private const val BINARY_VERSION_V1 = 1
    private const val BINARY_VERSION_V2 = 2

    fun l2Normalize(vec: FloatArray): FloatArray {
        var normSq = 0.0
        for (v in vec) normSq += v * v
        val norm = sqrt(normSq).toFloat()
        if (norm <= 1e-8f) return vec.copyOf()
        return FloatArray(vec.size) { i -> vec[i] / norm }
    }

    fun quantizeToInt8(normalized: FloatArray): Pair<ByteArray, Float> {
        var maxAbs = 0f
        for (v in normalized) {
            val a = abs(v)
            if (a > maxAbs) maxAbs = a
        }
        val scale = if (maxAbs > 1e-8f) maxAbs / 127f else 1f
        val quantized = ByteArray(normalized.size) { i ->
            (normalized[i] / scale).toInt().coerceIn(-127, 127).toByte()
        }
        return quantized to scale
    }

    fun cosineSimilarity(queryNorm: FloatArray, chunk: IndexedProtocolChunk): Float {
        val int8 = chunk.int8Vector
        if (int8 != null && int8.size == queryNorm.size) {
            var dot = 0f
            for (i in queryNorm.indices) {
                dot += queryNorm[i] * int8[i].toInt()
            }
            return (dot * chunk.int8Scale).coerceIn(-1f, 1f)
        }
        val fVec = chunk.floatVector
        if (fVec != null && fVec.size == queryNorm.size) {
            var dot = 0f
            for (i in queryNorm.indices) {
                dot += queryNorm[i] * fVec[i]
            }
            return dot.coerceIn(-1f, 1f)
        }
        return 0f
    }

    /**
     * Serializes indexed chunks + Int8 quantized embeddings into a compact offline binary index.
     */
    fun encodeCompactBinary(chunks: List<IndexedProtocolChunk>, dimensions: Int): ByteArray {
        val baos = ByteArrayOutputStream()
        DataOutputStream(baos).use { out ->
            out.writeInt(BINARY_MAGIC)
            out.writeInt(BINARY_VERSION_V2)
            out.writeInt(dimensions)
            out.writeInt(chunks.size)
            for (chunk in chunks) {
                out.writeUTF(chunk.citation.protocolId)
                out.writeUTF(chunk.citation.protocolCode)
                out.writeUTF(chunk.citation.documentTitle)
                out.writeUTF(chunk.sectionId)
                out.writeUTF(chunk.citation.sectionTitle)
                out.writeUTF(chunk.citation.pageReference.orEmpty())
                out.writeUTF(chunk.citation.excerpt)
                out.writeUTF(chunk.citation.sourceLabel)
                out.writeBoolean(chunk.isVerifiedOfficial)
                val qVec = chunk.int8Vector
                    ?: chunk.floatVector?.let { quantizeToInt8(l2Normalize(it)).first }
                val scale = if (chunk.int8Vector != null) {
                    chunk.int8Scale
                } else {
                    chunk.floatVector?.let { quantizeToInt8(l2Normalize(it)).second } ?: 0f
                }
                if (qVec != null && qVec.size == dimensions) {
                    out.writeBoolean(true)
                    out.writeFloat(scale)
                    out.write(qVec)
                } else {
                    out.writeBoolean(false)
                }
            }
        }
        return baos.toByteArray()
    }

    fun decodeCompactBinary(bytes: ByteArray): List<IndexedProtocolChunk> {
        DataInputStream(ByteArrayInputStream(bytes)).use { inp ->
            val magic = inp.readInt()
            require(magic == BINARY_MAGIC) { "Invalid HC05 vector index magic header" }
            val version = inp.readInt()
            require(version == BINARY_VERSION_V1 || version == BINARY_VERSION_V2) {
                "Unsupported vector index version $version"
            }
            val dimensions = inp.readInt()
            val count = inp.readInt()
            val result = ArrayList<IndexedProtocolChunk>(count)
            repeat(count) {
                val protocolId = inp.readUTF()
                val protocolCode = inp.readUTF()
                val documentTitle = if (version >= BINARY_VERSION_V2) inp.readUTF() else ""
                val sectionId = inp.readUTF()
                val sectionTitle = inp.readUTF()
                val pageRef = if (version >= BINARY_VERSION_V2) inp.readUTF().ifBlank { null } else null
                val excerpt = inp.readUTF()
                val sourceLabel = inp.readUTF()
                val isVerified = if (version >= BINARY_VERSION_V2) inp.readBoolean() else false
                val hasVec = inp.readBoolean()
                var scale = 0f
                var qVec: ByteArray? = null
                if (hasVec) {
                    scale = inp.readFloat()
                    qVec = ByteArray(dimensions)
                    inp.readFully(qVec)
                }
                val citation = ProtocolCitation(
                    protocolId = protocolId,
                    protocolCode = protocolCode,
                    sectionTitle = sectionTitle,
                    excerpt = excerpt,
                    sourceLabel = sourceLabel,
                    documentTitle = documentTitle,
                    sectionId = sectionId,
                    pageReference = pageRef
                )
                val titleTokens = MultilingualQueryNormalizer
                    .normalize("$documentTitle $protocolCode $sectionId $sectionTitle")
                    .canonicalTokens
                val tokens = MultilingualQueryNormalizer.normalize("$documentTitle $sectionTitle\n$excerpt").canonicalTokens
                result += IndexedProtocolChunk(
                    citation = citation,
                    sectionId = sectionId,
                    tokens = tokens,
                    titleTokens = titleTokens,
                    isVerifiedOfficial = isVerified,
                    int8Vector = qVec,
                    int8Scale = scale
                )
            }
            return result
        }
    }
}
