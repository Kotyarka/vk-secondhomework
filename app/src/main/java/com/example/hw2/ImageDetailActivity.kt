package com.example.hw2

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.withResumed
import com.example.hw2.data.GalleryImage
import com.example.hw2.ui.GalleryImageContent
import com.example.hw2.ui.theme.HW2Theme
import kotlinx.coroutines.launch

class ImageDetailActivity : ComponentActivity() {
    private val imageNumber by lazy { intent.getIntExtra(EXTRA_NUMBER, 0) }
    private val notificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (imageNumber > 0) {
            if (granted) showNotification() else showImageNumber()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val imageUrl = intent.getStringExtra(EXTRA_IMAGE_URL)
        if (imageUrl.isNullOrBlank() || imageNumber <= 0) {
            finish()
            return
        }
        val title = intent.getStringExtra(EXTRA_TITLE).orEmpty()
        enableEdgeToEdge()
        setContent {
            HW2Theme {
                Scaffold { insets ->
                    Column(Modifier.fillMaxSize().padding(insets)) {
                        Row(
                            modifier = Modifier.fillMaxWidth()
                                .padding(horizontal = dimensionResource(R.dimen.small_gap)),
                            horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.grid_gap)),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(onClick = ::finish) {
                                Text(stringResource(R.string.back))
                            }
                            Text(
                                text = title,
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        GalleryImageContent(
                            imageUrl = imageUrl,
                            description = stringResource(R.string.image_description, imageNumber, title),
                            modifier = Modifier.fillMaxWidth().weight(1f)
                        )
                    }
                }
            }
        }
        if (savedInstanceState == null) {
            lifecycleScope.launch {
                lifecycle.withResumed { notifySelection() }
            }
        }
    }

    private fun notifySelection() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            showNotification()
        }
    }

    private fun showNotification() {
        val manager = NotificationManagerCompat.from(this)
        if (!manager.areNotificationsEnabled() ||
            (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED)
        ) {
            showImageNumber()
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel),
                NotificationManager.IMPORTANCE_DEFAULT
            )
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
        val galleryIntent = Intent(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val openGallery = PendingIntent.getActivity(this, 0, galleryIntent, PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_gallery_notification)
            .setContentTitle(getString(R.string.notification_title))
            .setContentText(getString(R.string.image_number, imageNumber))
            .setContentIntent(openGallery)
            .setAutoCancel(true)
            .build()

        try {
            manager.notify(NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
            showImageNumber()
        }
    }

    private fun showImageNumber() {
        Toast.makeText(this, getString(R.string.image_number, imageNumber), Toast.LENGTH_SHORT).show()
    }

    internal companion object {
        private const val EXTRA_IMAGE_URL = "image_url"
        private const val EXTRA_TITLE = "title"
        private const val EXTRA_NUMBER = "number"
        private const val CHANNEL_ID = "image_selection"
        private const val NOTIFICATION_ID = 1

        fun createIntent(context: Context, image: GalleryImage): Intent =
            Intent(context, ImageDetailActivity::class.java)
                .putExtra(EXTRA_IMAGE_URL, image.imageUrl)
                .putExtra(EXTRA_TITLE, image.title)
                .putExtra(EXTRA_NUMBER, image.position)
    }
}
