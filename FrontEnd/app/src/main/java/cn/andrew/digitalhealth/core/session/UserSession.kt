package cn.andrew.digitalhealth.core.session

import android.content.Context

object UserSession {
    private const val PREFS_NAME = "user_session"
    private const val KEY_TOKEN = "token"
    private const val KEY_USER_PHONE = "user_phone"

    var token: String = ""
        private set

    var userPhone: String = ""
        private set

    fun initialize(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        token = prefs.getString(KEY_TOKEN, "").orEmpty()
        userPhone = prefs.getString(KEY_USER_PHONE, "").orEmpty()
    }

    fun saveSession(context: Context, token: String, userPhone: String) {
        this.token = token
        this.userPhone = userPhone

        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_TOKEN, token)
            .putString(KEY_USER_PHONE, userPhone)
            .commit()
    }

    fun clearSession(context: Context) {
        token = ""
        userPhone = ""

        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    fun isLoggedIn(): Boolean = token.isNotBlank()
}
