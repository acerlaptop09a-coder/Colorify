package com.example.data

import com.example.color.ColorReading
import com.example.color.DisplayType
import kotlinx.coroutines.flow.Flow

class ColorifyRepository(
    private val savedColorDao: SavedColorDao,
    private val preferencesRepository: UserPreferencesRepository
) {
    val savedColors: Flow<List<SavedColorEntity>> = savedColorDao.getAllColors()
    val preferences: Flow<UserPreferences> = preferencesRepository.preferencesFlow

    suspend fun saveColor(reading: ColorReading): Long {
        return savedColorDao.insertColor(SavedColorEntity.fromReading(reading))
    }

    suspend fun restoreColor(entity: SavedColorEntity): Long {
        return savedColorDao.insertColor(entity)
    }

    suspend fun deleteColor(id: Long) {
        savedColorDao.deleteById(id)
    }

    suspend fun completeSetup(displayType: DisplayType) {
        preferencesRepository.completeSetup(displayType)
    }

    suspend fun setDisplayType(displayType: DisplayType) {
        preferencesRepository.setDisplayType(displayType)
    }

    suspend fun setDarkMode(isDark: Boolean) {
        preferencesRepository.setDarkMode(isDark)
    }
}
