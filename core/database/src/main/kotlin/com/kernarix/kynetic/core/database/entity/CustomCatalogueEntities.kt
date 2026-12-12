package com.kernarix.kynetic.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "user_exercise_override")
data class UserExerciseOverrideEntity(
    @PrimaryKey
    @ColumnInfo(name = "exercise_id")
    val exerciseId: String,
    @ColumnInfo(name = "custom_name")
    val customName: String? = null,
    @ColumnInfo(name = "custom_aliases_json")
    val customAliasesJson: String? = null,
    @ColumnInfo(name = "custom_description")
    val customDescription: String? = null,
    @ColumnInfo(name = "custom_instructions_json")
    val customInstructionsJson: String? = null,
    @ColumnInfo(name = "custom_notes")
    val customNotes: String? = null,
    @ColumnInfo(name = "is_archived_override")
    val isArchivedOverride: Boolean = false,
    @ColumnInfo(name = "updated_at_epoch_millis")
    val updatedAtEpochMillis: Long
)

@Entity(
    tableName = "custom_mapping",
    indices = [
        Index(value = ["exercise_id"]),
        Index(value = ["muscle_region_id"])
    ]
)
data class CustomMappingEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "exercise_id")
    val exerciseId: String,
    @ColumnInfo(name = "variant_id")
    val variantId: String? = null,
    @ColumnInfo(name = "muscle_region_id")
    val muscleRegionId: String,
    @ColumnInfo(name = "contribution_level")
    val contributionLevel: Int,
    @ColumnInfo(name = "role")
    val role: String,
    @ColumnInfo(name = "confidence")
    val confidence: String,
    @ColumnInfo(name = "rationale")
    val rationale: String,
    @ColumnInfo(name = "conditions")
    val conditions: List<String>,
    @ColumnInfo(name = "revision")
    val revision: Int,
    @ColumnInfo(name = "updated_at_epoch_millis")
    val updatedAtEpochMillis: Long
)

@Entity(
    tableName = "user_tag",
    indices = [
        Index(value = ["exercise_id"]),
        Index(value = ["tag_normalized"]),
        Index(value = ["exercise_id", "tag_normalized"], unique = true)
    ]
)
data class UserTagEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "exercise_id")
    val exerciseId: String,
    @ColumnInfo(name = "tag")
    val tag: String,
    @ColumnInfo(name = "tag_normalized")
    val tagNormalized: String,
    @ColumnInfo(name = "created_at_epoch_millis")
    val createdAtEpochMillis: Long
)
