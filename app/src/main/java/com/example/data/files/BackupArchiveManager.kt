package com.example.data.files

import android.content.Context
import android.net.Uri
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import java.util.UUID

/**
 * Portable backup archive: database JSON plus the actual imported documents.
 * Archive paths are relative and are never trusted as filesystem destinations.
 */
data class PreparedBackupImport(
    val json: String,
    val importedFiles: List<File>
)

object BackupArchiveManager {
    private const val JSON_ENTRY = "backup.json"
    private const val ASSET_PREFIX = "assets/books/"
    private const val MAX_ARCHIVE_BYTES = 512L * 1024L * 1024L
    private const val MAX_ARCHIVE_ENTRIES = 10_000

    fun export(context: Context, uri: Uri, rawJson: String) {
        val root = JSONObject(rawJson)
        val books = root.getJSONArray("books")
        val assets = mutableListOf<Pair<String, File>>()

        for (index in 0 until books.length()) {
            val book = books.getJSONObject(index)
            if (book.isNull("localFilePath")) {
                require(book.optString("sourceType") == "BUILTIN") {
                    "الكتاب «${book.optString("title")}» لا يملك ملفاً محلياً قابلاً للنسخ الاحتياطي."
                }
                continue
            }
            val source = File(book.getString("localFilePath"))
            require(source.isFile && source.canRead()) {
                "تعذر العثور على ملف الكتاب «${book.optString("title")}». لم تُنشأ نسخة ناقصة."
            }
            val entryName = ASSET_PREFIX + book.getLong("id") + "_" +
                source.name.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            book.put("localFilePath", entryName)
            assets += entryName to source
        }

        val jsonBytes = root.toString(2).toByteArray(Charsets.UTF_8)
        val totalBytes = jsonBytes.size.toLong() + assets.sumOf { it.second.length() }
        require(totalBytes <= MAX_ARCHIVE_BYTES) {
            "حجم ملفات الكتب والبيانات يتجاوز 512 ميغابايت؛ لم تُنشأ نسخة احتياطية ناقصة."
        }
        val output = context.contentResolver.openOutputStream(uri)
            ?: error("تعذر فتح ملف النسخة الاحتياطية للحفظ.")
        ZipOutputStream(output.buffered()).use { zip ->
            zip.putNextEntry(ZipEntry(JSON_ENTRY))
            zip.write(jsonBytes)
            zip.closeEntry()
            assets.forEach { (entryName, file) ->
                zip.putNextEntry(ZipEntry(entryName))
                FileInputStream(file).use { input -> input.copyTo(zip) }
                zip.closeEntry()
            }
        }
    }

