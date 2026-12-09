package com.kernarix.kynetic.core.database.converter

import androidx.room.TypeConverter
import kotlinx.serialization.json.Json

class KyneticTypeConverters {
    @TypeConverter
    fun fromStringList(value: List<String>): String =
        Json.encodeToString(value)

    @TypeConverter
    fun toStringList(value: String): List<String> =
        if (value.isBlank()) emptyList() else Json.decodeFromString(value)
}
