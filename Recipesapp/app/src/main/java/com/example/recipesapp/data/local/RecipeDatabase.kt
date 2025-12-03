// Package declaration - organizes classes into data.local namespace
package com.example.recipesapp.data.local

// Import Android Context - needed to create database
import android.content.Context
// Import Room annotations and classes
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * RecipeDatabase - Room database holder class
 * Purpose: Provides database instance and DAOs
 * Pattern: Singleton (only one instance exists)
 *
 * @Database annotation parameters:
 * - entities = list of table classes
 * - version = database version (increment on schema changes)
 * - exportSchema = false (don't export schema to folder)
 */
@Database(entities = [RecipeEntity::class], version = 1, exportSchema = false)
abstract class RecipeDatabase : RoomDatabase() { // Extends RoomDatabase base class

    /**
     * Provide DAO access
     * Room implements this method at compile time
     * Returns: RecipeDao instance
     */
    abstract fun recipeDao(): RecipeDao

    // Companion object - holds static members
    companion object {

        /**
         * Singleton instance of database
         * @Volatile ensures visibility across threads
         * Only one instance exists throughout app lifecycle
         */
        @Volatile
        private var INSTANCE: RecipeDatabase? = null

        /**
         * Get database instance (Singleton pattern)
         * Thread-safe: synchronized{} prevents race conditions
         *
         * Process:
         * 1. Check if INSTANCE already exists
         * 2. If exists, return it
         * 3. If null, create new database (only once)
         * 4. Store in INSTANCE and return
         */
        fun getDatabase(context: Context): RecipeDatabase {
            // Return existing instance, or create new one if null
            return INSTANCE ?: synchronized(this) {
                // Double-check locking pattern
                // Build database using Room.databaseBuilder
                val instance = Room.databaseBuilder(
                    context.applicationContext, // Application context (not activity context)
                    RecipeDatabase::class.java, // Database class
                    "recipe_database" // Database file name in device storage
                )
                    // fallbackToDestructiveMigration = delete & recreate DB on version change
                    // In production, use proper migrations instead
                    .fallbackToDestructiveMigration()
                    // Build the database instance
                    .build()

                // Save instance to INSTANCE variable
                INSTANCE = instance

                // Return the instance
                instance
            }
        }
    }
}

/**
 * Database Storage Location:
 * /data/data/com.example.recipesapp/databases/recipe_database
 *
 * This creates 3 files:
 * - recipe_database (main database file)
 * - recipe_database-shm (shared memory file)
 * - recipe_database-wal (write-ahead log)
 */

