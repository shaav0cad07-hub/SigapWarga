package com.kelompok.sigapwarga.ui.auth

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.kelompok.sigapwarga.data.local.AppDatabase
import com.kelompok.sigapwarga.data.local.SessionManager
import com.kelompok.sigapwarga.data.repository.SigapWargaRepository
import kotlinx.coroutines.launch

class AuthViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: SigapWargaRepository
    val sessionManager = SessionManager(application)

    private val _authSuccess = MutableLiveData<Boolean>()
    val authSuccess: LiveData<Boolean> = _authSuccess

    private val _authError = MutableLiveData<String?>()
    val authError: LiveData<String?> = _authError

    init {
        val db = AppDatabase.getDatabase(application)
        repository = SigapWargaRepository(db.userDao(), db.reportDao())
        viewModelScope.launch { repository.ensureAdminSeeded() }
    }

    fun loginWithEmail(email: String, password: String) = viewModelScope.launch {
        if (email.isBlank() || password.isBlank()) {
            _authError.value = "Email dan password wajib diisi!"
            return@launch
        }
        val user = repository.login(email, password)
        if (user != null) {
            sessionManager.saveSession(user.fullName, user.email, user.role)
            _authSuccess.value = true
        } else {
            _authError.value = "Email atau password salah!"
        }
    }

    fun registerCitizen(fullName: String, email: String, password: String) = viewModelScope.launch {
        if (fullName.isBlank() || email.isBlank() || password.length < 4) {
            _authError.value = "Lengkapi semua kolom (password minimal 4 karakter)."
            return@launch
        }
        val result = repository.registerCitizen(fullName, email, password)
        result.onSuccess { user ->
            sessionManager.saveSession(user.fullName, user.email, user.role)
            _authSuccess.value = true
        }.onFailure { err ->
            _authError.value = err.message
        }
    }

    fun loginWithGoogleProfile(name: String, googleEmail: String) = viewModelScope.launch {
        val user = repository.loginOrRegisterGoogle(name, googleEmail)
        sessionManager.saveSession(user.fullName, user.email, user.role)
        _authSuccess.value = true
    }

    fun enterGuestMode() {
        sessionManager.saveSession(
            name = "Warga (Tamu Anonim)",
            email = "GUEST",
            role = SessionManager.ROLE_GUEST
        )
        _authSuccess.value = true
    }
}