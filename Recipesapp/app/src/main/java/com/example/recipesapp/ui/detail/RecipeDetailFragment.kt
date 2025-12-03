package com.example.recipesapp.ui.detail

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.widget.addTextChangedListener
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.bumptech.glide.Glide
import com.example.recipesapp.R
import com.example.recipesapp.data.local.RecipeDatabase
import com.example.recipesapp.data.remote.RetrofitInstance
import com.example.recipesapp.data.repository.RecipeRepository
import com.example.recipesapp.databinding.FragmentRecipeDetailBinding
import com.example.recipesapp.util.RecipeViewModelFactory

class RecipeDetailFragment : Fragment() {

    private var _binding: FragmentRecipeDetailBinding? = null
    private val binding get() = _binding!!

    private lateinit var viewModel: RecipeDetailViewModel
    private var recipeId: String? = null
    private var isEditMode = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        arguments?.let {
            recipeId = it.getString(ARG_RECIPE_ID)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentRecipeDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupViewModel()
        setupClickListeners()
        observeViewModel()

        recipeId?.let {
            viewModel.loadRecipe(it)
        }
    }

    private fun setupViewModel() {
        val database = RecipeDatabase.getDatabase(requireContext())
        val repository = RecipeRepository(database.recipeDao(), RetrofitInstance.api)
        val factory = RecipeViewModelFactory(repository)
        viewModel = ViewModelProvider(this, factory)[RecipeDetailViewModel::class.java]
    }

    private fun setupClickListeners() {
        binding.buttonEdit.setOnClickListener {
            toggleEditMode()
        }

        binding.buttonSave.setOnClickListener {
            saveRecipe()
        }

        binding.buttonDelete.setOnClickListener {
            showDeleteConfirmationDialog()
        }

        binding.buttonBack.setOnClickListener {
            parentFragmentManager.popBackStack()
        }
    }

    private fun toggleEditMode() {
        isEditMode = !isEditMode
        updateEditMode()
    }

    private fun updateEditMode() {
        binding.apply {
            editTextRecipeName.isEnabled = isEditMode
            editTextInstructions.isEnabled = isEditMode
            editTextCategory.isEnabled = isEditMode
            editTextArea.isEnabled = isEditMode

            buttonSave.visibility = if (isEditMode) View.VISIBLE else View.GONE
            buttonEdit.text = if (isEditMode) "Cancel" else "Edit"
        }
    }

    private fun saveRecipe() {
        val recipe = viewModel.recipe.value ?: return

        val name = binding.editTextRecipeName.text.toString().trim()
        val instructions = binding.editTextInstructions.text.toString().trim()
        val category = binding.editTextCategory.text.toString().trim()
        val area = binding.editTextArea.text.toString().trim()

        if (name.isEmpty()) {
            Toast.makeText(requireContext(), "Recipe name cannot be empty", Toast.LENGTH_SHORT).show()
            return
        }

        viewModel.updateRecipe(
            id = recipe.id,
            name = name,
            category = category.ifEmpty { null },
            area = area.ifEmpty { null },
            instructions = instructions.ifEmpty { null },
            imageUrl = recipe.imageUrl,
            tags = recipe.tags,
            youtubeUrl = recipe.youtubeUrl,
            ingredients = recipe.ingredients,
            measures = recipe.measures
        )

        isEditMode = false
        updateEditMode()
        Toast.makeText(requireContext(), "Recipe updated successfully", Toast.LENGTH_SHORT).show()
    }

    private fun showDeleteConfirmationDialog() {
        AlertDialog.Builder(requireContext())
            .setTitle("Delete Recipe")
            .setMessage("Are you sure you want to delete this recipe?")
            .setPositiveButton("Delete") { _, _ ->
                viewModel.deleteRecipe()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun observeViewModel() {
        viewModel.recipe.observe(viewLifecycleOwner) { recipe ->
            recipe?.let {
                binding.apply {
                    editTextRecipeName.setText(it.name)
                    editTextCategory.setText(it.category ?: "")
                    editTextArea.setText(it.area ?: "")
                    editTextInstructions.setText(it.instructions ?: "")

                    // Display ingredients and measures
                    val ingredientsList = it.ingredients?.split(",") ?: emptyList()
                    val measuresList = it.measures?.split(",") ?: emptyList()
                    val ingredientsText = ingredientsList.mapIndexed { index, ingredient ->
                        val measure = measuresList.getOrNull(index) ?: ""
                        "• $measure $ingredient"
                    }.joinToString("\n")
                    textViewIngredients.text = ingredientsText.ifEmpty { "No ingredients listed" }

                    // Load image
                    Glide.with(requireContext())
                        .load(it.imageUrl)
                        .placeholder(R.drawable.ic_placeholder)
                        .error(R.drawable.ic_placeholder)
                        .centerCrop()
                        .into(imageViewRecipe)
                }
            }
        }

        viewModel.isLoading.observe(viewLifecycleOwner) { isLoading ->
            binding.progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
        }

        viewModel.errorMessage.observe(viewLifecycleOwner) { errorMessage ->
            errorMessage?.let {
                Toast.makeText(requireContext(), it, Toast.LENGTH_LONG).show()
                viewModel.clearError()
            }
        }

        viewModel.navigateBack.observe(viewLifecycleOwner) { shouldNavigate ->
            if (shouldNavigate) {
                Toast.makeText(requireContext(), "Recipe deleted", Toast.LENGTH_SHORT).show()
                parentFragmentManager.popBackStack()
                viewModel.onNavigatedBack()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val ARG_RECIPE_ID = "recipe_id"

        fun newInstance(recipeId: String) = RecipeDetailFragment().apply {
            arguments = Bundle().apply {
                putString(ARG_RECIPE_ID, recipeId)
            }
        }
    }
}

