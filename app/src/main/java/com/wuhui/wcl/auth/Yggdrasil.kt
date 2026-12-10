package com.wuhui.wcl.auth

import com.wuhui.wcl.model.Account
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Yggdrasil / authlib-injector 认证协议客户端（从零实现）。
 *
 * 依据公开的 Yggdrasil 认证规范：
 *  - 认证：POST {server}/authserver/authenticate
 *  - 刷新：POST {server}/authserver/refresh
 */
object Yggdrasil {

    private val JSON = "application/json; charset=utf-8".toMediaType()

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    /** 认证失败等业务异常。 */
    class AuthException(message: String) : Exception(message)

    /**
     * 用账号密码向 authlib-injector 服务器认证，成功后返回外置账户。
     *
     * @param server 认证服务器根地址（如 https://littleskin.cn/api/yggdrasil）
     * @param username 邮箱或角色名
     * @param password 密码
     * @param clientToken 客户端标识，用于后续刷新
     */
    fun authenticate(
        server: String,
        username: String,
        password: String,
        clientToken: String,
    ): Account.External {
        val base = server.trimEnd('/')
        val body = JSONObject()
            .put("agent", JSONObject().put("name", "Minecraft").put("version", 1))
            .put("username", username)
            .put("password", password)
            .put("clientToken", clientToken)
            .toString()

        val response = post("$base/authserver/authenticate", body)
        val profile = response.optJSONObject("selectedProfile")
            ?: throw AuthException(errorMessage(response, "认证服务器未返回角色信息"))
        val accessToken = response.optString("accessToken")
        if (accessToken.isEmpty()) {
            throw AuthException(errorMessage(response, "认证服务器未返回令牌"))
        }

        return Account.External(
            name = profile.optString("name"),
            uuid = profile.optString("id"),
            server = base,
            accessToken = accessToken,
            clientToken = response.optString("clientToken", clientToken),
        )
    }

    /**
     * 用 accessToken 刷新令牌，避免频繁重新登录。
     */
    fun refresh(account: Account.External): Account.External {
        val body = JSONObject()
            .put("accessToken", account.accessToken)
            .put("clientToken", account.clientToken)
            .put("requestUser", true)
            .toString()

        val response = post("${account.server}/authserver/refresh", body)
        val profile = response.optJSONObject("selectedProfile")
            ?: throw AuthException(errorMessage(response, "刷新失败"))
        val accessToken = response.optString("accessToken")
        if (accessToken.isEmpty()) {
            throw AuthException(errorMessage(response, "刷新失败"))
        }

        return account.copy(
            name = profile.optString("name", account.name),
            uuid = profile.optString("id", account.uuid),
            accessToken = accessToken,
            clientToken = response.optString("clientToken", account.clientToken),
        )
    }

    private fun post(url: String, json: String): JSONObject {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "WuhuiCraftLauncher/0.1.0")
            .post(json.toRequestBody(JSON))
            .build()
        client.newCall(request).execute().use { resp ->
            val text = resp.body?.string() ?: ""
            if (!resp.isSuccessful) {
                val msg = try {
                    JSONObject(text).optString("errorMessage").ifBlank { "HTTP ${resp.code}" }
                } catch (e: Exception) {
                    "HTTP ${resp.code}"
                }
                throw AuthException(msg)
            }
            return parseJson(text)
        }
    }

    private fun parseJson(text: String): JSONObject {
        if (text.isBlank()) {
            throw IOException("服务器返回空响应")
        }
        return try {
            JSONObject(text)
        } catch (e: Exception) {
            throw IOException("响应不是合法 JSON", e)
        }
    }

    private fun errorMessage(response: JSONObject, fallback: String): String =
        response.optString("errorMessage").ifBlank { fallback }
}
