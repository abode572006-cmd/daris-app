package com.example.data.files

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import com.example.data.local.BookEntity
import com.example.data.local.BookPageEntity
import com.example.data.local.BookSourceType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

data class ImportedBookPayload(
    val book: BookEntity,
    val pages: List<BookPageEntity>
)

class DocumentImporter(private val context: Context) {

    suspend fun importDocument(
        uri: Uri,
        roundLength: Int,
        folderId: Long? = null
    ): Result<ImportedBookPayload> = withContext(Dispatchers.IO) {
        try {
            val fileName = resolveDisplayName(uri) ?: "كتاب_مستورد"
            val mimeType = context.contentResolver.getType(uri).orEmpty().lowercase()
            val isPdf = mimeType.contains("pdf") || fileName.endsWith(".pdf", ignoreCase = true)

            val booksDir = File(context.filesDir, "books").apply { mkdirs() }
            val safeName = "${System.currentTimeMillis()}_${fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")}"
            val destFile = File(booksDir, safeName)

            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext Result.failure(IllegalStateException("تعذر قراءة الملف المختار."))

            val cleanTitle = fileName
                .substringBeforeLast('.')
                .replace('_', ' ')
                .ifBlank { "كتاب مستورد" }

            if (isPdf) {
                val pageCount = countPdfPages(destFile)
                if (pageCount <= 0) {
                    destFile.delete()
                    return@withContext Result.failure(IllegalStateException("ملف PDF فارغ أو غير مدعوم."))
                }
                val book = BookEntity(
                    title = cleanTitle,
                    author = "ملف PDF مستورد",
                    sourceType = BookSourceType.PDF.name,
                    localFilePath = destFile.absolutePath,
                    folderId = folderId,
                    totalPages = pageCount,
                    currentPage = 1,
                    roundLength = roundLength
                )
                // Create empty/placeholder page entries that can be edited or OCR-extracted via AI
                val pages = (1..pageCount).map { pageNum ->
                    BookPageEntity(
                        bookId = 0,
                        pageNumber = pageNum,
                        textContent = ""
                    )
                }
                Result.success(ImportedBookPayload(book, pages))
            } else {
                val rawText = destFile.readText(Charsets.UTF_8)
                val splitPages = splitTextIntoPages(rawText)
                val book = BookEntity(
                    title = cleanTitle,
                    author = "ملف نصي مستورد",
                    sourceType = BookSourceType.TXT.name,
                    localFilePath = destFile.absolutePath,
                    folderId = folderId,
                    totalPages = splitPages.size,
                    currentPage = 1,
                    roundLength = roundLength
                )
                val pages = splitPages.mapIndexed { idx, pageText ->
                    BookPageEntity(
                        bookId = 0,
                        pageNumber = idx + 1,
                        textContent = pageText
                    )
                }
                Result.success(ImportedBookPayload(book, pages))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun deleteImportedFile(filePath: String?) {
        if (filePath.isNullOrBlank()) return
        val booksDir = File(context.filesDir, "books").canonicalFile
        val candidate = File(filePath).canonicalFile
        if (candidate.parentFile == booksDir && candidate.exists()) {
            candidate.delete()
        }
    }

    private fun countPdfPages(file: File): Int {
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                renderer.pageCount
            }
        }
    }

    private fun splitTextIntoPages(raw: String, maxCharsPerPage: Int = 1100): List<String> {
        val cleaned = raw.replace("\r\n", "\n").trim()
        if (cleaned.isEmpty()) return listOf("ملف فارغ.")
        val paragraphs = cleaned.split(Regex("\n\\s*\n"))
        val pages = mutableListOf<String>()
        val current = StringBuilder()

        for (para in paragraphs) {
            val trimmed = para.trim()
            if (trimmed.isEmpty()) continue
            if (current.isNotEmpty() && current.length + trimmed.length + 2 > maxCharsPerPage) {
                pages.add(current.toString().trim())
                current.clear()
            }
            if (trimmed.length > maxCharsPerPage) {
                var start = 0
                while (start < trimmed.length) {
                    val end = (start + maxCharsPerPage).coerceAtMost(trimmed.length)
                    if (current.isNotEmpty()) {
                        pages.add(current.toString().trim())
                        current.clear()
                    }
                    pages.add(trimmed.substring(start, end).trim())
                    start = end
                }
            } else {
                if (current.isNotEmpty()) current.append("\n\n")
                current.append(trimmed)
            }
        }
        if (current.isNotEmpty()) {
            pages.add(current.toString().trim())
        }
        return pages.ifEmpty { listOf(cleaned) }
    }

    private fun resolveDisplayName(uri: Uri): String? {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) return cursor.getString(idx)
                }
            }
        return uri.lastPathSegment
    }
}

object PdfPageRendererHelper {
    suspend fun renderPdfPage(
        filePath: String,
        pageIndexZeroBased: Int,
        targetWidth: Int = 1200
    ): Bitmap? = withContext(Dispatchers.IO) {
        val file = File(filePath)
        if (!file.exists()) return@withContext null
        runCatching {
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    if (pageIndexZeroBased !in 0 until renderer.pageCount) return@use null
                    renderer.openPage(pageIndexZeroBased).use { page ->
                        val scale = targetWidth.toFloat() / page.width.coerceAtLeast(1)
                        val width = targetWidth
                        val height = (page.height * scale).toInt().coerceAtLeast(1)
                        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                        bitmap.eraseColor(Color.WHITE)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bitmap
                    }
                }
            }
        }.getOrNull()
    }
}
