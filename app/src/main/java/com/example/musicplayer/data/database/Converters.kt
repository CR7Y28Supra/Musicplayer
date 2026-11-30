package com.example.musicplayer.data.database

import androidx.room.TypeConverter
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class Converters {
    private val json = Json { ignoreUnknownKeys = true }

    @TypeConverter
    fun stringToList(value: String?): List<String> = value?.let {
        json.decodeFromString<List<String>>(it)
    } ?: emptyList()

    @TypeConverter
    fun listToString(value: List<String>): String = json.encodeToString(value)

    @TypeConverter
    fun stringToFloatArray(value: String?): FloatArray = value?.let {
        json.decodeFromString<FloatArray>(it)
    } ?: floatArrayOf()

    @TypeConverter
    fun floatArrayToString(value: FloatArray): String = json.encodeToString(value)
}
