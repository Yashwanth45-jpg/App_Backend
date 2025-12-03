// Package declaration - organizes classes into util namespace
package com.example.recipesapp.util

// Import ViewModel base class from Android Architecture Components
import androidx.lifecycle.ViewModel
// Import ViewModelProvider.Factory for custom ViewModel creation
import androidx.lifecycle.ViewModelProvider
// Import RecipeRepository for dependency injection
import com.example.recipesapp.data.repository.RecipeRepository
// Import ViewModels that this factory will create
import com.example.recipesapp.ui.detail.RecipeDetailViewModel
import com.example.recipesapp.ui.home.HomeViewModel

/**
 * RecipeViewModelFactory - Factory for creating ViewModels with dependencies
 *
 * Purpose:
 * - Create ViewModels that require constructor parameters
 * - Inject dependencies (RecipeRepository) into ViewModels
 * - Solve the problem: ViewModels can't have constructor parameters by default
 *
 * Why needed?
 * ViewModels are created by the Android system using default constructor.
 * But our ViewModels need RecipeRepository parameter:
 *   HomeViewModel(repository) ❌ Can't do this directly
 *   ViewModelProvider(this, factory)[HomeViewModel::class.java] ✅ Use factory
 *
 * Pattern: Factory Pattern
 * - Centralizes object creation logic
 * - Allows dependency injection
 * - Required when ViewModels have constructor parameters
 *
 * Usage Example:
 * ```kotlin
 * // In Fragment/Activity:
 * val repository = RecipeRepository(...)
 * val factory = RecipeViewModelFactory(repository)
 * val viewModel = ViewModelProvider(this, factory)[HomeViewModel::class.java]
 * ```
 *
 * Alternative (Modern):
 * In production, use Hilt or Koin for dependency injection
 * This is manual dependency injection (good for learning)
 */
class RecipeViewModelFactory(
    /**
     * Repository instance to inject into ViewModels
     * private val = immutable property, accessible only within this class
     *
     * This repository is passed to every ViewModel created by this factory
     * All ViewModels share the same repository instance (singleton behavior)
     */
    private val repository: RecipeRepository
) : ViewModelProvider.Factory { // Extend Factory interface to customize ViewModel creation

    /**
     * @Suppress annotation - tells compiler to ignore specific warnings
     *
     * "UNCHECKED_CAST" warning occurs because:
     * - We return T (generic type)
     * - But cast from specific type (HomeViewModel, RecipeDetailViewModel)
     * - Compiler can't verify type safety at compile time
     *
     * Why safe here?
     * - We check modelClass.isAssignableFrom() before casting
     * - Ensures we only cast to compatible types
     * - If wrong type requested, throw exception (fail fast)
     */
    @Suppress("UNCHECKED_CAST")

    /**
     * create() - Factory method to create ViewModel instances
     *
     * Called by: ViewModelProvider when ViewModel is requested
     *
     * @param modelClass - Class object of the ViewModel to create
     *                     Example: HomeViewModel::class.java
     * @return T - Instance of the requested ViewModel type
     *
     * Generic type T:
     * - T extends ViewModel (can be any ViewModel subclass)
     * - Allows type-safe return without explicit casting in calling code
     *
     * Process:
     * 1. Check which ViewModel is requested (modelClass)
     * 2. Create appropriate ViewModel with repository dependency
     * 3. Cast to generic type T
     * 4. Return to caller
     */
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        /**
         * when{} - Kotlin's pattern matching (like switch but more powerful)
         *
         * Checks modelClass against known ViewModel types
         * Returns first matching case
         *
         * Why when{} instead of if-else chain?
         * - More readable with multiple cases
         * - Exhaustive checking (else clause required)
         * - Better performance (optimized by compiler)
         */
        return when {
            /**
             * Case 1: HomeViewModel requested
             *
             * isAssignableFrom() checks if modelClass is HomeViewModel or subclass
             * Returns: true if modelClass == HomeViewModel::class.java
             *
             * Why isAssignableFrom instead of ==?
             * - Handles inheritance (if someone extends HomeViewModel)
             * - More flexible than direct equality check
             * - Standard pattern for class type checking
             */
            modelClass.isAssignableFrom(HomeViewModel::class.java) -> {
                /**
                 * Create HomeViewModel with repository dependency
                 *
                 * HomeViewModel(repository) - calls constructor with parameter
                 * as T - casts to generic type T
                 *
                 * Flow:
                 * 1. Create: new HomeViewModel(repository)
                 * 2. Cast: to type T (which is HomeViewModel in this case)
                 * 3. Return: type-safe ViewModel instance
                 */
                HomeViewModel(repository) as T
            }

            /**
             * Case 2: RecipeDetailViewModel requested
             *
             * Same pattern as HomeViewModel:
             * - Check if requested class is RecipeDetailViewModel
             * - Create instance with repository dependency
             * - Cast to generic type T
             * - Return to caller
             */
            modelClass.isAssignableFrom(RecipeDetailViewModel::class.java) -> {
                RecipeDetailViewModel(repository) as T
            }

            /**
             * Default case: Unknown ViewModel requested
             *
             * else = executed if no when{} cases match
             *
             * throw IllegalArgumentException:
             * - Crashes the app with clear error message
             * - Better than returning null (fail fast principle)
             * - Helps catch bugs during development
             *
             * When does this happen?
             * - Developer adds new ViewModel but forgets to add it here
             * - Wrong ViewModel class passed to ViewModelProvider
             *
             * How to fix:
             * Add new case in when{} block for the new ViewModel
             */
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}

/**
 * How this works in practice:
 *
 * In HomeFragment.kt:
 * ```kotlin
 * // Step 1: Create repository
 * val database = RecipeDatabase.getDatabase(requireContext())
 * val repository = RecipeRepository(database.recipeDao(), RetrofitInstance.api)
 *
 * // Step 2: Create factory with repository
 * val factory = RecipeViewModelFactory(repository)
 *
 * // Step 3: Get ViewModel using factory
 * viewModel = ViewModelProvider(this, factory)[HomeViewModel::class.java]
 * //                                ^^^^^^
 * //                         This factory's create() method is called
 * //                         Returns: HomeViewModel(repository)
 * ```
 *
 * What happens internally:
 * 1. ViewModelProvider calls factory.create(HomeViewModel::class.java)
 * 2. Factory checks: isAssignableFrom(HomeViewModel::class.java) → true
 * 3. Factory creates: HomeViewModel(repository)
 * 4. Factory returns: ViewModel instance to ViewModelProvider
 * 5. ViewModelProvider stores it and returns to Fragment
 * 6. Fragment uses ViewModel to observe data
 *
 * Benefits:
 * ✅ Dependency injection (repository injected into ViewModels)
 * ✅ Testability (can inject mock repository for testing)
 * ✅ Single responsibility (factory handles creation, ViewModel handles logic)
 * ✅ Type safety (generic type T ensures correct type returned)
 *
 * Alternatives:
 * Modern Android apps use:
 * - Hilt (Google's DI framework) - recommended
 * - Koin (lightweight DI)
 * - Dagger (powerful but complex)
 *
 * This manual factory pattern is good for:
 * - Learning MVVM architecture
 * - Small apps without DI framework
 * - Understanding dependency injection concepts
 */

