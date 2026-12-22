package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.color.ColorReading

@Entity(tableName = "saved_colors")
data class SavedColorEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val hexCode: String,
    val red: Int,
    val green: Int,
    val blue: Int,
    val hue: Int,
    val saturation: Int,
    val lightness: Int,
    val colorName: String,
    val displayProfile: String,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun toColorReading(): ColorReading = ColorReading(
        red = red,
        green = green,
        blue = blue,
        hexCode = hexCode,
        hue = hue,
        saturation = saturation,
        lightness = lightness,
        colorName = colorName,
        displayProfile = displayProfile
    )

    companion object {
        fun fromReading(reading: ColorReading): SavedColorEntity = SavedColorEntity(
            hexCode = reading.hexCode,
            red = reading.red,
            green = reading.green,
            blue = reading.blue,
            hue = reading.hue,
            saturation = reading.saturation,
            lightness = reading.lightness,
            colorName = reading.colorName,
            displayProfile = reading.displayProfile,
            createdAt = System.currentTimeMillis()
        )
    }
}
