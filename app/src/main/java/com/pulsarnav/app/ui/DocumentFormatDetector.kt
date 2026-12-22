package com.pulsarnav.app.ui

import java.io.File
import java.util.Locale

data class DetectedDocumentFormat(
    val extension: String,
    val mimeType: String
)

/**
 * Determines true document format from magic bytes first, then display name and MIME type.
 */
object DocumentFormatDetector {

    private val PDF_MAGIC = byteArrayOf(0x25, 0x50, 0x44, 0x46, 0x2D) // %PDF-
    private val PNG_MAGIC = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47) // .PNG
    private val JPEG_MAGIC = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte())

    fun detectFromBytesAndHints(
        headerBytes: ByteArray,
        displayName: String? = null,
        mimeType: String? = null
    ): DetectedDocumentFormat {
        detectByMagicBytes(headerBytes)?.let { return it }

        val extFromName = displayName
            ?.substringAfterLast('.', "")
            ?.trim()
            ?.lowercase(Locale.US)
        when (extFromName) {
            "pdf" -> return DetectedDocumentFormat("pdf", "application/pdf")
            "png" -> return DetectedDocumentFormat("png", "image/png")
            "webp" -> return DetectedDocumentFormat("webp", "image/webp")
            "jpg", "jpeg" -> return DetectedDocumentFormat("jpg", "image/jpeg")
        }

        val normalizedMime = mimeType?.trim()?.lowercase(Locale.US).orEmpty()
        return when {
            normalizedMime.contains("pdf") -> DetectedDocumentFormat("pdf", "application/pdf")
            normalizedMime.contains("png") -> DetectedDocumentFormat("png", "image/png")
            normalizedMime.contains("webp") -> DetectedDocumentFormat("webp", "image/webp")
            normalizedMime.contains("jpeg") || normalizedMime.contains("jpg") ->
                DetectedDocumentFormat("jpg", "image/jpeg")
            else -> DetectedDocumentFormat("jpg", "image/jpeg")
        }
    }

    fun detectFileFormat(file: File): DetectedDocumentFormat {
        val header = ByteArray(16)
        val bytesRead = try {
            file.inputStream().use { it.read(header) }.coerceAtLeast(0)
        } catch (_: Exception) {
            0
        }
        return detectFromBytesAndHints(
            headerBytes = header.copyOf(bytesRead),
            displayName = file.name,
            mimeType = null
        )
    }

    internal fun detectByMagicBytes(bytes: ByteArray): DetectedDocumentFormat? {
        if (startsWith(bytes, PDF_MAGIC)) {
            return DetectedDocumentFormat("pdf", "application/pdf")
        }
        // Some PDF generators prepend a UTF-8 BOM or whitespace before %PDF-
        if (bytes.size >= 8) {
            val headerAscii = String(bytes, 0, minOf(bytes.size, 32), Charsets.US_ASCII)
            if (headerAscii.contains("%PDF-")) {
                return DetectedDocumentFormat("pdf", "application/pdf")
            }
        }
        if (startsWith(bytes, PNG_MAGIC)) {
            return DetectedDocumentFormat("png", "image/png")
        }
        if (startsWith(bytes, JPEG_MAGIC)) {
            return DetectedDocumentFormat("jpg", "image/jpeg")
        }
        if (bytes.size >= 12 &&
            bytes[0] == 'R'.code.toByte() &&
            bytes[1] == 'I'.code.toByte() &&
            bytes[2] == 'F'.code.toByte() &&
            bytes[3] == 'F'.code.toByte() &&
            bytes[8] == 'W'.code.toByte() &&
            bytes[9] == 'E'.code.toByte() &&
            bytes[10] == 'B'.code.toByte() &&
            bytes[11] == 'P'.code.toByte()
        ) {
            return DetectedDocumentFormat("webp", "image/webp")
        }
        return null
    }

    private fun startsWith(data: ByteArray, prefix: ByteArray): Boolean {
        if (data.size < prefix.size) return false
        for (i in prefix.indices) {
            if (data[i] != prefix[i]) return false
        }
        return true
    }
}
