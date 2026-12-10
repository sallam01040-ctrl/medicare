package com.medicare.android.ui

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.medicare.android.MedicareApp
import com.medicare.android.data.local.SessionPreferences
import com.medicare.android.data.local.ThemeMode
import com.medicare.android.data.model.AuthResponse
import com.medicare.android.data.model.LogoutRequest
import com.medicare.android.data.model.UserDto
import com.medicare.android.data.repository.ApiResult
import com.medicare.android.data.repository.MedicareRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SessionViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as MedicareApp
    val repository: MedicareRepository = app.repository
    val prefs: SessionPreferences = app.sessionPreferences

    val themeMode: StateFlow<ThemeMode> = prefs.themeModeFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, ThemeMode.SYSTEM)

    val language: StateFlow<String> = prefs.languageFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, "en")

    val baseUrl: StateFlow<String> = prefs.baseUrlFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, SessionPreferences.DEFAULT_BASE_URL)

    private val _user = MutableStateFlow<UserDto?>(null)
    val user: StateFlow<UserDto?> = _user.asStateFlow()

    private val _unreadCount = MutableStateFlow(0L)
    val unreadCount: StateFlow<Long> = _unreadCount.asStateFlow()

    private val _initializing = MutableStateFlow(true)
    val initializing: StateFlow<Boolean> = _initializing.asStateFlow()

    init {
        viewModelScope.launch {
            val savedLang = prefs.getLanguage()
            applyLocale(savedLang)
            refreshSession()
            _initializing.value = false
        }
    }

    suspend fun refreshSession() {
        val token = prefs.getAccessToken()
        if (token.isNullOrBlank()) {
            _user.value = null
            _unreadCount.value = 0L
            return
        }
        when (val res = repository.safeCall { it.getMe() }) {
            is ApiResult.Success -> {
                _user.value = res.data
                refreshUnreadCount()
            }
            is ApiResult.Error -> {
                if (res.status == 401) {
                    prefs.clearTokens()
                    _user.value = null
                    _unreadCount.value = 0L
                }
            }
        }
    }

    fun refreshUnreadCount() {
        viewModelScope.launch {
            when (val res = repository.safeCall { it.unreadNotificationCount() }) {
                is ApiResult.Success -> _unreadCount.value = res.data.count
                is ApiResult.Error -> {}
            }
        }
    }

    fun onAuthSuccess(auth: AuthResponse) {
        viewModelScope.launch {
            prefs.saveTokens(auth.accessToken, auth.refreshToken)
            _user.value = auth.user
            setLanguage(auth.user.preferredLanguage)
            refreshUnreadCount()
        }
    }

    fun updateUserSnapshot(updated: UserDto) {
        _user.value = updated
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefs.setThemeMode(mode) }
    }

    fun setLanguage(lang: String) {
        val normalized = if (lang == "ar") "ar" else "en"
        viewModelScope.launch {
            prefs.setLanguage(normalized)
            applyLocale(normalized)
        }
    }

    fun updateBaseUrl(url: String) {
        viewModelScope.launch {
            prefs.setBaseUrl(url)
            repository.invalidateClient()
        }
    }

    fun signOut() {
        viewModelScope.launch {
            val rt = prefs.getRefreshToken()
            if (!rt.isNullOrBlank()) {
                repository.safeCall { it.logout(LogoutRequest(rt)) }
            }
            prefs.clearTokens()
            _user.value = null
            _unreadCount.value = 0L
        }
    }

    private fun applyLocale(lang: String) {
        val target = LocaleListCompat.forLanguageTags(lang)
        if (AppCompatDelegate.getApplicationLocales() != target) {
            AppCompatDelegate.setApplicationLocales(target)
        }
    }
}
