package com.kernarix.kynetic.core.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

object DatabaseMigrations {

    val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `body_region` (
                    `id` TEXT NOT NULL,
                    `name` TEXT NOT NULL,
                    `sort_order` INTEGER NOT NULL,
                    PRIMARY KEY(`id`)
                )
                """.trimIndent()
            )

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `muscle_group` (
                    `id` TEXT NOT NULL,
                    `body_region_id` TEXT NOT NULL,
                    `name` TEXT NOT NULL,
                    `sort_order` INTEGER NOT NULL,
                    PRIMARY KEY(`id`),
                    FOREIGN KEY(`body_region_id`) REFERENCES `body_region`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_muscle_group_body_region_id` ON `muscle_group` (`body_region_id`)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `muscle` (
                    `id` TEXT NOT NULL,
                    `parent_id` TEXT,
                    `body_region_id` TEXT NOT NULL,
                    `muscle_group_id` TEXT NOT NULL,
                    `name` TEXT NOT NULL,
                    `common_name` TEXT,
                    `anatomical_level` TEXT NOT NULL,
                    `side_mode` TEXT NOT NULL,
                    `depth_layer` TEXT NOT NULL,
                    `description` TEXT NOT NULL,
                    `function_tags` TEXT NOT NULL,
                    `is_visible_in_3d` INTEGER NOT NULL,
                    `mesh_node_ids` TEXT NOT NULL,
                    `source` TEXT NOT NULL,
                    `confidence_notes` TEXT NOT NULL,
                    `revision` INTEGER NOT NULL,
                    PRIMARY KEY(`id`),
                    FOREIGN KEY(`parent_id`) REFERENCES `muscle`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL,
                    FOREIGN KEY(`body_region_id`) REFERENCES `body_region`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                    FOREIGN KEY(`muscle_group_id`) REFERENCES `muscle_group`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_muscle_parent_id` ON `muscle` (`parent_id`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_muscle_body_region_id` ON `muscle` (`body_region_id`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_muscle_muscle_group_id` ON `muscle` (`muscle_group_id`)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `equipment` (
                    `id` TEXT NOT NULL,
                    `name` TEXT NOT NULL,
                    `category` TEXT NOT NULL,
                    PRIMARY KEY(`id`)
                )
                """.trimIndent()
            )

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `movement_pattern` (
                    `id` TEXT NOT NULL,
                    `name` TEXT NOT NULL,
                    `description` TEXT NOT NULL,
                    PRIMARY KEY(`id`)
                )
                """.trimIndent()
            )

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `exercise_category` (
                    `id` TEXT NOT NULL,
                    `name` TEXT NOT NULL,
                    PRIMARY KEY(`id`)
                )
                """.trimIndent()
            )

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `mapping_source` (
                    `id` TEXT NOT NULL,
                    `title` TEXT NOT NULL,
                    `author_or_org` TEXT NOT NULL,
                    `url` TEXT,
                    `access_date` TEXT NOT NULL,
                    `license_note` TEXT NOT NULL,
                    PRIMARY KEY(`id`)
                )
                """.trimIndent()
            )

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `exercise` (
                    `id` TEXT NOT NULL,
                    `slug` TEXT NOT NULL,
                    `name` TEXT NOT NULL,
                    `description` TEXT NOT NULL,
                    `instructions` TEXT NOT NULL,
                    `form_mistakes` TEXT NOT NULL,
                    `safety_notes` TEXT NOT NULL,
                    `difficulty` TEXT,
                    `unilateral_mode` TEXT NOT NULL,
                    `is_bodyweight` INTEGER NOT NULL,
                    `is_timed` INTEGER NOT NULL,
                    `is_custom` INTEGER NOT NULL,
                    `source` TEXT NOT NULL,
                    `revision` INTEGER NOT NULL,
                    `is_archived` INTEGER NOT NULL,
                    PRIMARY KEY(`id`)
                )
                """.trimIndent()
            )
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_exercise_slug` ON `exercise` (`slug`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_exercise_name` ON `exercise` (`name`)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `exercise_alias` (
                    `exercise_id` TEXT NOT NULL,
                    `alias` TEXT NOT NULL,
                    `alias_normalized` TEXT NOT NULL,
                    PRIMARY KEY(`exercise_id`, `alias`),
                    FOREIGN KEY(`exercise_id`) REFERENCES `exercise`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_exercise_alias_exercise_id` ON `exercise_alias` (`exercise_id`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_exercise_alias_alias_normalized` ON `exercise_alias` (`alias_normalized`)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `exercise_equipment` (
                    `exercise_id` TEXT NOT NULL,
                    `equipment_id` TEXT NOT NULL,
                    PRIMARY KEY(`exercise_id`, `equipment_id`),
                    FOREIGN KEY(`exercise_id`) REFERENCES `exercise`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                    FOREIGN KEY(`equipment_id`) REFERENCES `equipment`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_exercise_equipment_exercise_id` ON `exercise_equipment` (`exercise_id`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_exercise_equipment_equipment_id` ON `exercise_equipment` (`equipment_id`)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `exercise_movement_pattern` (
                    `exercise_id` TEXT NOT NULL,
                    `movement_pattern_id` TEXT NOT NULL,
                    PRIMARY KEY(`exercise_id`, `movement_pattern_id`),
                    FOREIGN KEY(`exercise_id`) REFERENCES `exercise`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                    FOREIGN KEY(`movement_pattern_id`) REFERENCES `movement_pattern`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_exercise_movement_pattern_exercise_id` ON `exercise_movement_pattern` (`exercise_id`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_exercise_movement_pattern_movement_pattern_id` ON `exercise_movement_pattern` (`movement_pattern_id`)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `exercise_category_map` (
                    `exercise_id` TEXT NOT NULL,
                    `category_id` TEXT NOT NULL,
                    PRIMARY KEY(`exercise_id`, `category_id`),
                    FOREIGN KEY(`exercise_id`) REFERENCES `exercise`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                    FOREIGN KEY(`category_id`) REFERENCES `exercise_category`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_exercise_category_map_exercise_id` ON `exercise_category_map` (`exercise_id`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_exercise_category_map_category_id` ON `exercise_category_map` (`category_id`)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `exercise_variant` (
                    `id` TEXT NOT NULL,
                    `exercise_id` TEXT NOT NULL,
                    `name` TEXT NOT NULL,
                    `setup_notes` TEXT NOT NULL,
                    `revision` INTEGER NOT NULL,
                    PRIMARY KEY(`id`),
                    FOREIGN KEY(`exercise_id`) REFERENCES `exercise`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_exercise_variant_exercise_id` ON `exercise_variant` (`exercise_id`)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `exercise_muscle_mapping` (
                    `id` TEXT NOT NULL,
                    `exercise_id` TEXT NOT NULL,
                    `variant_id` TEXT,
                    `muscle_region_id` TEXT NOT NULL,
                    `contribution_level` INTEGER NOT NULL,
                    `role` TEXT NOT NULL,
                    `confidence` TEXT NOT NULL,
                    `rationale` TEXT NOT NULL,
                    `conditions` TEXT NOT NULL,
                    `source_ids` TEXT NOT NULL,
                    `review_status` TEXT NOT NULL,
                    `revision` INTEGER NOT NULL,
                    PRIMARY KEY(`id`),
                    FOREIGN KEY(`exercise_id`) REFERENCES `exercise`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                    FOREIGN KEY(`variant_id`) REFERENCES `exercise_variant`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                    FOREIGN KEY(`muscle_region_id`) REFERENCES `muscle`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_exercise_muscle_mapping_exercise_id` ON `exercise_muscle_mapping` (`exercise_id`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_exercise_muscle_mapping_variant_id` ON `exercise_muscle_mapping` (`variant_id`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_exercise_muscle_mapping_muscle_region_id` ON `exercise_muscle_mapping` (`muscle_region_id`)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `user_exercise_state` (
                    `exercise_id` TEXT NOT NULL,
                    `is_favorite` INTEGER NOT NULL,
                    `user_notes` TEXT NOT NULL,
                    `last_performed_epoch_millis` INTEGER,
                    PRIMARY KEY(`exercise_id`)
                )
                """.trimIndent()
            )
        }
    }
}
