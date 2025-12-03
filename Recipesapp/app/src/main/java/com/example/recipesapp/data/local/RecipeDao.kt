// Package declaration - organizes classes into data.local namespace
package com.example.recipesapp.data.local

// Import LiveData - lifecycle-aware observable data holder
import androidx.lifecycle.LiveData
// Import Room annotations for database operations
import androidx.room.*

/**
 * RecipeDao - Data Access Object for Recipe table
 * Purpose: Defines database queries for CRUD operations
 * Room auto-generates implementation at compile time
 * Used by: RecipeRepository
 */
@Dao // Marks this as a Room DAO interface
interface RecipeDao {

    /**
     * Get all recipes from database, sorted alphabetically by name
     * Returns: LiveData<List<RecipeEntity>> - auto-updates when DB changes
     * SQL: SELECT * FROM recipes ORDER BY name ASC
     */
    @Query("SELECT * FROM recipes ORDER BY name ASC")
    fun getAllRecipes(): LiveData<List<RecipeEntity>>

    /**
     * Get single recipe by ID
     * Returns: LiveData that emits null if recipe not found
     * Used by: RecipeDetailFragment to display recipe details
     */
    @Query("SELECT * FROM recipes WHERE id = :recipeId")
    fun getRecipeById(recipeId: String): LiveData<RecipeEntity?>

    /**
     * Get single recipe by ID synchronously (for background tasks)
     * Returns: RecipeEntity or null
     * suspend = runs in coroutine (background thread)
     * Used by: Repository when LiveData observation isn't needed
     */
    @Query("SELECT * FROM recipes WHERE id = :recipeId")
    suspend fun getRecipeByIdSync(recipeId: String): RecipeEntity?

    /**
     * Insert single recipe
     * OnConflictStrategy.REPLACE = if recipe exists (same id), update it
     * This is called "upsert" (update or insert)
     * suspend = must be called from coroutine
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecipe(recipe: RecipeEntity)

    /**
     * Insert multiple recipes at once (bulk insert)
     * Used when: Fetching multiple recipes from API
     * REPLACE strategy merges new data with existing
     * More efficient than multiple single inserts
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecipes(recipes: List<RecipeEntity>)

    /**
     * Update existing recipe
     * Room matches by primary key (id field)
     * Used when: User edits recipe instructions
     */
    @Update
    suspend fun updateRecipe(recipe: RecipeEntity)

    /**
     * Delete recipe by entity object
     * Room matches by primary key
     */
    @Delete
    suspend fun deleteRecipe(recipe: RecipeEntity)

    /**
     * Delete recipe by ID only (don't need full object)
     * More efficient when you only have the ID
     * SQL: DELETE FROM recipes WHERE id = :recipeId
     */
    @Query("DELETE FROM recipes WHERE id = :recipeId")
    suspend fun deleteRecipeById(recipeId: String)

    /**
     * Delete all recipes from table (clear cache)
     * Used when: User wants fresh start or clearing data
     * SQL: DELETE FROM recipes
     */
    @Query("DELETE FROM recipes")
    suspend fun deleteAllRecipes()
}

