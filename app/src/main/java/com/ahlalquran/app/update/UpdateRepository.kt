package com.ahlalquran.app.update

import com.ahlalquran.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

object UpdateRepository {
    val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    private val json = Json { ignoreUnknownKeys = true }

    /** Latest published build for this tenant, or null when none / on any failure (never blocks the app). */
    suspend fun latest(): ReleaseInfo? = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url("${BuildConfig.API_URL}/api/v1/app-releases/latest")
                .header("X-Tenant", BuildConfig.TENANT)
                .build()
            client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) return@use null
                json.decodeFromString<ReleaseInfo>(res.body!!.string())
            }
        }.getOrNull()
    }

    fun absoluteUrl(path: String): String =
        if (path.startsWith("http")) path else BuildConfig.API_URL.trimEnd('/') + path
}
