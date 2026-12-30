package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.configureAppCheck
import com.example.data.AppPreferences
import com.example.data.BasketDatabase
import com.example.data.ShoppingRepository
import com.example.ui.BasketApp
import com.example.ui.BasketViewModel
import com.example.ui.ChatViewModel
import com.example.ui.theme.ShoppingListAndMenuTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Must run before setContent, ViewModels, or any Firebase operation.
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        val database = BasketDatabase.getInstance(applicationContext)
        val repository = ShoppingRepository(database.shoppingDao())
        val preferences = AppPreferences(applicationContext)

        setContent {
            ShoppingListAndMenuTheme {
                val basketViewModel: BasketViewModel = viewModel(
                    factory = viewModelFactory {
                        addInitializer(BasketViewModel::class) {
                            BasketViewModel(repository, preferences)
                        }
                    },
                )
                val chatViewModel: ChatViewModel = viewModel(
                    factory = viewModelFactory {
                        addInitializer(ChatViewModel::class) {
                            ChatViewModel(repository)
                        }
                    },
                )
                BasketApp(
                    viewModel = basketViewModel,
                    chatViewModel = chatViewModel,
                )
            }
        }
    }
}
