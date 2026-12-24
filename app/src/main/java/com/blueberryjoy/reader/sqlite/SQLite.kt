package com.blueberryjoy.reader.sqlite

import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.blueberryjoy.reader.App

object SQLite {
    private var db: AppDatabase? = null

    @JvmStatic
    fun initialize() {
        db = Room.databaseBuilder(App.getAppContext(), AppDatabase::class.java, "app_db")
            .addMigrations(
                MIGRATION_1_2,
                MIGRATION_2_3,
                MIGRATION_3_4,
                MIGRATION_4_5,
                MIGRATION_5_6,
                MIGRATION_6_7
            )
            .build()
    }

    @JvmStatic
    fun getDb(): AppDatabase {
        if (db == null) initialize()
        return checkNotNull(db)
    }

    @JvmField
    val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(database: SupportSQLiteDatabase) {
            database.execSQL("ALTER TABLE pages ADD COLUMN state TEXT")
            database.execSQL(
                "CREATE TABLE pages_new (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "idx INTEGER NOT NULL, " +
                    "isCurrent INTEGER NOT NULL, " +
                    "state TEXT NOT NULL, " +
                    "url TEXT" +
                    ")"
            )
            database.execSQL(
                "INSERT INTO pages_new (id, idx, isCurrent, state, url) " +
                    "SELECT id, idx, isCurrent, COALESCE(state, ''), url FROM pages"
            )
            database.execSQL("DROP TABLE pages")
            database.execSQL("ALTER TABLE pages_new RENAME TO pages")
        }
    }

    @JvmField
    val MIGRATION_2_3 = object : Migration(2, 3) {
        override fun migrate(database: SupportSQLiteDatabase) {
            database.execSQL(
                "CREATE TABLE IF NOT EXISTS histories (" +
                    "id INTEGER PRIMARY KEY NOT NULL, " +
                    "timestamp INTEGER NOT NULL, " +
                    "url TEXT NOT NULL)"
            )
        }
    }

    @JvmField
    val MIGRATION_3_4 = object : Migration(3, 4) {
        override fun migrate(database: SupportSQLiteDatabase) {
            database.execSQL("DROP TABLE IF EXISTS histories")
            database.execSQL(
                "CREATE TABLE IF NOT EXISTS histories (" +
                    "id INTEGER PRIMARY KEY NOT NULL, " +
                    "timestamp INTEGER NOT NULL, " +
                    "url TEXT NOT NULL," +
                    "title TEXT NOT NULL)"
            )
        }
    }

    @JvmField
    val MIGRATION_4_5 = object : Migration(4, 5) {
        override fun migrate(database: SupportSQLiteDatabase) {
            database.execSQL("ALTER TABLE pages RENAME TO pages_old")
            database.execSQL(
                "CREATE TABLE pages (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "idx INTEGER NOT NULL, " +
                    "isCurrent INTEGER NOT NULL, " +
                    "state TEXT NOT NULL, " +
                    "url TEXT NOT NULL" +
                    ")"
            )
            database.execSQL(
                "INSERT INTO pages (id, idx, isCurrent, state, url) " +
                    "SELECT id, idx, isCurrent, state, COALESCE(url, '') FROM pages_old"
            )
            database.execSQL("DROP TABLE pages_old")
        }
    }

    @JvmField
    val MIGRATION_5_6 = object : Migration(5, 6) {
        override fun migrate(database: SupportSQLiteDatabase) {
            database.execSQL("ALTER TABLE pages ADD COLUMN isPrivate INTEGER NOT NULL DEFAULT 0")
        }
    }

    @JvmField
    val MIGRATION_6_7 = object : Migration(6, 7) {
        override fun migrate(database: SupportSQLiteDatabase) {
            database.execSQL("ALTER TABLE pages ADD COLUMN `position` INTEGER NOT NULL DEFAULT 0")
            database.execSQL("UPDATE pages SET `position` = id")
        }
    }
}
