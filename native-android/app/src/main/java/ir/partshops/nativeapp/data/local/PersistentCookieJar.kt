package ir.partshops.nativeapp.data.local

import android.content.Context
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import org.json.JSONArray
import org.json.JSONObject

/**
 * Persists the httpOnly `partshop_session` cookie across app restarts.
 * Native HTTP clients are not bound by the browser's httpOnly restriction,
 * so the cookie is stored and replayed automatically.
 */
class PersistentCookieJar(context: Context) : CookieJar {

    private val prefs =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val cookies = LinkedHashMap<String, Cookie>()

    init {
        load()
    }

    @Synchronized
    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        val now = System.currentTimeMillis()
        for (cookie in cookies) {
            val key = key(cookie)
            if (cookie.expiresAt != Long.MAX_VALUE && cookie.expiresAt <= now) {
                this.cookies.remove(key)
            } else {
                this.cookies[key] = cookie
            }
        }
        persist()
    }

    @Synchronized
    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        val now = System.currentTimeMillis()
        var changed = false
        val iterator = cookies.entries.iterator()
        while (iterator.hasNext()) {
            val cookie = iterator.next().value
            if (cookie.expiresAt != Long.MAX_VALUE && cookie.expiresAt <= now) {
                iterator.remove()
                changed = true
            }
        }
        if (changed) persist()
        return cookies.values.filter { it.matches(url) }
    }

    @Synchronized
    fun clear() {
        cookies.clear()
        prefs.edit().clear().apply()
    }

    private fun key(cookie: Cookie): String =
        "${cookie.domain}|${cookie.path}|${cookie.name}"

    private fun persist() {
        val array = JSONArray()
        for (cookie in cookies.values) {
            array.put(
                JSONObject().apply {
                    put("name", cookie.name)
                    put("value", cookie.value)
                    put("domain", cookie.domain)
                    put("path", cookie.path)
                    put("expiresAt", cookie.expiresAt)
                    put("secure", cookie.secure)
                    put("httpOnly", cookie.httpOnly)
                    put("hostOnly", cookie.hostOnly)
                }
            )
        }
        prefs.edit().putString(KEY_COOKIES, array.toString()).apply()
    }

    private fun load() {
        val raw = prefs.getString(KEY_COOKIES, null) ?: return
        runCatching {
            val array = JSONArray(raw)
            for (index in 0 until array.length()) {
                val item = array.getJSONObject(index)
                val builder = Cookie.Builder()
                    .name(item.getString("name"))
                    .value(item.getString("value"))
                    .path(item.getString("path"))

                val domain = item.getString("domain")
                if (item.optBoolean("hostOnly", false)) {
                    builder.hostOnlyDomain(domain)
                } else {
                    builder.domain(domain)
                }

                val expiresAt = item.optLong("expiresAt", Long.MAX_VALUE)
                if (expiresAt != Long.MAX_VALUE) builder.expiresAt(expiresAt)
                if (item.optBoolean("secure", false)) builder.secure()
                if (item.optBoolean("httpOnly", false)) builder.httpOnly()

                val cookie = builder.build()
                cookies[key(cookie)] = cookie
            }
        }
    }

    private companion object {
        const val PREFS_NAME = "partshop_cookies"
        const val KEY_COOKIES = "cookies"
    }
}
