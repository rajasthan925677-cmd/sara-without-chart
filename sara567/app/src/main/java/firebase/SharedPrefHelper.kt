package firebase

import android.content.Context

object SharedPrefHelper {

    private const val PREF_NAME = "MyAppPref"
    private const val KEY_IS_LOGGED_IN = "isLoggedIn"
    private const val KEY_MOBILE = "loggedInMobile"
    private const val KEY_UID = "loggedInUID" // Added for UID storage
    private const val KEY_USERNAME = "loggedInUsername"
    private const val KEY_BALANCE = "userBalance"

    fun setLoggedIn(context: Context, mobile: String, uid: String, username: String? = null) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_IS_LOGGED_IN, true)
            .putString(KEY_MOBILE, mobile)
            .putString(KEY_UID, uid) // Store UID
            .putString(KEY_USERNAME, username)
            .apply()
    }

    fun isLoggedIn(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_IS_LOGGED_IN, false)
    }

    fun getMobile(context: Context): String? {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_MOBILE, null)
    }

    fun getUID(context: Context): String? {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_UID, null)
    }

    fun getUsername(context: Context): String? {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_USERNAME, null)
    }

    fun setBalance(context: Context, balance: Long) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs.edit().putLong(KEY_BALANCE, balance).apply()
    }

    fun getBalance(context: Context): Long {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return prefs.getLong(KEY_BALANCE, 0L)
    }

    fun logout(context: Context) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs.edit().clear().apply()
    }

    // Add to existing SharedPrefHelper.kt
    fun setBankDetails(context: Context, upiId: String, bankName: String, accountNo: String, ifsc: String, holder: String) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString("upiId", upiId)
            .putString("bankName", bankName)
            .putString("accountNo", accountNo)
            .putString("ifsc", ifsc)
            .putString("holder", holder)
            .apply()
    }

    fun getBankDetails(context: Context): Map<String, String> {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return mapOf(
            "upiId" to (prefs.getString("upiId", "") ?: ""),
            "bankName" to (prefs.getString("bankName", "") ?: ""),
            "accountNo" to (prefs.getString("accountNo", "") ?: ""),
            "ifsc" to (prefs.getString("ifsc", "") ?: ""),
            "holder" to (prefs.getString("holder", "") ?: "")
        )
    }
}