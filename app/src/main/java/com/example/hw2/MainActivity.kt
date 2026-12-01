package com.example.hw2

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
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

    private var pendingImageNumber: Int? = null
    private val notificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        pendingImageNumber?.let { number ->
            if (granted) showNotification(number) else showImageNumber(number)
        }
        pendingImageNumber = null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pendingImageNumber = savedInstanceState?.getInt(PENDING_IMAGE_NUMBER)?.takeIf { it > 0 }
        createNotificationChannel()
        enableEdgeToEdge()
        setContent {
            HW2Theme {
                GalleryScreen(viewModel, ::onImageClick, ::openSource)
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        pendingImageNumber?.let { outState.putInt(PENDING_IMAGE_NUMBER, it) }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel),
                NotificationManager.IMPORTANCE_DEFAULT
            )
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun onImageClick(number: Int) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            if (pendingImageNumber != null) return
            pendingImageNumber = number
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            showNotification(number)
        }
    }

    private fun showNotification(number: Int) {
        val manager = NotificationManagerCompat.from(this)
        if (!manager.areNotificationsEnabled() ||
            (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED)
        ) {
            showImageNumber(number)
            return
        }

        val intent = Intent(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val openGallery = PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_gallery_notification)
            .setContentTitle(getString(R.string.notification_title))
            .setContentText(getString(R.string.image_number, number))
            .setContentIntent(openGallery)
            .setAutoCancel(true)
            .build()

        try {
            manager.notify(NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
            showImageNumber(number)
        }
    }

    private fun showImageNumber(number: Int) {
        Toast.makeText(this, getString(R.string.image_number, number), Toast.LENGTH_SHORT).show()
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

    private companion object {
        const val CHANNEL_ID = "image_selection"
        const val NOTIFICATION_ID = 1
        const val PENDING_IMAGE_NUMBER = "pending_image_number"
    }
}
