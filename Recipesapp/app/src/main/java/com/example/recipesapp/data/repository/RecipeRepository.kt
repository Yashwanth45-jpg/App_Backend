// Package declaration - organizes classes into data.repository namespace
package com.example.recipesapp.data.repository

// Import LiveData for reactive data observation
import androidx.lifecycle.LiveData
// Import local database components
import com.example.recipesapp.data.local.RecipeDao
import com.example.recipesapp.data.local.RecipeEntity
// Import API response model
import com.example.recipesapp.data.model.Meal
// Import Retrofit API service
import com.example.recipesapp.data.remote.RecipeApiService
// Import Coroutine dispatchers for background work
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * RecipeRepository - Single Source of Truth for recipe data
 *
 * Purpose:
 * - Coordinates between local database (Room) and remote API (Retrofit)
 * - Decides when to fetch from network vs. cache
 * - Provides clean API for ViewModels
 *
 * Pattern: Repository Pattern
 * - ViewModels don't know if data comes from DB or network
 * - Easy to swap data sources (mock for testing, etc.)
 * - Centralized data logic
 *
 * Constructor Parameters:
 * @param recipeDao - Room DAO for database operations
 * @param apiService - Retrofit service for API calls
 */
class RecipeRepository(
    private val recipeDao: RecipeDao, // Local database access
    private val apiService: RecipeApiService // Remote API access
) {

    /**
     * Get all recipes from local database
     *
     * Returns: LiveData that auto-updates when database changes
     * Source: Room database only (no network call)
     *
     * Flow:
     * 1. Room queries "SELECT * FROM recipes ORDER BY name ASC"
     * 2. Returns LiveData<List<RecipeEntity>>
     * 3. UI observes this LiveData
     * 4. When database updates, UI automatically refreshes
     *
     * Used by: HomeViewModel to display recipe list
     */
    fun getAllRecipes(): LiveData<List<RecipeEntity>> {
        return recipeDao.getAllRecipes()
    }

    /**
     * Get single recipe by ID from local database
     *
     * @param recipeId - Recipe ID to fetch
     * Returns: LiveData that emits RecipeEntity or null
     *
     * Used by: RecipeDetailViewModel to show recipe details
     */
    fun getRecipeById(recipeId: String): LiveData<RecipeEntity?> {
        return recipeDao.getRecipeById(recipeId)
    }

    /**
     * Fetch random recipes from API and cache them
     *
     * This is the key method that demonstrates offline-first pattern:
     * 1. Fetch from API (network call)
     * 2. Convert API response to database entities
     * 3. Save to Room database (cache for offline use)
     * 4. Return result to ViewModel
     *
     * @param count - Number of random recipes to fetch (default 10)
     * Returns: Result<List<RecipeEntity>> - Success or Failure
     *
     * suspend = must be called from coroutine
     * withContext(Dispatchers.IO) = runs on background thread
     */
    suspend fun fetchRandomRecipes(count: Int = 10): Result<List<RecipeEntity>> {
        // Switch to IO thread (background, optimized for network/disk operations)
        return withContext(Dispatchers.IO) {
            try {
                // Create mutable list to collect recipes
                val recipes = mutableListOf<RecipeEntity>()

                // Fetch multiple random meals from API
                // repeat(count) = loop count times
                repeat(count) {
                    // Make HTTP GET request to /random.php
                    // Response<MealResponse> contains status code + body
                    val response = apiService.getRandomMeal()

                    // Check if request was successful (HTTP 200-299)
                    // AND response body contains meals
                    if (response.isSuccessful && response.body()?.meals != null) {
                        // Extract first meal from response (API returns array with 1 meal)
                        response.body()?.meals?.firstOrNull()?.let { meal ->
                            // Convert Meal (API model) to RecipeEntity (DB model)
                            recipes.add(meal.toRecipeEntity())
                        }
                    }
                }

                // Save all fetched recipes to Room database
                // This enables offline access
                if (recipes.isNotEmpty()) {
                    // insertRecipes uses OnConflictStrategy.REPLACE
                    // = if recipe exists (same id), update it
                    recipeDao.insertRecipes(recipes)
                }

                // Return success with list of recipes
                Result.success(recipes)

            } catch (e: Exception) {
                // Catch any errors (network failure, parsing error, etc.)
                // Return failure with exception
                Result.failure(e)
            }
        }
    }

    /**
     * Insert or update single recipe
     *
     * @param recipe - RecipeEntity to save
     * Used when: Manually adding a recipe
     *
     * OnConflictStrategy.REPLACE means:
     * - If recipe.id exists → UPDATE
     * - If recipe.id doesn't exist → INSERT
     */
    suspend fun insertRecipe(recipe: RecipeEntity) {
        // Switch to IO thread for database operation
        withContext(Dispatchers.IO) {
            recipeDao.insertRecipe(recipe)
        }
    }

    /**
     * Update existing recipe
     *
     * @param recipe - RecipeEntity with updated data
     * Used when: User edits recipe instructions
     *
     * Room matches by @PrimaryKey (id field)
     * Updates all other fields
     */
    suspend fun updateRecipe(recipe: RecipeEntity) {
        withContext(Dispatchers.IO) {
            recipeDao.updateRecipe(recipe)
        }
    }

    /**
     * Delete recipe by entity object
     *
     * @param recipe - RecipeEntity to delete
     * Room uses primary key to find and delete
     */
    suspend fun deleteRecipe(recipe: RecipeEntity) {
        withContext(Dispatchers.IO) {
            recipeDao.deleteRecipe(recipe)
        }
    }

    /**
     * Delete recipe by ID only
     *
     * @param recipeId - ID of recipe to delete
     * More efficient than deleteRecipe() when you only have ID
     * No need to fetch full entity first
     */
    suspend fun deleteRecipeById(recipeId: String) {
        withContext(Dispatchers.IO) {
            recipeDao.deleteRecipeById(recipeId)
        }
    }

    /**
     * Get recipe by ID synchronously (without LiveData)
     *
     * @param recipeId - Recipe ID to fetch
     * Returns: RecipeEntity or null
     *
     * Used when: Need recipe data in background task
     * (LiveData observation not needed)
     */
    suspend fun getRecipeByIdSync(recipeId: String): RecipeEntity? {
        return withContext(Dispatchers.IO) {
            recipeDao.getRecipeByIdSync(recipeId)
        }
    }

    /**
     * Helper function: Convert API model to Database entity
     *
     * Meal (from API) → RecipeEntity (for Room DB)
     *
     * Process:
     * 1. Extract ingredients (API has fields strIngredient1, strIngredient2, etc.)
     * 2. Extract measures (API has fields strMeasure1, strMeasure2, etc.)
     * 3. Filter out empty values
     * 4. Join into comma-separated strings
     * 5. Create RecipeEntity with all fields
     *
     * Why private extension function?
     * - Only used within this class
     * - Keeps conversion logic encapsulated
     * - Extension function syntax: Meal.toRecipeEntity()
     */
    private fun Meal.toRecipeEntity(): RecipeEntity {
        // Collect non-null, non-blank ingredients
        // listOfNotNull() creates list excluding nulls
        // filter { it.isNotBlank() } removes empty strings
        val ingredients = listOfNotNull(
            strIngredient1, strIngredient2, strIngredient3,
            strIngredient4, strIngredient5
            // API has up to strIngredient20, showing first 5 for brevity
        ).filter { it.isNotBlank() }

        // Collect non-null, non-blank measurements
        val measures = listOfNotNull(
            strMeasure1, strMeasure2, strMeasure3,
            strMeasure4, strMeasure5
        ).filter { it.isNotBlank() }

        // Create and return RecipeEntity
        // joinToString(",") converts List to comma-separated String
        return RecipeEntity(
            id = idMeal, // API field: idMeal
            name = strMeal, // API field: strMeal
            category = strCategory, // API field: strCategory (nullable)
            area = strArea, // API field: strArea (nullable)
            instructions = strInstructions, // API field: strInstructions (can be long)
            imageUrl = strMealThumb, // API field: strMealThumb (image URL)
            tags = strTags, // API field: strTags (nullable)
            youtubeUrl = strYoutube, // API field: strYoutube (nullable)
            ingredients = ingredients.joinToString(","), // Convert list to string
            measures = measures.joinToString(",") // Convert list to string
        )
    }
}

/**
 * Example API Response → Database Storage:
 *
 * API Response (Meal object):
 * {
 *   "idMeal": "52772",
 *   "strMeal": "Teriyaki Chicken",
 *   "strCategory": "Chicken",
 *   "strIngredient1": "soy sauce",
 *   "strMeasure1": "3/4 cup"
 * }
 *
 * Converted to RecipeEntity:
 * RecipeEntity(
 *   id = "52772",
 *   name = "Teriyaki Chicken",
 *   category = "Chicken",
 *   ingredients = "soy sauce,water,brown sugar",
 *   measures = "3/4 cup,1/2 cup,1/4 cup"
 * )
 *
 * Stored in Room database:
 * Table: recipes
 * Row: | 52772 | Teriyaki Chicken | Chicken | ... | soy sauce,water | 3/4 cup,1/2 cup |
 */

