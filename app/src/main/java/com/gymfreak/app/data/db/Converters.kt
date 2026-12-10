package com.gymfreak.app.data.db

import androidx.room.TypeConverter
import kotlinx.serialization.json.Json

class Converters {
    @TypeConverter fun stringsToJson(value: List<String>): String = Json.encodeToString(value)
    @TypeConverter fun jsonToStrings(value: String): List<String> = Json.decodeFromString(value)
    @TypeConverter fun intsToJson(value: List<Int>): String = Json.encodeToString(value)
    @TypeConverter fun jsonToInts(value: String): List<Int> = Json.decodeFromString(value)
    @TypeConverter fun formToJson(value: FormGuide?): String? = value?.let { Json.encodeToString(it) }
    @TypeConverter fun jsonToForm(value: String?): FormGuide? = value?.let { json.decodeFromString<FormGuide>(it) }

    @TypeConverter fun metricsToJson(value: Map<String, Double>): String = Json.encodeToString(value)
    @TypeConverter fun jsonToMetrics(value: String): Map<String, Double> = if (value.isBlank()) emptyMap() else json.decodeFromString(value)

    private companion object { val json = Json { ignoreUnknownKeys = true } }
}
