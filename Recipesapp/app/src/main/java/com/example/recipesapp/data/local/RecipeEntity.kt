// Package declaration - organizes classes into data.local namespace
package com.example.recipesapp.data.local

// Import Room annotations for database entities
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * RecipeEntity - Represents a recipe table row in Room database
 *
 * @Entity annotation:
 * - tableName = name of SQLite table ("recipes")
 * - Room creates this table automatically
 *
 * data class features:
 * - Auto-generates equals(), hashCode(), toString(), copy()
 * - Immutable by default (val properties)
 * - Perfect for database entities
 *
 * SQL equivalent:
 * CREATE TABLE recipes (
 *   id TEXT PRIMARY KEY NOT NULL,
 *   name TEXT NOT NULL,
 *   category TEXT,
 *   ...
 * );
 */
@Entity(tableName = "recipes") // Marks this class as a database table
data class RecipeEntity(

    /**
     * Primary key - unique identifier for each recipe
     * Type: String (TheMealDB uses string IDs like "52772")
     * @PrimaryKey ensures uniqueness and creates index
     * Not auto-generated because API provides the ID
     */
    @PrimaryKey
    val id: String,

    /**
     * Recipe name (e.g., "Teriyaki Chicken Casserole")
     * Type: String, NOT NULL
     * Displayed in: RecyclerView grid, detail screen title
     */
    val name: String,

    /**
     * Recipe category (e.g., "Chicken", "Seafood", "Vegetarian")
     * Type: String, NULLABLE (some recipes don't have category)
     * Used for: Filtering, grouping recipes
     */
    val category: String?,

    /**
     * Recipe region/area (e.g., "Japanese", "Italian", "Indian")
     * Type: String, NULLABLE
     * Displayed in: Detail screen metadata
     */
    val area: String?,

    /**
     * Cooking instructions (full recipe text)
     * Type: String (can be long text), NULLABLE
     * Editable by user in detail screen
     * This is what gets updated when user clicks "Edit"
     */
    val instructions: String?,

    /**
     * Recipe image URL
     * Type: String (HTTPS URL), NULLABLE
     * Example: "https://www.themealdb.com/images/media/meals/wvpsxx1468256321.jpg"
     * Loaded by: Glide library in RecyclerView and detail screen
     */
    val imageUrl: String?,

    /**
     * Recipe tags (comma-separated)
     * Type: String, NULLABLE
     * Example: "Meat,Casserole,Comfort Food"
     * Could be parsed into List<String> in UI
     */
    val tags: String?,

    /**
     * YouTube video URL
     * Type: String (HTTPS URL), NULLABLE
     * Example: "https://www.youtube.com/watch?v=4aZr5hZXP_s"
     * Could be used to: Open YouTube app or play in WebView
     */
    val youtubeUrl: String?,

    /**
     * Ingredients list (stored as comma-separated string)
     * Type: String, NULLABLE
     * Example: "soy sauce,water,brown sugar,ground ginger,garlic"
     *
     * Why string instead of List?
     * - Room doesn't support List<String> natively
     * - Options: 1) Comma-separated string (current)
     *           2) JSON array string
     *           3) Separate ingredients table (more complex)
     *
     * Parsing to list: ingredients?.split(",") ?: emptyList()
     */
    val ingredients: String?,

    /**
     * Measurements list (stored as comma-separated string)
     * Type: String, NULLABLE
     * Example: "3/4 cup,1/2 cup,1/4 cup,1/2 teaspoon,3 cloves"
     *
     * Corresponds to ingredients list (same order):
     * ingredients[0] → measures[0]
     * "soy sauce"    → "3/4 cup"
     */
    val measures: String?
)

/**
 * Example database row:
 *
 * id: "52772"
 * name: "Teriyaki Chicken Casserole"
 * category: "Chicken"
 * area: "Japanese"
 * instructions: "Preheat oven to 350°. Spray a 9x13-inch baking pan with non-stick spray..."
 * imageUrl: "https://www.themealdb.com/images/media/meals/wvpsxx1468256321.jpg"
 * tags: "Meat,Casserole"
 * youtubeUrl: "https://www.youtube.com/watch?v=4aZr5hZXP_s"
 * ingredients: "soy sauce,water,brown sugar,ground ginger,garlic"
 * measures: "3/4 cup,1/2 cup,1/4 cup,1/2 teaspoon,3 cloves"
 */

