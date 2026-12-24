package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.db.ExpenseDatabase
import com.example.data.repository.ExpenseRepository
import com.example.ui.KhaneExpenseApp
import com.example.ui.screens.MainViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = ExpenseDatabase.getInstance(applicationContext)
        val repository = ExpenseRepository(database)

        setContent {
            val viewModel: MainViewModel = viewModel(factory = MainViewModel.Factory(repository))
            KhaneExpenseApp(viewModel = viewModel)
        }
    }
}
