package com.example.recipesapp.ui.home

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.recipesapp.data.local.RecipeEntity
import com.example.recipesapp.data.repository.RecipeRepository
import kotlinx.coroutines.launch

class HomeViewModel(private val repository: RecipeRepository) : ViewModel() {

    // LiveData for recipes from database
    val recipes: LiveData<List<RecipeEntity>> = repository.getAllRecipes()

    // LiveData for loading state
    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> = _isLoading

    // LiveData for error messages
    private val _errorMessage = MutableLiveData<String?>()
    val errorMessage: LiveData<String?> = _errorMessage

    init {
        // Load recipes when ViewModel is created
        loadRecipes()
    }

    fun loadRecipes() {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null

            val result = repository.fetchRandomRecipes(10)

            _isLoading.value = false

            result.onFailure { exception ->
                _errorMessage.value = "Failed to load recipes: ${exception.message}"
            }
        }
    }


    fun clearError() {
        _errorMessage.value = null
    }
}

