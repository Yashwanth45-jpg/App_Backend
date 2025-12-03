package com.example.recipesapp.data.remote

import com.example.recipesapp.data.model.MealResponse
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Query

interface RecipeApiService {

    // Get random meals
    @GET("random.php")
    suspend fun getRandomMeal(): Response<MealResponse>


    // List meals by category
    @GET("filter.php")
    suspend fun getMealsByCategory(@Query("c") category: String): Response<MealResponse>

    // Get meal details by ID
    @GET("lookup.php")
    suspend fun getMealById(@Query("i") id: String): Response<MealResponse>
}

