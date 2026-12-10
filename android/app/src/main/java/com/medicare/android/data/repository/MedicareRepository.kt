package com.medicare.android.data.repository

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.medicare.android.data.local.SessionPreferences
import com.medicare.android.data.model.ProblemDetail
import com.medicare.android.data.remote.MedicareApi
import com.medicare.android.data.remote.NetworkClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.Request
import retrofit2.Response

sealed class ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>()
    data class Error(val message: String, val code: String? = null, val status: Int = 0) : ApiResult<Nothing>()
}

object ProblemParser {
    fun parse(json: Json, status: Int, errorBody: String?): ApiResult.Error {
        if (errorBody.isNullOrBlank()) {
            return ApiResult.Error("Request failed ($status)", status = status)
        }
        return try {
            val pd = json.decodeFromString<ProblemDetail>(errorBody)
            val fieldMsgs = pd.errors.joinToString("; ") { "${it.field}: ${it.message}" }
            val fullMsg = if (fieldMsgs.isNotBlank()) "${pd.detail} ($fieldMsgs)" else pd.detail
            ApiResult.Error(fullMsg, pd.code, pd.status)
        } catch (_: Exception) {
            ApiResult.Error("Request failed ($status)", status = status)
        }
    }
}

class MedicareRepository(
    val prefs: SessionPreferences,
    private val networkClient: NetworkClient,
) {
    val api: MedicareApi
        get() = networkClient.getApi()

    suspend fun <T> safeCall(call: suspend (MedicareApi) -> Response<T>): ApiResult<T> {
        return withContext(Dispatchers.IO) {
            try {
                val resp = call(networkClient.getApi())
                if (resp.isSuccessful) {
                    @Suppress("UNCHECKED_CAST")
                    val body = resp.body() ?: (Unit as T)
                    ApiResult.Success(body)
                } else {
                    ProblemParser.parse(networkClient.json, resp.code(), resp.errorBody()?.string())
                }
            } catch (e: Exception) {
                ApiResult.Error(e.localizedMessage ?: "Network error")
            }
        }
    }

    suspend fun fetchAuthorizedImage(relativePath: String): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val base = prefs.getBaseUrl()
            val req = Request.Builder().url("${base}${relativePath.removePrefix("/")}").build()
            networkClient.okHttpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext null
                val bytes = resp.body?.bytes() ?: return@withContext null
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            }
        } catch (_: Exception) {
            null
        }
    }

    fun invalidateClient() = networkClient.invalidateApi()
}
