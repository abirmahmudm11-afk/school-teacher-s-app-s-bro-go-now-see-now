package com.example.util

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class GatewaySmsResult(
    val attempted: Int,
    val succeeded: Int,
    val firstError: String? = null
)

object SchoolSmsGateway {
    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    private fun normalizeBdPhone(raw: String): String {
        val clean = raw
            .replace('০', '0').replace('১', '1').replace('২', '2')
            .replace('৩', '3').replace('৪', '4').replace('৫', '5')
            .replace('৬', '6').replace('৭', '7').replace('৮', '8').replace('৯', '9')
            .filter { it.isDigit() || it == '+' }
        return when {
            clean.startsWith("+") -> clean
            clean.startsWith("8801") -> "+$clean"
            clean.startsWith("01") -> "88$clean"
            else -> clean
        }
    }

    suspend fun dispatchBulk(
        gatewayUrl: String,
        recipients: List<String>,
        message: String
    ): GatewaySmsResult = withContext(Dispatchers.IO) {
        val cleanUrl = gatewayUrl.trim()
        val uniquePhones = recipients.map(::normalizeBdPhone).filter { it.length >= 10 }.distinct()
        if (uniquePhones.isEmpty() || (!cleanUrl.startsWith("https://") && !cleanUrl.startsWith("http://"))) {
            return@withContext GatewaySmsResult(0, 0, "সঠিক গেটওয়ে URL বা প্রাপক নম্বর পাওয়া যায়নি")
        }

        var okCount = 0
        var firstErr: String? = null
        val jsonType = "application/json; charset=utf-8".toMediaType()

        for (phone in uniquePhones) {
            try {
                val hasTemplate = cleanUrl.contains("{number}") || cleanUrl.contains("{to}") || cleanUrl.contains("{message}")
                val request = if (hasTemplate) {
                    val encodedPhone = URLEncoder.encode(phone, "UTF-8")
                    val encodedMsg = URLEncoder.encode(message, "UTF-8")
                    val targetUrl = cleanUrl
                        .replace("{number}", encodedPhone)
                        .replace("{to}", encodedPhone)
                        .replace("{message}", encodedMsg)
                    Request.Builder().url(targetUrl).get().build()
                } else {
                    val bodyJson = JSONObject().apply {
                        put("to", phone)
                        put("number", phone)
                        put("message", message)
                    }.toString()
                    Request.Builder()
                        .url(cleanUrl)
                        .post(bodyJson.toRequestBody(jsonType))
                        .build()
                }

                client.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        okCount++
                    } else if (firstErr == null) {
                        firstErr = "HTTP ${response.code}"
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (firstErr == null) firstErr = e.localizedMessage ?: "নেটওয়ার্ক ত্রুটি"
            }
        }

        GatewaySmsResult(
            attempted = uniquePhones.size,
            succeeded = okCount,
            firstError = firstErr
        )
    }
}
