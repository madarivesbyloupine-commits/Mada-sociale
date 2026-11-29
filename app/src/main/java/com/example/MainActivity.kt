package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.ui.MadaSocialApp
import com.example.ui.MadaSocialViewModel
import com.example.ui.MadaViewModelFactory

class MainActivity : ComponentActivity() {
    private val viewModel: MadaSocialViewModel by viewModels {
        MadaViewModelFactory((application as MadaSocialApplication).repository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MadaSocialApp(viewModel = viewModel)
        }
    }
}
