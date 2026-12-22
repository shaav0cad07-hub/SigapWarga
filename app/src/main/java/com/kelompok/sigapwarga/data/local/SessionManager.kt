package com.kelompok.sigapwarga.data.local

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import java.text.SimpleDateFormat
import java.util.*

class SessionManager(private val context: Context) {
    private val prefs = context.getSharedPreferences("sigapwarga_session_prefs", Context.MODE_PRIVATE)

    companion object {
        const val ROLE_ADMIN = "ADMIN"
        const val ROLE_CITIZEN = "CITIZEN"
        const val ROLE_GUEST = "GUEST"
        const val MAX_GUEST_DAILY_LIMIT = 2
    }

    fun saveSession(name: String, email: String, role: String) {
        prefs.edit()
            .putBoolean("is_logged_in", true)
            .putString("user_name", name)
            .putString("user_email", email)
            .putString("user_role", role)
            .apply()
    }

    fun isLoggedIn(): Boolean = prefs.getBoolean("is_logged_in", false)
    fun getUserName(): String = prefs.getString("user_name", "Warga (Tamu Anonim)") ?: "Warga (Tamu Anonim)"
    fun getUserEmail(): String = prefs.getString("user_email", "GUEST") ?: "GUEST"
    fun getUserRole(): String = prefs.getString("user_role", ROLE_GUEST) ?: ROLE_GUEST

    fun logout() {
        prefs.edit()
            .remove("is_logged_in")
            .remove("user_name")
            .remove("user_email")
            .remove("user_role")
            .apply()
    }

    fun getRemainingGuestQuota(): Int {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val savedDate = prefs.getString("guest_quota_date", "")
        if (savedDate != today) {
            prefs.edit().putString("guest_quota_date", today).putInt("guest_quota_used", 0).apply()
            return MAX_GUEST_DAILY_LIMIT
        }
        val used = prefs.getInt("guest_quota_used", 0)
        return (MAX_GUEST_DAILY_LIMIT - used).coerceAtLeast(0)
    }

    fun incrementGuestQuotaUsed() {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val remaining = getRemainingGuestQuota()
        val usedNow = (MAX_GUEST_DAILY_LIMIT - remaining) + 1
        prefs.edit().putString("guest_quota_date", today).putInt("guest_quota_used", usedNow).apply()
    }

    fun isInternetAvailable(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return false
        val capabilities = cm.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}