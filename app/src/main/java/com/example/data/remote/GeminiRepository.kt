package com.example.data.remote

import android.graphics.Bitmap
import android.util.Base64
import android.util.Log
import com.example.data.local.QuizQuestionEntity
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import org.json.JSONArray
import org.json.JSONObject
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit

enum class AiQuickAction(val labelAr: String, val systemHint: String) {
    SUMMARIZE(
        "تلخيص",
        "لخّص محتوى هذه الجولة الدراسية في نقاط واضحة ومحكمة باللغة العربية الفصحى، مع إبراز الفكرة المحورية والنتائج."
    ),
    TERMS(
        "استخراج المصطلحات",
        "استخرج أهم المصطلحات العلمية الواردة في النص مع تعريف دقيق ومختصر لكل مصطلح حسب السياق."
    ),
    RULES(
        "استخراج القواعد",
        "استنبط القواعد والضوابط الكلية والفوائد المنهجية من هذا المقطع، مرتبة بعناوين واضحة موجزة."
    ),
    QUIZ(
        "اختبار",
        "أنشئ اختباراً استيعابياً من ٣ أسئلة اختيار من متعدد تقيس الفهم الدقيق لهذا المقطع."
    )
}

class GeminiRepository {

    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    private val apiService: GeminiApiService by lazy {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }
        val client = OkHttpClient.Builder()
            .connectTimeout(25, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .addInterceptor(logging)
            .build()

        Retrofit.Builder()
            .baseUrl("https://generativelanguage.googleapis.com/")
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(GeminiApiService::class.java)
    }

    suspend fun testConnection(apiKey: String, modelId: String): Result<String> {
        if (apiKey.isBlank()) {
            return Result.failure(IllegalArgumentException("يرجى إدخال مفتاح Gemini API أولاً."))
        }
        return runGenerate(
            apiKey = apiKey,
            modelId = modelId,
            systemPrompt = "أنت مساعد علمي متصل. أجب باختصار شديد.",
            userPrompt = "أجب بعبارة قصيرة بالعربية تؤكد جاهزية الاتصال بنموذج $modelId.",
            pageBitmap = null,
            jsonMode = false
        )
    }

    suspend fun analyzeRound(
        apiKey: String,
        modelId: String,
        bookTitle: String,
        roundNumber: Int,
        startPage: Int,
        endPage: Int,
        roundText: String,
        userQuestion: String,
        pageBitmap: Bitmap? = null
    ): Result<String> {
        if (apiKey.isBlank()) {
            return Result.failure(
                IllegalStateException("لم يتم إدخال مفتاح Gemini API. افتح الإعدادات وأدخل المفتاح للمتابعة.")
            )
        }
        val systemPrompt = """
            أنت «المساعد المعرفي الذكي» في بيئة الدراسة العربية «مِرقاة».
            مهمتك مساعدة طالب العلم في فهم النص المقروء واستنباط القواعد والمصطلحات والفوائد بدقة وأمانة علمية.
            استخدم لغة عربية فصيحة واضحة ومنسقة بنقاط وعناوين مختصرة.
            التزم بسياق الكتاب «$bookTitle» (الجولة $roundNumber، الصفحات $startPage إلى $endPage).
        """.trimIndent()

        val combinedPrompt = buildString {
            appendLine("الكتاب: $bookTitle | الجولة: $roundNumber (صفحات $startPage - $endPage)")
            if (roundText.isNotBlank()) {
                appendLine("\n--- نص الجولة ---")
                appendLine(roundText.take(14_000))
                appendLine("--- نهاية النص ---\n")
            } else {
                appendLine("\n(ملاحظة: اعتمد على صورة صفحة الكتاب المرفقة لتحليل المحتوى بدقة.)\n")
            }
            appendLine("المطلوب:")
            appendLine(userQuestion)
        }

        return runGenerate(
            apiKey = apiKey,
            modelId = modelId,
            systemPrompt = systemPrompt,
            userPrompt = combinedPrompt,
            pageBitmap = if (roundText.isBlank()) pageBitmap else null,
            jsonMode = false
        )
    }

    suspend fun extractTextFromPageBitmap(
        apiKey: String,
        modelId: String,
        bitmap: Bitmap
    ): Result<String> {
        if (apiKey.isBlank()) {
            return Result.failure(IllegalStateException("يرجى إدخال مفتاح Gemini API في الإعدادات لاستخراج النص من الصورة."))
        }
        return runGenerate(
            apiKey = apiKey,
            modelId = modelId,
            systemPrompt = "انسخ النص العربي الموجود في صورة الصفحة بدقة وتشكيل واضح دون إضافة مقدمات.",
            userPrompt = "استخرج كامل النص المقروء في هذه الصفحة مرتباً بالفقرات.",
            pageBitmap = bitmap,
            jsonMode = false
        )
    }

