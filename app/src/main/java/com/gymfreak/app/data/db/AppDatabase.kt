package com.gymfreak.app.data.db

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [
        ExerciseEntity::class, PlanEntity::class, PlanDayEntity::class, PlanExerciseEntity::class,
        SessionEntity::class, SetLogEntity::class, SettingEntity::class,
        DailyHealthEntity::class, ExternalWorkoutEntity::class,
        CheckInEntity::class, PointsEntryEntity::class, ScheduleOverrideEntity::class,
        BodyWeightEntity::class, TrainingEntity::class,
    ],
    version = 5,
    exportSchema = true,
    autoMigrations = [AutoMigration(from = 1, to = 2), AutoMigration(from = 2, to = 3), AutoMigration(from = 3, to = 4)],
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun exerciseDao(): ExerciseDao
    abstract fun planDao(): PlanDao
    abstract fun sessionDao(): SessionDao
    abstract fun settingsDao(): SettingsDao
    abstract fun healthDao(): HealthDao
    abstract fun gamificationDao(): GamificationDao
    abstract fun profileDao(): ProfileDao

    companion object {
        const val NAME = "gymfreak.db"

        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, NAME)
                // Future schema changes: bump version and add Migration / @AutoMigration here.
                .addMigrations(MIGRATION_4_5)
                .build()
    }
}
