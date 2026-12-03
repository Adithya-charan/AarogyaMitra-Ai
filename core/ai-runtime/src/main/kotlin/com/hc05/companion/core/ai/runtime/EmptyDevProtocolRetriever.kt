package com.hc05.companion.core.ai.runtime

import com.hc05.companion.core.ai.AssistantQuery
import com.hc05.companion.core.ai.ProtocolRetriever
import com.hc05.companion.core.ai.RetrievedProtocolChunk

/**
 * Placeholder retriever used in non-clinical development builds.
 * Always returns an empty list so the assistant never attaches fabricated citations.
 */
class EmptyDevProtocolRetriever : ProtocolRetriever {
    override suspend fun retrieveRelevantChunks(
        query: AssistantQuery,
        maxResults: Int
    ): List<RetrievedProtocolChunk> = emptyList()
}
