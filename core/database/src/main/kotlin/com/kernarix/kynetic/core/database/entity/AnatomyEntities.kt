package com.kernarix.kynetic.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "body_region")
data class BodyRegionEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "name")
    val name: String,
    @ColumnInfo(name = "sort_order")
    val sortOrder: Int
)

@Entity(
    tableName = "muscle_group",
    foreignKeys = [
        ForeignKey(
            entity = BodyRegionEntity::class,
            parentColumns = ["id"],
            childColumns = ["body_region_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["body_region_id"])
    ]
)
data class MuscleGroupEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "body_region_id")
    val bodyRegionId: String,
    @ColumnInfo(name = "name")
    val name: String,
    @ColumnInfo(name = "sort_order")
    val sortOrder: Int
)

@Entity(
    tableName = "muscle",
    foreignKeys = [
        ForeignKey(
            entity = MuscleEntity::class,
            parentColumns = ["id"],
            childColumns = ["parent_id"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = BodyRegionEntity::class,
            parentColumns = ["id"],
            childColumns = ["body_region_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = MuscleGroupEntity::class,
            parentColumns = ["id"],
            childColumns = ["muscle_group_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["parent_id"]),
        Index(value = ["body_region_id"]),
        Index(value = ["muscle_group_id"])
    ]
)
data class MuscleEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "parent_id")
    val parentId: String?,
    @ColumnInfo(name = "body_region_id")
    val bodyRegionId: String,
    @ColumnInfo(name = "muscle_group_id")
    val muscleGroupId: String,
    @ColumnInfo(name = "name")
    val name: String,
    @ColumnInfo(name = "common_name")
    val commonName: String?,
    @ColumnInfo(name = "anatomical_level")
    val anatomicalLevel: String,
    @ColumnInfo(name = "side_mode")
    val sideMode: String,
    @ColumnInfo(name = "depth_layer")
    val depthLayer: String,
    @ColumnInfo(name = "description")
    val description: String,
    @ColumnInfo(name = "function_tags")
    val functionTags: List<String>,
    @ColumnInfo(name = "is_visible_in_3d")
    val isVisibleIn3D: Boolean,
    @ColumnInfo(name = "mesh_node_ids")
    val meshNodeIds: List<String>,
    @ColumnInfo(name = "source")
    val source: String,
    @ColumnInfo(name = "confidence_notes")
    val confidenceNotes: String,
    @ColumnInfo(name = "revision")
    val revision: Int
)