    suspend fun generateRoundQuiz(
        apiKey: String,
        modelId: String,
        bookId: Long,
        bookTitle: String,
        roundNumber: Int,
        roundText: String,
        pageBitmap: Bitmap? = null
    ): Result<List<QuizQuestionEntity>> {
        if (apiKey.isBlank()) {
            return Result.failure(IllegalStateException("يرجى إدخال مفتاح Gemini API في الإعدادات لإنشاء اختبار ذكي."))
        }
        val prompt = """
            بناءً على النص التالي من كتاب «$bookTitle» (الجولة $roundNumber)، أنشئ ٣ أسئلة اختيار من متعدد باللغة العربية الفصحى.
            أعد النتيجة بصيغة JSON فقط بهذا الهيكل الدقيق:
            {
              "questions": [
                {
                  "question": "نص السؤال",
                  "options": ["خيار ١", "خيار ٢", "خيار ٣", "خيار ٤"],
                  "correctIndex": 0,
                  "explanation": "تعليل الإجابة الصحيحة باختصار"
                }
              ]
            }
            
            النص:
            ${roundText.take(10_000)}
        """.trimIndent()

        val rawResult = runGenerate(
            apiKey = apiKey,
            modelId = modelId,
            systemPrompt = "أنت صانع اختبارات علمية دقيقة. التزم بإخراج JSON صحيح فقط.",
            userPrompt = prompt,
            pageBitmap = if (roundText.isBlank()) pageBitmap else null,
            jsonMode = true
        )

        return rawResult.mapCatching { rawJson ->
            val obj = JSONObject(rawJson.trim())
            val arr: JSONArray = obj.getJSONArray("questions")
            val result = mutableListOf<QuizQuestionEntity>()
            val now = System.currentTimeMillis()
            for (i in 0 until arr.length()) {
                val item = arr.getJSONObject(i)
                val optionsArr = item.getJSONArray("options")
                val options = (0 until optionsArr.length())
                    .map { optionsArr.optString(it).trim() }
                val questionText = item.optString("question").trim()
                val correctIdx = item.optInt("correctIndex", -1)
                require(questionText.isNotBlank()) { "أنشأ النموذج سؤالاً فارغاً." }
                require(options.size >= 2 && options.all { it.isNotBlank() }) {
                    "أنشأ النموذج خيارات ناقصة أو فارغة."
                }
                require(correctIdx in options.indices) {
                    "أعاد النموذج رقم إجابة صحيحة خارج نطاق الخيارات."
                }
                result.add(
                    QuizQuestionEntity(
                        bookId = bookId,
                        roundNumber = roundNumber,
                        question = questionText,
                        optionsJoined = options.joinToString("\n||\n"),
                        correctIndex = correctIdx,
                        explanation = item.optString("explanation", ""),
                        nextReviewAt = now,
                        createdAt = now
                    )
                )
            }
            if (result.isEmpty()) {
                error("لم يتمكن النموذج من توليد أسئلة صالحة.")
            }
            result
        }
    }

    private suspend fun runGenerate(
        apiKey: String,
        modelId: String,
        systemPrompt: String,
        userPrompt: String,
        pageBitmap: Bitmap?,
        jsonMode: Boolean
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val parts = mutableListOf<GeminiPart>()
            if (pageBitmap != null) {
                val base64 = bitmapToBase64Jpeg(pageBitmap)
                parts.add(
                    GeminiPart(
                        inlineData = GeminiInlineData(
                            mimeType = "image/jpeg",
                            data = base64
                        )
                    )
                )
            }
            parts.add(GeminiPart(text = userPrompt))

            val request = GeminiRequest(
                contents = listOf(GeminiContent(role = "user", parts = parts)),
                systemInstruction = GeminiContent(parts = listOf(GeminiPart(text = systemPrompt))),
                generationConfig = GeminiGenerationConfig(
                    temperature = if (jsonMode) 0.2 else 0.4,
                    maxOutputTokens = 2048,
                    responseMimeType = if (jsonMode) "application/json" else null
                )
            )

            val response = apiService.generateContent(
                model = modelId,
                apiKey = apiKey.trim(),
                request = request
            )

            if (!response.isSuccessful) {
                val errBody = response.errorBody()?.string().orEmpty()
                val msg = extractErrorMessage(response.code(), errBody)
                Log.e("GeminiRepo", "HTTP ${response.code()}: $errBody")
                return@withContext Result.failure(Exception(msg))
            }

            val body = response.body()
            val text = body?.candidates
                ?.firstOrNull()
                ?.content
                ?.parts
                ?.mapNotNull { it.text }
                ?.joinToString("\n")
                ?.trim()

            if (text.isNullOrBlank()) {
                val errMsg = body?.error?.message ?: "لم يرجع النموذج نصاً."
                return@withContext Result.failure(Exception(errMsg))
            }

            Result.success(text)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("GeminiRepo", "Gemini call failed", e)
            Result.failure(Exception(e.localizedMessage ?: "تعذر الاتصال بخدمة Gemini."))
        }
    }

    private fun extractErrorMessage(code: Int, rawBody: String): String {
        val parsedMsg = runCatching {
            JSONObject(rawBody).optJSONObject("error")?.optString("message")
        }.getOrNull()
        return when (code) {
            400 -> "طلب غير صالح (400): ${parsedMsg ?: "تحقق من اسم النموذج أو النص"}"
            401, 403 -> "مفتاح الربط غير صالح أو غير مصرح به ($code)."
            404 -> "النموذج غير متاح ($code). جرّب التبديل إلى نموذج آخر من الإعدادات."
            429 -> "تم تجاوز حد الطلبات المؤقت (429). انتظر قليلاً ثم أعد المحاولة."
            else -> parsedMsg?.takeIf { it.isNotBlank() } ?: "خطأ في الاتصال ($code)"
        }
    }

    private fun bitmapToBase64Jpeg(bitmap: Bitmap): String {
        val maxDim = 1024
        val scaled = if (bitmap.width > maxDim || bitmap.height > maxDim) {
            val ratio = minOf(maxDim.toFloat() / bitmap.width, maxDim.toFloat() / bitmap.height)
            Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * ratio).toInt().coerceAtLeast(1),
                (bitmap.height * ratio).toInt().coerceAtLeast(1),
                true
            )
        } else {
            bitmap
        }
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 82, out)
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }
}
