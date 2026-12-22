package com.pulsarnav.app.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class DocumentFormatDetectorTest {

    @Test
    fun detectFromBytesAndHints_identifiesPdfDespiteOctetStreamOrWrongExtension() {
        val pdfHeader = "%PDF-1.7\n...".toByteArray(Charsets.US_ASCII)
        val detected = DocumentFormatDetector.detectFromBytesAndHints(
            headerBytes = pdfHeader,
            displayName = "rc_document.bin",
            mimeType = "application/octet-stream"
        )
        assertEquals("pdf", detected.extension)
        assertEquals("application/pdf", detected.mimeType)
    }

    @Test
    fun detectFromBytesAndHints_identifiesPngJpegWebpByMagicBytes() {
        val png = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A)
        assertEquals("png", DocumentFormatDetector.detectFromBytesAndHints(png).extension)

        val jpg = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte())
        assertEquals("jpg", DocumentFormatDetector.detectFromBytesAndHints(jpg).extension)

        val webp = "RIFF1234WEBP".toByteArray(Charsets.US_ASCII)
        assertEquals("webp", DocumentFormatDetector.detectFromBytesAndHints(webp).extension)
    }

    @Test
    fun detectFromBytesAndHints_fallsBackToDisplayNameAndMime() {
        val unknown = byteArrayOf(0x01, 0x02, 0x03)
        assertEquals(
            "pdf",
            DocumentFormatDetector.detectFromBytesAndHints(
                headerBytes = unknown,
                displayName = "insurance.PDF",
                mimeType = "application/octet-stream"
            ).extension
        )
        assertEquals(
            "pdf",
            DocumentFormatDetector.detectFromBytesAndHints(
                headerBytes = unknown,
                displayName = null,
                mimeType = "application/pdf"
            ).extension
        )
    }
}
