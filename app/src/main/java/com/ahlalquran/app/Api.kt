package com.ahlalquran.app

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

@Serializable
data class Staff(val name: String, val username: String, val role: String, val shownName: String = "")

@Serializable
private data class LoginBody(val username: String, val password: String)

@Serializable
private data class LoginResult(val token: String, val staff: Staff)

@Serializable
private data class MeResult(val staff: Staff)

sealed interface LoginOutcome {
    data class Ok(val staff: Staff) : LoginOutcome
    data object WrongLogin : LoginOutcome
    data object NoNetwork : LoginOutcome
}

/** Accounts (teacher, Dr Ahmed, Manar) are made in the dashboard: الحسابات page, app أهل القرآن. */
class Api(context: Context) {
    private val prefs = context.getSharedPreferences("auth", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    val token: String? get() = prefs.getString("token", null)

    private fun req(path: String) = Request.Builder()
        .url("${BuildConfig.API_URL}/api/v1$path")
        .header("X-Tenant", BuildConfig.TENANT)
        .also { b -> token?.let { b.header("Authorization", "Bearer $it") } }

    suspend fun login(username: String, password: String): LoginOutcome = withContext(Dispatchers.IO) {
        runCatching {
            val body = json.encodeToString(LoginBody(username.trim(), password))
                .toRequestBody("application/json".toMediaType())
            client.newCall(req("/staff/login").post(body).build()).execute().use { res ->
                if (res.code == 401 || res.code == 400) return@use LoginOutcome.WrongLogin
                if (!res.isSuccessful) return@use LoginOutcome.NoNetwork
                val r = json.decodeFromString<LoginResult>(res.body!!.string())
                prefs.edit().putString("token", r.token).putString("staff", json.encodeToString(r.staff)).apply()
                LoginOutcome.Ok(r.staff)
            }
        }.getOrElse { LoginOutcome.NoNetwork }
    }

    /** Saved account, refreshed from the server when online. Null = signed out (or the account was removed). */
    fun cachedStaff(): Staff? = prefs.getString("staff", null)?.let { runCatching { json.decodeFromString<Staff>(it) }.getOrNull() }

    suspend fun refresh(): Staff? = withContext(Dispatchers.IO) {
        if (token == null) return@withContext null
        runCatching {
            client.newCall(req("/staff/me").build()).execute().use { res ->
                if (res.code == 401) { clear(); return@use null }
                if (!res.isSuccessful) return@use cachedStaff()
                json.decodeFromString<MeResult>(res.body!!.string()).staff.also {
                    prefs.edit().putString("staff", json.encodeToString(it)).apply()
                }
            }
        }.getOrElse { cachedStaff() }
    }

    suspend fun logout() = withContext(Dispatchers.IO) {
        runCatching { client.newCall(req("/staff/logout").post(ByteArray(0).toRequestBody()).build()).execute().close() }
        clear()
    }

    private fun clear() = prefs.edit().clear().apply()
}
