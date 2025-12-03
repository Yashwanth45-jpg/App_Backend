package com.example.recipesapp.ui.home

import android.os.Bundle
import android.view.*
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.view.MenuProvider
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.GridLayoutManager
import com.example.recipesapp.R
import com.example.recipesapp.data.local.RecipeDatabase
import com.example.recipesapp.data.remote.RetrofitInstance
import com.example.recipesapp.data.repository.RecipeRepository
import com.example.recipesapp.databinding.FragmentHomeBinding
import com.example.recipesapp.ui.auth.LoginFragment
import com.example.recipesapp.ui.detail.RecipeDetailFragment
import com.example.recipesapp.util.RecipeViewModelFactory
import com.example.recipesapp.util.SessionManager

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    private lateinit var viewModel: HomeViewModel
    private lateinit var recipeAdapter: RecipeAdapter
    private lateinit var sessionManager: SessionManager

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        sessionManager = SessionManager(requireContext())

        // Check authentication
        if (!sessionManager.isLoggedIn()) {
            navigateToLogin()
            return
        }

        setupViewModel()
        setupRecyclerView()
        setupSwipeRefresh()
        setupMenu()
        setupLogoutButton()
        observeViewModel()
        displayWelcomeMessage()
    }

    private fun setupViewModel() {
        val database = RecipeDatabase.getDatabase(requireContext())
        val repository = RecipeRepository(database.recipeDao(), RetrofitInstance.api)
        val factory = RecipeViewModelFactory(repository)
        viewModel = ViewModelProvider(this, factory)[HomeViewModel::class.java]
    }

    private fun setupRecyclerView() {
        recipeAdapter = RecipeAdapter { recipe ->
            // Navigate to detail fragment
            val detailFragment = RecipeDetailFragment.newInstance(recipe.id)
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragment_container, detailFragment)
                .addToBackStack(null)
                .commit()
        }

        binding.recyclerViewRecipes.apply {
            adapter = recipeAdapter
            layoutManager = GridLayoutManager(requireContext(), 2)
            setHasFixedSize(true)
        }
    }


    private fun setupSwipeRefresh() {
        binding.swipeRefreshLayout.setOnRefreshListener {
            viewModel.loadRecipes()
        }
    }

    private fun setupLogoutButton() {
        binding.buttonLogout.setOnClickListener {
            performLogout()
        }
    }

    private fun observeViewModel() {
        viewModel.recipes.observe(viewLifecycleOwner) { recipes ->
            recipeAdapter.submitList(recipes)
            binding.textViewEmptyState.visibility = if (recipes.isEmpty()) {
                View.VISIBLE
            } else {
                View.GONE
            }
        }

        viewModel.isLoading.observe(viewLifecycleOwner) { isLoading ->
            binding.swipeRefreshLayout.isRefreshing = isLoading
        }

        viewModel.errorMessage.observe(viewLifecycleOwner) { errorMessage ->
            errorMessage?.let {
                Toast.makeText(requireContext(), it, Toast.LENGTH_LONG).show()
                viewModel.clearError()
            }
        }
    }

    private fun displayWelcomeMessage() {
        val username = sessionManager.getUsername() ?: "Guest"
        Toast.makeText(context, "Welcome, $username!", Toast.LENGTH_SHORT).show()
    }

    private fun setupMenu() {
        requireActivity().addMenuProvider(object : MenuProvider {
            override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
                menuInflater.inflate(R.menu.main_menu, menu)
            }

            override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
                return when (menuItem.itemId) {
                    R.id.action_profile -> {
                        navigateToProfile()
                        true
                    }
                    R.id.action_logout -> {
                        performLogout()
                        true
                    }
                    else -> false
                }
            }
        }, viewLifecycleOwner, Lifecycle.State.RESUMED)
    }

    private fun navigateToProfile() {
        parentFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, com.example.recipesapp.ui.profile.ProfileFragment.newInstance())
            .addToBackStack(null)
            .commit()
    }

    private fun performLogout() {
        AlertDialog.Builder(requireContext())
            .setTitle("Logout")
            .setMessage("Are you sure you want to logout?")
            .setPositiveButton("Yes") { _, _ ->
                // Clear session
                sessionManager.logout()

                // Show message
                Toast.makeText(context, "Logged out successfully", Toast.LENGTH_SHORT).show()

                // Navigate to login
                navigateToLogin()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun navigateToLogin() {
        parentFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, LoginFragment.newInstance())
            .commit()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        fun newInstance() = HomeFragment()
    }
}

