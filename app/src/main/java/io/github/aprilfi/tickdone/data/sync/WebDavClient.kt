package io.github.aprilfi.tickdone.data.sync

import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

class WebDavClient(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()
) {

    private fun auth(user: String, pass: String): String =
        "Basic " + Base64.encodeToString("$user:$pass".toByteArray(), Base64.NO_WRAP)

    suspend fun fetch(url: String, user: String, pass: String): Result<String?> =
        withContext(Dispatchers.IO) {
            try {
                val response = client.newCall(
                    Request.Builder().url(url).header("Authorization", auth(user, pass)).build()
                ).execute()
                response.use {
                    when {
                        it.code == 404 -> Result.success(null)
                        it.isSuccessful -> Result.success(it.body?.string() ?: "")
                        else -> Result.failure(IllegalStateException("HTTP ${it.code}"))
                    }
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun upload(url: String, user: String, pass: String, content: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                val response = client.newCall(
                    Request.Builder()
                        .url(url)
                        .header("Authorization", auth(user, pass))
                        .put(content.toRequestBody("application/json".toMediaType()))
                        .build()
                ).execute()
                response.use {
                    if (it.isSuccessful) Result.success(Unit)
                    else Result.failure(IllegalStateException("HTTP ${it.code}"))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun test(url: String, user: String, pass: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                val propfind = client.newCall(
                    Request.Builder()
                        .url(url)
                        .header("Authorization", auth(user, pass))
                        .method("PROPFIND", ByteArray(0).toRequestBody(null))
                        .build()
                ).execute()
                propfind.use {
                    if (it.code in 200..299 || it.code == 207 || it.code == 301) return@withContext Result.success(Unit)
                }
                val get = client.newCall(
                    Request.Builder().url(url).header("Authorization", auth(user, pass)).build()
                ).execute()
                get.use {
                    if (it.isSuccessful || it.code == 405) Result.success(Unit)
                    else Result.failure(IllegalStateException("HTTP ${it.code}"))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
}
