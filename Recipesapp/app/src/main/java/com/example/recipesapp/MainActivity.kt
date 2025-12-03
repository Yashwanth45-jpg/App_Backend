// Package declaration - defines the namespace for this class
package com.example.recipesapp

// Import Android AppCompatActivity - modern Activity base class with support features
import androidx.appcompat.app.AppCompatActivity
// Import Bundle - saves/restores activity state
import android.os.Bundle
// Import generated View Binding class for activity_main.xml layout
import com.example.recipesapp.databinding.ActivityMainBinding
// Import HomeFragment - initial fragment to display
import com.example.recipesapp.ui.home.HomeFragment

/**
 * MainActivity - Entry point and container for the entire app
 * Architecture: Single-Activity with multiple Fragments
 * Purpose: Hosts all fragments (Login, Home, Detail, Profile)
 * Lifecycle: Created when app launches, destroyed when app closes
 */
class MainActivity : AppCompatActivity() { // Extends AppCompatActivity for modern Android features

    // View Binding instance - type-safe access to layout views
    // lateinit = initialized later (in onCreate)
    private lateinit var binding: ActivityMainBinding

    /**
     * onCreate - Called when activity is first created
     * This is where we set up the UI and load the first fragment
     */
    override fun onCreate(savedInstanceState: Bundle?) { // savedInstanceState = saved state from previous session
        // Call parent class onCreate first (required)
        super.onCreate(savedInstanceState)

        // Inflate layout using View Binding
        // layoutInflater = system service that converts XML to View objects
        binding = ActivityMainBinding.inflate(layoutInflater)

        // Set the activity's content view to the inflated layout
        // binding.root = top-level view from activity_main.xml
        setContentView(binding.root)

        // Check if this is first creation (not restoring from saved state)
        // Prevents duplicate fragments on screen rotation
        if (savedInstanceState == null) {
            // Get FragmentManager - manages fragment transactions
            supportFragmentManager.beginTransaction()
                // Replace fragment_container with HomeFragment
                // binding.fragmentContainer.id = R.id.fragment_container
                .replace(binding.fragmentContainer.id, HomeFragment.newInstance())
                // Commit the transaction (apply changes)
                .commit()
        }
    }
}



