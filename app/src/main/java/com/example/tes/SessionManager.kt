package com.example.tes

import android.content.Context
import android.content.SharedPreferences

class SessionManager(context: Context) {
    private val pref: SharedPreferences = context.getSharedPreferences("SesiGudangOSM", Context.MODE_PRIVATE)
    private val editor: SharedPreferences.Editor = pref.edit()

    companion object {
        private const val IS_LOGIN = "isLoggedIn"
        private const val KEY_ID = "userId"
        private const val KEY_NAMA = "userNama"
        private const val KEY_ROLE = "userRole"
        private const val KEY_REMEMBER = "rememberMe"
        private const val KEY_SAVED_USER = "savedUser"
    }

    fun buatSesiLogin(id: Int, nama: String, role: String) {
        editor.putBoolean(IS_LOGIN, true)
        editor.putInt(KEY_ID, id)
        editor.putString(KEY_NAMA, nama)
        editor.putString(KEY_ROLE, role)
        editor.apply()
    }

    fun setRememberMe(remember: Boolean, username: String? = null) {
        editor.putBoolean(KEY_REMEMBER, remember)
        if (remember) {
            editor.putString(KEY_SAVED_USER, username)
        } else {
            editor.remove(KEY_SAVED_USER)
        }
        editor.apply()
    }

    fun isRememberMe(): Boolean = pref.getBoolean(KEY_REMEMBER, false)
    fun getSavedUser(): String? = pref.getString(KEY_SAVED_USER, "")

    fun isLogin(): Boolean = pref.getBoolean(IS_LOGIN, false)
    fun getRole(): String? = pref.getString(KEY_ROLE, null)
    fun getId(): Int = pref.getInt(KEY_ID, 0)
    fun getUserId(): Int = pref.getInt(KEY_ID, 0)
    fun getNama(): String? = pref.getString(KEY_NAMA, "")

    fun hapusSesi() {
        // Jangan hapus status Remember Me saat logout biasa
        editor.remove(IS_LOGIN)
        editor.remove(KEY_ID)
        editor.remove(KEY_NAMA)
        editor.remove(KEY_ROLE)
        editor.apply()
    }
}