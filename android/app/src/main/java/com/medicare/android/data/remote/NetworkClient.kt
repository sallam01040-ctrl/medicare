package com.medicare.android.data.remote

import com.medicare.android.BuildConfig
import com.medicare.android.data.local.SessionPreferences
import com.medicare.android.data.model.AuthResponse
import com.medicare.android.data.model.RefreshRequest
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import okhttp3.Authenticator
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.Route
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

class NetworkClient(private val prefs: SessionPreferences) {

    val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
    }

    private val refreshLock = Any()

    @Volatile
    private var cachedBaseUrl: String = SessionPreferences.DEFAULT_BASE_URL

    @Volatile
    private var cachedApi: MedicareApi? = null

    val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(35, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(45, TimeUnit.SECONDS)
        .addInterceptor(DynamicBaseUrlAndAuthInterceptor())
        .addInterceptor(
            HttpLoggingInterceptor().apply {
                level = if (BuildConfig.DEBUG) {
                    HttpLoggingInterceptor.Level.BASIC
                } else {
                    HttpLoggingInterceptor.Level.NONE
                }
            }
        )
        .authenticator(TokenRefreshAuthenticator())
        .build()

    fun getApi(): MedicareApi {
        val currentBase = runBlocking { prefs.getBaseUrl() }
        val existing = cachedApi
        if (existing != null && currentBase == cachedBaseUrl) {
            return existing
        }
        synchronized(this) {
            val base = runBlocking { prefs.getBaseUrl() }
            if (cachedApi == null || base != cachedBaseUrl) {
                cachedBaseUrl = base
                cachedApi = Retrofit.Builder()
                    .baseUrl(base)
                    .client(okHttpClient)
                    .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
                    .build()
                    .create(MedicareApi::class.java)
            }
            return cachedApi!!
        }
    }

    fun invalidateApi() {
        cachedApi = null
    }

    private inner class DynamicBaseUrlAndAuthInterceptor : Interceptor {
        override fun intercept(chain: Interceptor.Chain): Response {
            val original = chain.request()
            val lang = runBlocking { prefs.getLanguage() }
            val accessToken = runBlocking { prefs.getAccessToken() }
            val configuredBase = runBlocking { prefs.getBaseUrl() }.toHttpUrlOrNull()

            val builder = original.newBuilder()
                .header("Accept-Language", lang)

            if (configuredBase != null) {
                val newUrl = original.url.newBuilder()
                    .scheme(configuredBase.scheme)
                    .host(configuredBase.host)
                    .port(configuredBase.port)
                    .build()
                builder.url(newUrl)
            }

            val path = original.url.encodedPath
            if (!path.startsWith("/api/v1/auth/") && !accessToken.isNullOrBlank()) {
                builder.header("Authorization", "Bearer $accessToken")
            }
            return chain.proceed(builder.build())
        }
    }

    private inner class TokenRefreshAuthenticator : Authenticator {
        override fun authenticate(route: Route?, response: Response): Request? {
            val path = response.request.url.encodedPath
            if (path.startsWith("/api/v1/auth/")) return null
            if (responseCount(response) >= 2) return null

            synchronized(refreshLock) {
                val latestAccess = runBlocking { prefs.getAccessToken() }
                val reqAuth = response.request.header("Authorization")?.removePrefix("Bearer ")
                if (!latestAccess.isNullOrBlank() && latestAccess != reqAuth) {
                    return response.request.newBuilder()
                        .header("Authorization", "Bearer $latestAccess")
                        .build()
                }

                val rt = runBlocking { prefs.getRefreshToken() } ?: return null
                val base = runBlocking { prefs.getBaseUrl() }
                val refreshBody = json.encodeToString(RefreshRequest(rt))
                    .toRequestBody("application/json".toMediaType())

                val bareClient = OkHttpClient.Builder().build()
                val refreshReq = Request.Builder()
                    .url("${base}api/v1/auth/refresh")
                    .post(refreshBody)
                    .build()

                return try {
                    bareClient.newCall(refreshReq).execute().use { refreshResp ->
                        if (!refreshResp.isSuccessful) {
                            runBlocking { prefs.clearTokens() }
                            null
                        } else {
                            val bodyStr = refreshResp.body?.string().orEmpty()
                            val auth = json.decodeFromString<AuthResponse>(bodyStr)
                            runBlocking { prefs.saveTokens(auth.accessToken, auth.refreshToken) }
                            response.request.newBuilder()
                                .header("Authorization", "Bearer ${auth.accessToken}")
                                .build()
                        }
                    }
                } catch (_: Exception) {
                    null
                }
            }
        }

        private fun responseCount(response: Response): Int {
            var count = 1
            var prior = response.priorResponse
            while (prior != null) {
                count++
                prior = prior.priorResponse
            }
            return count
        }
    }
}
