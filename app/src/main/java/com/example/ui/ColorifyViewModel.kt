package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.color.ColorReading
import com.example.color.DisplayType
import com.example.data.ColorifyDatabase
import com.example.data.ColorifyRepository
import com.example.data.SavedColorEntity
import com.example.data.UserPreferences
import com.example.data.UserPreferencesRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppDestination {
    SETUP, HOME, SCANNER, SAVED, DETAIL
}

data class SnackbarEvent(
    val message: String,
    val undoEntity: SavedColorEntity? = null
)

class ColorifyViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: ColorifyRepository

    val preferences: StateFlow<UserPreferences?>
    val savedColors: StateFlow<List<SavedColorEntity>>

    private val _currentDestination = MutableStateFlow(AppDestination.HOME)
    val currentDestination: StateFlow<AppDestination> = _currentDestination.asStateFlow()

    private val _activeSwatch = MutableStateFlow<ColorReading?>(null)
    val activeSwatch: StateFlow<ColorReading?> = _activeSwatch.asStateFlow()

    private val _isActiveSwatchSaved = MutableStateFlow(false)
    val isActiveSwatchSaved: StateFlow<Boolean> = _isActiveSwatchSaved.asStateFlow()

    private val _selectedDetailId = MutableStateFlow<Long?>(null)
    val selectedDetailId: StateFlow<Long?> = _selectedDetailId.asStateFlow()

    private val _pendingSetupDisplayType = MutableStateFlow(DisplayType.AMOLED)
    val pendingSetupDisplayType: StateFlow<DisplayType> = _pendingSetupDisplayType.asStateFlow()

    private val _hasInitializedRoute = MutableStateFlow(false)

    private val _snackbarEvents = MutableSharedFlow<SnackbarEvent>(extraBufferCapacity = 4)
    val snackbarEvents: SharedFlow<SnackbarEvent> = _snackbarEvents.asSharedFlow()

    init {
        val db = ColorifyDatabase.getDatabase(application)
        val prefsRepo = UserPreferencesRepository(application)
        repository = ColorifyRepository(db.savedColorDao(), prefsRepo)

        preferences = repository.preferences.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

        savedColors = repository.savedColors.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        viewModelScope.launch {
            preferences.collect { prefs ->
                if (prefs != null && !_hasInitializedRoute.value) {
                    _pendingSetupDisplayType.value = prefs.displayType
                    _currentDestination.value = if (prefs.hasCompletedSetup) {
                        AppDestination.HOME
                    } else {
                        AppDestination.SETUP
                    }
                    _hasInitializedRoute.value = true
                }
            }
        }
    }

    fun selectSetupDisplayType(type: DisplayType) {
        _pendingSetupDisplayType.value = type
    }

    fun completeSetup(displayType: DisplayType = _pendingSetupDisplayType.value) {
        viewModelScope.launch {
            repository.completeSetup(displayType)
            _currentDestination.value = AppDestination.HOME
        }
    }

    fun skipSetup() {
        viewModelScope.launch {
            val defaultType = preferences.value?.displayType ?: DisplayType.AMOLED
            repository.completeSetup(defaultType)
            _currentDestination.value = AppDestination.HOME
        }
    }

    fun toggleDarkMode() {
        val current = preferences.value?.isDarkMode ?: false
        viewModelScope.launch {
            repository.setDarkMode(!current)
        }
    }

    fun navigateToHome() {
        _currentDestination.value = AppDestination.HOME
    }

    fun navigateToSaved() {
        discardUnsavedSwatch()
        _currentDestination.value = AppDestination.SAVED
    }

    fun navigateToScanner() {
        discardUnsavedSwatch()
        _currentDestination.value = AppDestination.SCANNER
    }

    private fun discardUnsavedSwatch() {
        if (!_isActiveSwatchSaved.value) {
            _activeSwatch.value = null
        }
    }

    /**
     * Clears the active swatch card on Home back to the serene blank state.
     * If it was not yet saved by swiping left/right, it is discarded without persisting.
     */
    fun clearActiveSwatch() {
        _activeSwatch.value = null
        _isActiveSwatchSaved.value = false
    }

    fun navigateToDetail(id: Long) {
        _selectedDetailId.value = id
        _currentDestination.value = AppDestination.DETAIL
    }

    fun navigateBack() {
        _currentDestination.value = when (_currentDestination.value) {
            AppDestination.DETAIL -> AppDestination.SAVED
            AppDestination.SCANNER -> AppDestination.HOME
            AppDestination.SAVED -> AppDestination.HOME
            else -> _currentDestination.value
        }
    }

    /**
     * Loads a scanned color onto the Home swatch card WITHOUT saving it to storage.
     * It is only persisted locally when the user slides the palette card left or right.
     */
    fun onColorCaptured(reading: ColorReading) {
        _activeSwatch.value = reading
        _isActiveSwatchSaved.value = false
        _currentDestination.value = AppDestination.HOME
    }

    /**
     * Persists the active Home swatch locally when the user slides the card left or right.
     */
    fun saveActiveSwatchBySwipe(): Boolean {
        val swatch = _activeSwatch.value ?: return false
        if (_isActiveSwatchSaved.value) {
            viewModelScope.launch {
                _snackbarEvents.emit(SnackbarEvent("Already saved ${swatch.hexCode}"))
            }
            return false
        }
        _isActiveSwatchSaved.value = true
        viewModelScope.launch {
            repository.saveColor(swatch)
            _snackbarEvents.emit(SnackbarEvent("Saved ${swatch.hexCode} locally"))
        }
        return true
    }

    fun deleteSavedColor(entity: SavedColorEntity) {
        viewModelScope.launch {
            repository.deleteColor(entity.id)
            if (_currentDestination.value == AppDestination.DETAIL && _selectedDetailId.value == entity.id) {
                _selectedDetailId.value = null
                _currentDestination.value = AppDestination.SAVED
            }
            _snackbarEvents.emit(
                SnackbarEvent(
                    message = "Deleted ${entity.hexCode}",
                    undoEntity = entity
                )
            )
        }
    }

    fun undoDelete(entity: SavedColorEntity) {
        viewModelScope.launch {
            repository.restoreColor(entity)
        }
    }

    fun notifyCopied(label: String) {
        viewModelScope.launch {
            _snackbarEvents.emit(SnackbarEvent("Copied $label"))
        }
    }
}
