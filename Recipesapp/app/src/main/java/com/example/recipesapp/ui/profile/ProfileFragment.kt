package com.example.recipesapp.ui.profile

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import com.example.recipesapp.R
import com.example.recipesapp.databinding.FragmentProfileBinding
import com.example.recipesapp.ui.auth.LoginFragment
import com.example.recipesapp.ui.home.HomeFragment
import com.example.recipesapp.util.SessionManager
import java.text.SimpleDateFormat
import java.util.*

class ProfileFragment : Fragment() {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!

    private lateinit var sessionManager: SessionManager

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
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

        loadUserData()
        setupClickListeners()
    }

    private fun loadUserData() {
        val username = sessionManager.getUsername() ?: "Guest"
        val email = sessionManager.getEmail() ?: "No email"

        binding.apply {
            textUsername.text = username
            textEmail.text = email

            // Set current date as "Member Since"
            val dateFormat = SimpleDateFormat("MMMM dd, yyyy", Locale.getDefault())
            textAccountCreated.text = dateFormat.format(Date())

            // TODO: Load actual stats from database
            textSavedCount.text = "0"
            textEditedCount.text = "0"
        }
    }

    private fun setupClickListeners() {
        binding.apply {
            buttonBack.setOnClickListener {
                navigateToHome()
            }

            buttonEditProfile.setOnClickListener {
                Toast.makeText(context, "Edit Profile - Coming Soon!", Toast.LENGTH_SHORT).show()
            }

            buttonChangePassword.setOnClickListener {
                Toast.makeText(context, "Change Password - Coming Soon!", Toast.LENGTH_SHORT).show()
            }

            buttonLogout.setOnClickListener {
                showLogoutConfirmation()
            }
        }
    }

    private fun showLogoutConfirmation() {
        AlertDialog.Builder(requireContext())
            .setTitle("Logout")
            .setMessage("Are you sure you want to logout?")
            .setIcon(android.R.drawable.ic_dialog_alert)
            .setPositiveButton("Yes, Logout") { _, _ ->
                performLogout()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun performLogout() {
        // Clear session
        sessionManager.logout()

        // Show success message
        Toast.makeText(context, "Logged out successfully", Toast.LENGTH_SHORT).show()

        // Navigate to login
        navigateToLogin()
    }

    private fun navigateToHome() {
        parentFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, HomeFragment.newInstance())
            .commit()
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
        fun newInstance() = ProfileFragment()
    }
}

