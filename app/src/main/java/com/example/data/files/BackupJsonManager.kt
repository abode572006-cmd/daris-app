package com.example.data.files

import com.example.data.local.BookEntity
import com.example.data.local.BookPageEntity
import com.example.data.local.DailyStudyLogEntity
import com.example.data.local.FolderEntity
import com.example.data.local.NoteEntryEntity
import com.example.data.local.NoteEntryType
import com.example.data.local.QuizQuestionEntity
import org.json.JSONArray
import org.json.JSONObject

data class MirqatBackupData(
    val folders: List<FolderEntity>,
    val books: List<BookEntity>,
    val pages: List<BookPageEntity>,
    val notes: List<NoteEntryEntity>,
    val quizzes: List<QuizQuestionEntity>,
    val logs: List<DailyStudyLogEntity>
)

object BackupJsonManager {

    fun exportToJson(data: MirqatBackupData): String {
        val root = JSONObject()
        root.put("app", "Mirqat")
        root.put("version", 1)
        root.put("exportedAt", System.currentTimeMillis())

        root.put("folders", JSONArray().apply {
            data.folders.forEach { f ->
                put(JSONObject().apply {
                    put("id", f.id)
                    put("name", f.name)
                    put("description", f.description)
                    put("sortOrder", f.sortOrder)
                    put("createdAt", f.createdAt)
                })
            }
        })

        root.put("books", JSONArray().apply {
            data.books.forEach { b ->
                put(JSONObject().apply {
                    put("id", b.id)
                    put("title", b.title)
                    put("author", b.author)
                    put("sourceType", b.sourceType)
                    put("localFilePath", b.localFilePath ?: JSONObject.NULL)
                    put("folderId", b.folderId ?: JSONObject.NULL)
                    put("totalPages", b.totalPages)
                    put("currentPage", b.currentPage)
                    put("roundLength", b.roundLength)
                    put("completedRounds", b.completedRounds)
                    put("lastReadAt", b.lastReadAt)
                    put("createdAt", b.createdAt)
                })
            }
        })

        root.put("pages", JSONArray().apply {
            data.pages.forEach { p ->
                put(JSONObject().apply {
                    put("id", p.id)
                    put("bookId", p.bookId)
                    put("pageNumber", p.pageNumber)
                    put("textContent", p.textContent)
                })
            }
        })

        root.put("notes", JSONArray().apply {
            data.notes.forEach { n ->
                put(JSONObject().apply {
                    put("id", n.id)
                    put("bookId", n.bookId ?: JSONObject.NULL)
                    put("bookTitle", n.bookTitle ?: JSONObject.NULL)
                    put("entryType", n.entryType)
                    put("title", n.title)
                    put("content", n.content)
                    put("pageNumber", n.pageNumber)
                    put("roundNumber", n.roundNumber)
                    put("createdAt", n.createdAt)
                })
            }
        })

        root.put("quizzes", JSONArray().apply {
            data.quizzes.forEach { q ->
                put(JSONObject().apply {
                    put("id", q.id)
                    put("bookId", q.bookId)
                    put("roundNumber", q.roundNumber)
                    put("question", q.question)
                    put("optionsJoined", q.optionsJoined)
                    put("correctIndex", q.correctIndex)
                    put("explanation", q.explanation)
                    put("easeFactor", q.easeFactor.toDouble())
                    put("intervalDays", q.intervalDays)
                    put("repetitions", q.repetitions)
                    put("nextReviewAt", q.nextReviewAt)
                    put("lastCorrect", q.lastCorrect ?: JSONObject.NULL)
                    put("createdAt", q.createdAt)
                })
            }
        })

        root.put("logs", JSONArray().apply {
            data.logs.forEach { l ->
                put(JSONObject().apply {
                    put("dateKey", l.dateKey)
                    put("pagesRead", l.pagesRead)
                    put("roundsCompleted", l.roundsCompleted)
                    put("focusMinutes", l.focusMinutes)
                    put("pointsEarned", l.pointsEarned)
                })
            }
        })

        return root.toString(2)
    }

