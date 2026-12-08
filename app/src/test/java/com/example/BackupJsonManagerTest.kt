package com.example

import com.example.data.files.BackupJsonManager
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BackupJsonManagerTest {
    private fun backupJson(
        books: String = "[]",
        pages: String = "[]",
        quizzes: String = "[]"
    ) = """
        {
          "app": "Mirqat",
          "version": 1,
          "folders": [],
          "books": $books,
          "pages": $pages,
          "notes": [],
          "quizzes": $quizzes,
          "logs": []
        }
    """.trimIndent()

    @Test
    fun acceptsCompleteEmptyBackup() {
        assertTrue(BackupJsonManager.importFromJson(backupJson()).isSuccess)
    }

    @Test
    fun rejectsPagesThatReferenceMissingBook() {
        val json = backupJson(
            pages = """[{"id":1,"bookId":99,"pageNumber":1,"textContent":"text"}]"""
        )
        assertFalse(BackupJsonManager.importFromJson(json).isSuccess)
    }

    @Test
    fun rejectsQuizAnswerOutsideAvailableOptions() {
        val books = """[{"id":1,"title":"Book","totalPages":2,"currentPage":1,"roundLength":1,"completedRounds":0}]"""
        val quizzes = """[{"id":1,"bookId":1,"question":"Q?","optionsJoined":"A\n||\nB","correctIndex":2}]"""
        val json = backupJson(books = books, quizzes = quizzes)
        assertFalse(BackupJsonManager.importFromJson(json).isSuccess)
    }
}
