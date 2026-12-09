package com.kernarix.kynetic.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Junction
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "equipment")
data class EquipmentEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "name")
    val name: String,
    @ColumnInfo(name = "category")
    val category: String
)

@Entity(tableName = "movement_pattern")
data class MovementPatternEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "name")
    val name: String,
    @ColumnInfo(name = "description")
    val description: String
)

@Entity(tableName = "exercise_category")
data class ExerciseCategoryEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "name")
    val name: String
)

@Entity(tableName = "mapping_source")
data class MappingSourceEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "title")
    val title: String,
    @ColumnInfo(name = "author_or_org")
    val authorOrOrg: String,
    @ColumnInfo(name = "url")
    val url: String?,
    @ColumnInfo(name = "access_date")
    val accessDate: String,
    @ColumnInfo(name = "license_note")
    val licenseNote: String
)

@Entity(
    tableName = "exercise",
    indices = [
        Index(value = ["slug"], unique = true),
        Index(value = ["name"])
    ]
)
data class ExerciseEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "slug")
    val slug: String,
    @ColumnInfo(name = "name")
    val name: String,
    @ColumnInfo(name = "description")
    val description: String,
    @ColumnInfo(name = "instructions")
    val instructions: List<String>,
    @ColumnInfo(name = "form_mistakes")
    val formMistakes: List<String>,
    @ColumnInfo(name = "safety_notes")
    val safetyNotes: List<String>,
    @ColumnInfo(name = "difficulty")
    val difficulty: String?,
    @ColumnInfo(name = "unilateral_mode")
    val unilateralMode: String,
    @ColumnInfo(name = "is_bodyweight")
    val isBodyweight: Boolean,
    @ColumnInfo(name = "is_timed")
    val isTimed: Boolean,
    @ColumnInfo(name = "is_custom")
    val isCustom: Boolean,
    @ColumnInfo(name = "source")
    val source: String,
    @ColumnInfo(name = "revision")
    val revision: Int,
    @ColumnInfo(name = "is_archived")
    val isArchived: Boolean
)

@Entity(
    tableName = "exercise_alias",
    primaryKeys = ["exercise_id", "alias"],
    foreignKeys = [
        ForeignKey(
            entity = ExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["exercise_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["exercise_id"]),
        Index(value = ["alias_normalized"])
    ]
)
data class ExerciseAliasEntity(
    @ColumnInfo(name = "exercise_id")
    val exerciseId: String,
    @ColumnInfo(name = "alias")
    val alias: String,
    @ColumnInfo(name = "alias_normalized")
    val aliasNormalized: String
)

@Entity(
    tableName = "exercise_equipment",
    primaryKeys = ["exercise_id", "equipment_id"],
    foreignKeys = [
        ForeignKey(
            entity = ExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["exercise_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = EquipmentEntity::class,
            parentColumns = ["id"],
            childColumns = ["equipment_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["exercise_id"]),
        Index(value = ["equipment_id"])
    ]
)
data class ExerciseEquipmentCrossRef(
    @ColumnInfo(name = "exercise_id")
    val exerciseId: String,
    @ColumnInfo(name = "equipment_id")
    val equipmentId: String
)

@Entity(
    tableName = "exercise_movement_pattern",
    primaryKeys = ["exercise_id", "movement_pattern_id"],
    foreignKeys = [
        ForeignKey(
            entity = ExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["exercise_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = MovementPatternEntity::class,
            parentColumns = ["id"],
            childColumns = ["movement_pattern_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["exercise_id"]),
        Index(value = ["movement_pattern_id"])
    ]
)
data class ExerciseMovementPatternCrossRef(
    @ColumnInfo(name = "exercise_id")
    val exerciseId: String,
    @ColumnInfo(name = "movement_pattern_id")
    val movementPatternId: String
)

@Entity(
    tableName = "exercise_category_map",
    primaryKeys = ["exercise_id", "category_id"],
    foreignKeys = [
        ForeignKey(
            entity = ExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["exercise_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ExerciseCategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["category_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["exercise_id"]),
        Index(value = ["category_id"])
    ]
)
data class ExerciseCategoryCrossRef(
    @ColumnInfo(name = "exercise_id")
    val exerciseId: String,
    @ColumnInfo(name = "category_id")
    val categoryId: String
)

@Entity(
    tableName = "exercise_variant",
    foreignKeys = [
        ForeignKey(
            entity = ExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["exercise_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["exercise_id"])
    ]
)
data class ExerciseVariantEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "exercise_id")
    val exerciseId: String,
    @ColumnInfo(name = "name")
    val name: String,
    @ColumnInfo(name = "setup_notes")
    val setupNotes: String,
    @ColumnInfo(name = "revision")
    val revision: Int
)

@Entity(
    tableName = "exercise_muscle_mapping",
    foreignKeys = [
        ForeignKey(
            entity = ExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["exercise_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ExerciseVariantEntity::class,
            parentColumns = ["id"],
            childColumns = ["variant_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = MuscleEntity::class,
            parentColumns = ["id"],
            childColumns = ["muscle_region_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["exercise_id"]),
        Index(value = ["variant_id"]),
        Index(value = ["muscle_region_id"])
    ]
)
data class ExerciseMuscleMappingEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "exercise_id")
    val exerciseId: String,
    @ColumnInfo(name = "variant_id")
    val variantId: String?,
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
    @ColumnInfo(name = "source_ids")
    val sourceIds: List<String>,
    @ColumnInfo(name = "review_status")
    val reviewStatus: String,
    @ColumnInfo(name = "revision")
    val revision: Int
)

@Entity(tableName = "user_exercise_state")
data class UserExerciseStateEntity(
    @PrimaryKey
    @ColumnInfo(name = "exercise_id")
    val exerciseId: String,
    @ColumnInfo(name = "is_favorite")
    val isFavorite: Boolean = false,
    @ColumnInfo(name = "user_notes")
    val userNotes: String = "",
    @ColumnInfo(name = "last_performed_epoch_millis")
    val lastPerformedEpochMillis: Long? = null
)

data class ExerciseWithRelations(
    @Embedded val exercise: ExerciseEntity,
    @Relation(parentColumn = "id", entityColumn = "exercise_id")
    val aliases: List<ExerciseAliasEntity>,
    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(
            value = ExerciseEquipmentCrossRef::class,
            parentColumn = "exercise_id",
            entityColumn = "equipment_id"
        )
    )
    val equipment: List<EquipmentEntity>,
    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(
            value = ExerciseMovementPatternCrossRef::class,
            parentColumn = "exercise_id",
            entityColumn = "movement_pattern_id"
        )
    )
    val movementPatterns: List<MovementPatternEntity>,
    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(
            value = ExerciseCategoryCrossRef::class,
            parentColumn = "exercise_id",
            entityColumn = "category_id"
        )
    )
    val categories: List<ExerciseCategoryEntity>,
    @Relation(parentColumn = "id", entityColumn = "exercise_id")
    val variants: List<ExerciseVariantEntity>,
    @Relation(parentColumn = "id", entityColumn = "exercise_id")
    val mappings: List<ExerciseMuscleMappingEntity>,
    @Relation(parentColumn = "id", entityColumn = "exercise_id")
    val userState: UserExerciseStateEntity?
)