    fun importFromJson(rawJson: String): Result<MirqatBackupData> = runCatching {
        val root = JSONObject(rawJson)
        require(root.optString("app") == "Mirqat") {
            "هذا الملف ليس نسخة احتياطية من تطبيق مِرقاة."
        }
        val version = root.optInt("version", -1)
        require(version == 1) {
            "إصدار النسخة الاحتياطية غير مدعوم: $version"
        }
        val requiredCollections = listOf("folders", "books", "pages", "notes", "quizzes", "logs")
        val missingCollection = requiredCollections.firstOrNull { root.optJSONArray(it) == null }
        require(missingCollection == null) {
            "النسخة الاحتياطية ناقصة؛ لا توجد بيانات قسم: $missingCollection"
        }

        val folders = mutableListOf<FolderEntity>()
        val fArr = root.optJSONArray("folders") ?: JSONArray()
        for (i in 0 until fArr.length()) {
            val o = fArr.getJSONObject(i)
            folders.add(
                FolderEntity(
                    id = o.getLong("id"),
                    name = o.getString("name"),
                    description = o.optString("description", ""),
                    sortOrder = o.optInt("sortOrder", i),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            )
        }

        val books = mutableListOf<BookEntity>()
        val bArr = root.optJSONArray("books") ?: JSONArray()
        for (i in 0 until bArr.length()) {
            val o = bArr.getJSONObject(i)
            books.add(
                BookEntity(
                    id = o.getLong("id"),
                    title = o.getString("title"),
                    author = o.optString("author", ""),
                    sourceType = o.optString("sourceType", "BUILTIN"),
                    localFilePath = if (o.isNull("localFilePath")) null else o.optString("localFilePath"),
                    folderId = if (o.isNull("folderId")) null else o.optLong("folderId"),
                    totalPages = o.optInt("totalPages", 1),
                    currentPage = o.optInt("currentPage", 1),
                    roundLength = o.optInt("roundLength", 8),
                    completedRounds = o.optInt("completedRounds", 0),
                    lastReadAt = o.optLong("lastReadAt", System.currentTimeMillis()),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            )
        }

        val pages = mutableListOf<BookPageEntity>()
        val pArr = root.optJSONArray("pages") ?: JSONArray()
        for (i in 0 until pArr.length()) {
            val o = pArr.getJSONObject(i)
            pages.add(
                BookPageEntity(
                    id = o.optLong("id", 0),
                    bookId = o.getLong("bookId"),
                    pageNumber = o.getInt("pageNumber"),
                    textContent = o.optString("textContent", "")
                )
            )
        }

        val notes = mutableListOf<NoteEntryEntity>()
        val nArr = root.optJSONArray("notes") ?: JSONArray()
        for (i in 0 until nArr.length()) {
            val o = nArr.getJSONObject(i)
            notes.add(
                NoteEntryEntity(
                    id = o.optLong("id", 0),
                    bookId = if (o.isNull("bookId")) null else o.optLong("bookId"),
                    bookTitle = if (o.isNull("bookTitle")) null else o.optString("bookTitle"),
                    entryType = o.optString("entryType", NoteEntryType.BENEFIT.name),
                    title = o.getString("title"),
                    content = o.getString("content"),
                    pageNumber = o.optInt("pageNumber", 0),
                    roundNumber = o.optInt("roundNumber", 0),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            )
        }

        val quizzes = mutableListOf<QuizQuestionEntity>()
        val qArr = root.optJSONArray("quizzes") ?: JSONArray()
        for (i in 0 until qArr.length()) {
            val o = qArr.getJSONObject(i)
            quizzes.add(
                QuizQuestionEntity(
                    id = o.optLong("id", 0),
                    bookId = o.getLong("bookId"),
                    roundNumber = o.optInt("roundNumber", 1),
                    question = o.getString("question"),
                    optionsJoined = o.getString("optionsJoined"),
                    correctIndex = o.optInt("correctIndex", 0),
                    explanation = o.optString("explanation", ""),
                    easeFactor = o.optDouble("easeFactor", 2.5).toFloat(),
                    intervalDays = o.optInt("intervalDays", 0),
                    repetitions = o.optInt("repetitions", 0),
                    nextReviewAt = o.optLong("nextReviewAt", System.currentTimeMillis()),
                    lastCorrect = if (o.isNull("lastCorrect")) null else o.optBoolean("lastCorrect"),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            )
        }

        val logs = mutableListOf<DailyStudyLogEntity>()
        val lArr = root.optJSONArray("logs") ?: JSONArray()
        for (i in 0 until lArr.length()) {
            val o = lArr.getJSONObject(i)
            logs.add(
                DailyStudyLogEntity(
                    dateKey = o.getString("dateKey"),
                    pagesRead = o.optInt("pagesRead", 0),
                    roundsCompleted = o.optInt("roundsCompleted", 0),
                    focusMinutes = o.optInt("focusMinutes", 0),
                    pointsEarned = o.optInt("pointsEarned", 0)
                )
            )
        }

        val backup = MirqatBackupData(folders, books, pages, notes, quizzes, logs)

        // Validate relationships and ranges before the repository replaces live data.
        val folderIds = folders.map { it.id }
        val bookIds = books.map { it.id }
        require(folderIds.all { it > 0 } && folderIds.distinct().size == folderIds.size) {
            "تحتوي النسخة على معرّفات مجلدات غير صالحة أو مكررة."
        }
        require(bookIds.all { it > 0 } && bookIds.distinct().size == bookIds.size) {
            "تحتوي النسخة على معرّفات كتب غير صالحة أو مكررة."
        }
        require(books.all { book ->
            book.title.isNotBlank() &&
                book.totalPages > 0 &&
                book.currentPage in 1..book.totalPages &&
                book.roundLength > 0 &&
                book.completedRounds in 0..book.totalRounds &&
                (book.folderId == null || book.folderId in folderIds)
        }) {
            "تحتوي النسخة على بيانات كتاب أو تصنيف غير متسقة."
        }
        require(pages.all { it.bookId in bookIds && it.pageNumber > 0 }) {
            "تحتوي النسخة على صفحات مرتبطة بكتب غير موجودة أو بأرقام غير صالحة."
        }
        require(notes.all { it.bookId == null || it.bookId in bookIds }) {
            "تحتوي النسخة على فوائد أو ملاحظات مرتبطة بكتب غير موجودة."
        }
        require(quizzes.all { quiz ->
            val optionCount = quiz.optionsJoined.split("\\n||\\n").count { it.isNotBlank() }
            quiz.bookId in bookIds &&
                quiz.question.isNotBlank() &&
                optionCount >= 2 &&
                quiz.correctIndex in 0 until optionCount
        }) {
            "تحتوي النسخة على أسئلة اختبار غير مكتملة أو مرتبطة بكتب غير موجودة."
        }
        require(logs.all { it.dateKey.isNotBlank() }) {
            "تحتوي النسخة على سجل إنجاز بتاريخ غير صالح."
        }

        backup
    }

    fun exportEncyclopediaMarkdown(entries: List<NoteEntryEntity>): String {
        val sb = StringBuilder()
        sb.appendLine("# موسوعة مِرقاة للقواعد والفوائد العامة")
        sb.appendLine()
        val grouped = entries.groupBy { it.entryType }
        NoteEntryType.entries.forEach { type ->
            val items = grouped[type.name].orEmpty()
            if (items.isNotEmpty()) {
                sb.appendLine("## ${type.generalLabelAr}")
                sb.appendLine()
                items.forEachIndexed { idx, entry ->
                    sb.appendLine("### ${idx + 1}. ${entry.title}")
                    sb.appendLine(entry.content)
                    sb.appendLine()
                }
            }
        }
        return sb.toString()
    }
}
