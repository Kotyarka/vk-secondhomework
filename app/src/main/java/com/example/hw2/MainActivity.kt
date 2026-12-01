package com.example.hw2

import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.net.toUri
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.hw2.data.GalleryImage
import com.example.hw2.ui.GalleryScreen
import com.example.hw2.ui.GalleryViewModel
import com.example.hw2.ui.theme.HW2Theme

class MainActivity : ComponentActivity() {
    private val viewModel: GalleryViewModel by viewModels {
        viewModelFactory {
            initializer {
                GalleryViewModel((application as GalleryApplication).repository, createSavedStateHandle())
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            HW2Theme {
                GalleryScreen(viewModel, ::onImageClick, ::openSource)
            }
        }
    }

    private fun onImageClick(image: GalleryImage) {
        startActivity(ImageDetailActivity.createIntent(this, image))
    }

    private fun openSource(url: String) {
        val uri = url.toUri()
        if (uri.scheme != "https") return
        try {
            startActivity(Intent(Intent.ACTION_VIEW, uri))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, R.string.source_error, Toast.LENGTH_SHORT).show()
        }
    }
}
