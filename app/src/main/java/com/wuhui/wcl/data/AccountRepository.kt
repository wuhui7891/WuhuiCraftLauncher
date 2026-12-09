package com.wuhui.wcl.data

import android.content.Context
import com.wuhui.wcl.model.Account
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * 账户本地存储：以 JSON 形式持久化到 SharedPreferences。
 * 从零实现，不依赖任何第三方账户库。
 */
object AccountRepository {

    private const val PREFS = "wcl_accounts"
    private const val KEY_ACCOUNTS = "accounts"
    private const val KEY_SELECTED = "selected"
    private const val KEY_CLIENT_TOKEN = "client_token"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** 当前登录账户列表。 */
    fun load(context: Context): List<Account> {
        val raw = prefs(context).getString(KEY_ACCOUNTS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { fromJson(arr.getJSONObject(it)) }
        } catch (e: Exception) {
            emptyList()
        }
    }

    /** 当前选中的账户（type+name 匹配）。 */
    fun selected(context: Context): Account? {
        val key = prefs(context).getString(KEY_SELECTED, null) ?: return null
        return load(context).firstOrNull { key(it) == key }
    }

    /** 设置当前选中账户。 */
    fun select(context: Context, account: Account) {
        prefs(context).edit().putString(KEY_SELECTED, key(account)).apply()
    }

    /** 追加一个账户并保存。 */
    fun add(context: Context, account: Account) {
        val list = load(context).toMutableList()
        list.removeAll { key(it) == key(account) }
        list.add(account)
        save(context, list)
    }

    /** 移除一个账户。 */
    fun remove(context: Context, account: Account) {
        val list = load(context).filterNot { key(it) == key(account) }
        save(context, list)
        if (key(selected(context) ?: return) == key(account)) {
            prefs(context).edit().remove(KEY_SELECTED).apply()
        }
    }

    private fun save(context: Context, accounts: List<Account>) {
        val arr = JSONArray()
        accounts.forEach { arr.put(toJson(it)) }
        prefs(context).edit().putString(KEY_ACCOUNTS, arr.toString()).apply()
    }

    /** 客户端令牌：同一设备复用，用于令牌刷新。 */
    fun clientToken(context: Context): String {
        val prefs = prefs(context)
        var token = prefs.getString(KEY_CLIENT_TOKEN, null)
        if (token.isNullOrBlank()) {
            token = UUID.randomUUID().toString()
            prefs.edit().putString(KEY_CLIENT_TOKEN, token).apply()
        }
        return token
    }

    private fun key(account: Account): String = "${account.type}|${account.name}"

    private fun toJson(account: Account): JSONObject = when (account) {
        is Account.Offline -> JSONObject()
            .put("type", account.type)
            .put("name", account.name)
            .put("uuid", account.uuid)
        is Account.External -> JSONObject()
            .put("type", account.type)
            .put("name", account.name)
            .put("uuid", account.uuid)
            .put("server", account.server)
            .put("accessToken", account.accessToken)
            .put("clientToken", account.clientToken)
    }

    private fun fromJson(obj: JSONObject): Account = when (obj.optString("type")) {
        "external" -> Account.External(
            name = obj.optString("name"),
            uuid = obj.optString("uuid"),
            server = obj.optString("server"),
            accessToken = obj.optString("accessToken"),
            clientToken = obj.optString("clientToken"),
        )
        else -> Account.Offline(
            name = obj.optString("name"),
            uuid = obj.optString("uuid").ifBlank { com.wuhui.wcl.model.offlineUuid(obj.optString("name")) },
        )
    }
}
