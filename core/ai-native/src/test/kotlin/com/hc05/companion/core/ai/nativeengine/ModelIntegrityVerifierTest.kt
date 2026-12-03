package com.hc05.companion.core.ai.nativeengine

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelIntegrityVerifierTest {

    @Test
    fun sizeValidation_enforcesExactPositiveExpectedBytes() {
        val expected = LocalModelCatalog.GEMMA_3_1B_IT_INT4.expectedSizeBytes
        assertTrue(ModelIntegrityVerifier.isSizeValid(expected, expected))
        assertFalse(ModelIntegrityVerifier.isSizeValid(0L, expected))
        assertFalse(ModelIntegrityVerifier.isSizeValid(expected - 1L, expected))
        assertFalse(ModelIntegrityVerifier.isSizeValid(expected + 1024L, expected))
    }

    @Test
    fun storageValidation_enforcesModelPlusSafetyMargin() {
        val modelBytes = LocalModelCatalog.GEMMA_3_1B_IT_INT4.expectedSizeBytes
        val margin = LocalModelInstaller.STORAGE_SAFETY_MARGIN_BYTES
        assertFalse(ModelIntegrityVerifier.hasSufficientStorage(modelBytes, modelBytes))
        assertFalse(ModelIntegrityVerifier.hasSufficientStorage(modelBytes + margin - 1L, modelBytes))
        assertTrue(ModelIntegrityVerifier.hasSufficientStorage(modelBytes + margin, modelBytes))
    }
}