    fun import(context: Context, uri: Uri): PreparedBackupImport {
        val staging = File(context.cacheDir, "mirqat-restore-${UUID.randomUUID()}")
        require(staging.mkdirs()) { "تعذر تجهيز مساحة استعادة النسخة." }
        try {
            var totalBytes = 0L
            var backupJson: String? = null
            var entryCount = 0
            val seenEntries = mutableSetOf<String>()
            ZipInputStream((context.contentResolver.openInputStream(uri)
                ?: error("تعذر قراءة ملف النسخة الاحتياطية.")).buffered()).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    entryCount += 1
                    require(entryCount <= MAX_ARCHIVE_ENTRIES) { "تحتوي النسخة على عدد ملفات يتجاوز الحد المسموح." }
                    require(!entry.isDirectory) { "يحتوي ملف النسخة على مجلد غير متوقع." }
                    val name = entry.name
                    require(seenEntries.add(name)) { "يحتوي الأرشيف على ملفات مكررة." }
                    require(!name.startsWith("/") && !name.contains("..") &&
                        !name.contains("\\") && !name.contains(":")) {
                        "مسار ملف غير آمن داخل النسخة الاحتياطية."
                    }
                    if (name == JSON_ENTRY) {
                        require(backupJson == null) { "ملف النسخة يحتوي بيانات مكررة." }
                        val bytes = ByteArrayOutputStream()
                        val buffer = ByteArray(8192)
                        while (true) {
                            val read = zip.read(buffer)
                            if (read < 0) break
                            totalBytes += read
                            require(totalBytes <= MAX_ARCHIVE_BYTES) {
                                "حجم النسخة الاحتياطية يتجاوز الحد المسموح."
                            }
                            bytes.write(buffer, 0, read)
                        }
                        backupJson = bytes.toByteArray().toString(Charsets.UTF_8)
                    } else if (name.startsWith(ASSET_PREFIX)) {
                        val relative = name.removePrefix(ASSET_PREFIX)
                        require(relative.isNotBlank() && '/' !in relative) {
                            "مسار ملف كتاب غير صالح داخل النسخة."
                        }
                        val target = File(staging, relative)
                        val count = target.outputStream().buffered().use { out ->
                            val buffer = ByteArray(8192)
                            var copied = 0L
                            while (true) {
                                val read = zip.read(buffer)
                                if (read < 0) break
                                copied += read
                                totalBytes += read
                                require(totalBytes <= MAX_ARCHIVE_BYTES) {
                                    "حجم النسخة الاحتياطية يتجاوز الحد المسموح."
                                }
                                out.write(buffer, 0, read)
                            }
                            copied
                        }
                        require(count > 0L) { "أحد ملفات الكتب داخل النسخة فارغ." }
                    } else {
                        error("يحتوي ملف النسخة على عنصر غير معروف: $name")
                    }
                    require(totalBytes <= MAX_ARCHIVE_BYTES) {
                        "حجم النسخة الاحتياطية يتجاوز الحد المسموح."
                    }
                    zip.closeEntry()
                }
            }

            val raw = backupJson ?: error("لا يحتوي الملف على بيانات النسخة الاحتياطية.")
            BackupJsonManager.importFromJson(raw).getOrElse {
                error("بيانات النسخة الاحتياطية غير صالحة: ${it.localizedMessage}")
            }
            val root = JSONObject(raw)
            val books = root.optJSONArray("books")
                ?: error("النسخة الاحتياطية لا تحتوي قائمة الكتب.")
            val booksDir = File(context.filesDir, "books")
            require((booksDir.isDirectory || booksDir.mkdirs()) && booksDir.canWrite()) {
                "تعذر تجهيز مجلد ملفات الكتب للاستعادة."
            }
            val importedFiles = mutableListOf<File>()
            try {
                for (index in 0 until books.length()) {
                    val book = books.getJSONObject(index)
                    if (book.isNull("localFilePath")) {
                        require(book.optString("sourceType") == "BUILTIN") {
                            "الكتاب «${book.optString("title")}» لا يحتوي على ملفه المحلي."
                        }
                        continue
                    }
                    val archivePath = book.getString("localFilePath")
                    require(archivePath.startsWith(ASSET_PREFIX)) {
                        "ملف كتاب مفقود من الأرشيف: ${book.optString("title")}"
                    }
                    val relative = archivePath.removePrefix(ASSET_PREFIX)
                    require(relative.isNotBlank() && '/' !in relative && '\\' !in relative && !relative.contains("..")) {
                        "مسار ملف كتاب غير صالح."
                    }
                    val source = File(staging, relative)
                    require(source.isFile && source.length() > 0L) {
                        "لم يُعثر على ملف الكتاب «${book.optString("title")}» داخل النسخة."
                    }
                    val destination = File(booksDir, "restored_${UUID.randomUUID()}_${source.name}")
                    try {
                        source.copyTo(destination, overwrite = false)
                    } catch (error: Exception) {
                        destination.delete()
                        throw error
                    }
                    importedFiles += destination
                    book.put("localFilePath", destination.absolutePath)
                }
                return PreparedBackupImport(root.toString(), importedFiles.toList())
            } catch (error: Exception) {
                importedFiles.forEach { it.delete() }
                throw error
            }
        } finally {
            staging.deleteRecursively()
        }
    }

    fun rollbackImportedFiles(importedFiles: List<File>) {
        importedFiles.forEach { it.delete() }
    }

}
