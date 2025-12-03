package com.example.recipesapp.ui.detail

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.recipesapp.data.local.RecipeEntity
import com.example.recipesapp.data.repository.RecipeRepository
import kotlinx.coroutines.launch

class RecipeDetailViewModel(private val repository: RecipeRepository) : ViewModel() {

    private val _recipe = MutableLiveData<RecipeEntity?>()
    val recipe: LiveData<RecipeEntity?> = _recipe

    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> = _isLoading

    private val _errorMessage = MutableLiveData<String?>()
    val errorMessage: LiveData<String?> = _errorMessage

    private val _navigateBack = MutableLiveData<Boolean>()
    val navigateBack: LiveData<Boolean> = _navigateBack

    fun loadRecipe(recipeId: String) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val recipeEntity = repository.getRecipeByIdSync(recipeId)
                _recipe.value = recipeEntity
            } catch (e: Exception) {
                _errorMessage.value = "Failed to load recipe: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun updateRecipe(
        id: String,
        name: String,
        category: String?,
        area: String?,
        instructions: String?,
        imageUrl: String?,
        tags: String?,
        youtubeUrl: String?,
        ingredients: String?,
        measures: String?
    ) {
        viewModelScope.launch {
            try {
                val updatedRecipe = RecipeEntity(
                    id = id,
                    name = name,
                    category = category,
                    area = area,
                    instructions = instructions,
                    imageUrl = imageUrl,
                    tags = tags,
                    youtubeUrl = youtubeUrl,
                    ingredients = ingredients,
                    measures = measures
                )
                repository.updateRecipe(updatedRecipe)
                _recipe.value = updatedRecipe
            } catch (e: Exception) {
                _errorMessage.value = "Failed to update recipe: ${e.message}"
            }
        }
    }

    fun deleteRecipe() {
        viewModelScope.launch {
            try {
                _recipe.value?.let { recipe ->
                    repository.deleteRecipe(recipe)
                    _navigateBack.value = true
                }
            } catch (e: Exception) {
                _errorMessage.value = "Failed to delete recipe: ${e.message}"
            }
        }
    }

    fun clearError() {
        _errorMessage.value = null
    }

    fun onNavigatedBack() {
        _navigateBack.value = false
    }
}

