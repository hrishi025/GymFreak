package com.gymfreak.app.data.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * v5 separates reusable trainings from weekdays. Every non-rest day (or day with exercises) becomes a training that
 * reuses the day's id, so its exercises move over unchanged and the day points at it.
 */
val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `trainings` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `notes` TEXT NOT NULL, `createdAt` INTEGER NOT NULL)")
        db.execSQL(
            """
            INSERT INTO trainings (id, name, notes, createdAt)
            SELECT d.id, d.title, d.notes, COALESCE(p.createdAt, 0) FROM plan_days d LEFT JOIN plans p ON p.id = d.planId
            WHERE d.isRestDay = 0 OR d.id IN (SELECT dayId FROM plan_exercises)
            """.trimIndent()
        )

        db.execSQL("CREATE TABLE IF NOT EXISTS `plan_days_new` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `planId` INTEGER NOT NULL, `dayOfWeek` INTEGER NOT NULL, `title` TEXT NOT NULL, `notes` TEXT NOT NULL, `isRestDay` INTEGER NOT NULL, `trainingId` INTEGER, FOREIGN KEY(`planId`) REFERENCES `plans`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , FOREIGN KEY(`trainingId`) REFERENCES `trainings`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL )")
        db.execSQL(
            """
            INSERT INTO plan_days_new (id, planId, dayOfWeek, title, notes, isRestDay, trainingId)
            SELECT id, planId, dayOfWeek,
                   CASE WHEN id IN (SELECT id FROM trainings) THEN title ELSE 'Rest' END,
                   notes,
                   CASE WHEN id IN (SELECT id FROM trainings) THEN 0 ELSE 1 END,
                   CASE WHEN id IN (SELECT id FROM trainings) THEN id ELSE NULL END
            FROM plan_days
            """.trimIndent()
        )

        db.execSQL("CREATE TABLE IF NOT EXISTS `plan_exercises_new` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `trainingId` INTEGER NOT NULL, `exerciseId` TEXT NOT NULL, `position` INTEGER NOT NULL, `targets` TEXT NOT NULL, `targetWeightKg` REAL, `restSeconds` INTEGER NOT NULL, `perSide` INTEGER NOT NULL, `notes` TEXT NOT NULL, FOREIGN KEY(`trainingId`) REFERENCES `trainings`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , FOREIGN KEY(`exerciseId`) REFERENCES `exercises`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )")
        db.execSQL(
            """
            INSERT INTO plan_exercises_new (id, trainingId, exerciseId, position, targets, targetWeightKg, restSeconds, perSide, notes)
            SELECT id, dayId, exerciseId, position, targets, targetWeightKg, restSeconds, perSide, notes FROM plan_exercises
            """.trimIndent()
        )

        db.execSQL("DROP TABLE plan_exercises")
        db.execSQL("DROP TABLE plan_days")
        db.execSQL("ALTER TABLE plan_days_new RENAME TO plan_days")
        db.execSQL("ALTER TABLE plan_exercises_new RENAME TO plan_exercises")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_plan_days_planId` ON `plan_days` (`planId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_plan_days_trainingId` ON `plan_days` (`trainingId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_plan_exercises_trainingId` ON `plan_exercises` (`trainingId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_plan_exercises_exerciseId` ON `plan_exercises` (`exerciseId`)")
    }
}
