package com.hc05.companion.core.ai.nativeengine

data class TrustedModelSpec(
    val id: String,
    val displayName: String,
    val fileName: String,
    val expectedSizeBytes: Long,
    val expectedSha256: String? = null,
    val sourceRepoUrl: String,
    val downloadUrl: String
)

object LocalModelCatalog {
    val GEMMA_3_1B_IT_INT4 = TrustedModelSpec(
        id = "gemma3-1b-it-int4",
        displayName = "Gemma 3 1B IT (INT4)",
        fileName = "gemma3-1b-it-int4.litertlm",
        expectedSizeBytes = 584_417_280L, // Verified Hugging Face LFS byte count (~557.3 MB)
        expectedSha256 = null,
        sourceRepoUrl = "https://huggingface.co/litert-community/Gemma3-1B-IT",
        downloadUrl = "https://huggingface.co/litert-community/Gemma3-1B-IT/resolve/main/gemma3-1b-it-int4.litertlm"
    )
}
