package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.AppLanguage
import com.example.data.local.MotorcycleWithDetails
import com.example.ui.theme.MaterialTheme.colorScheme.background
import com.example.ui.theme.MaterialTheme.colorScheme.outline
import com.example.ui.theme.MaterialTheme.colorScheme.surface
import com.example.ui.theme.MaterialTheme.colorScheme.primary
import com.example.ui.theme.MaterialTheme.colorScheme.onSurface
import com.example.ui.theme.MaterialTheme.colorScheme.onSurfaceVariant
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun BikeImageManagerScreen(
  bikes: List<MotorcycleWithDetails>,
  language: AppLanguage,
  initialPin: String,
  onBack: () -> Unit,
  onUpload: suspend (modelId: String, pin: String, bytes: ByteArray, mimeType: String) -> String,
  onSyncNow: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val isBn = language == AppLanguage.BN
  var selectedModelId by remember { mutableStateOf(bikes.firstOrNull()?.model?.id.orEmpty()) }
  var menuExpanded by remember { mutableStateOf(false) }
  var pin by remember { mutableStateOf(initialPin) }
  var imageUri by remember { mutableStateOf<Uri?>(null) }
  var isUploading by remember { mutableStateOf(false) }
  var status by remember { mutableStateOf("") }
  var statusSuccess by remember { mutableStateOf(false) }

  val selectedBike = bikes.firstOrNull { it.model.id == selectedModelId }
  val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
    imageUri = uri
    status = ""
  }

  Column(
    modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
      OutlinedButton(onClick = onBack, contentPadding = PaddingValues(10.dp)) {
        androidx.compose.material3.Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
      }
      Text(if (isBn) "বাইকের ছবি যোগ করুন" else "Add Bike Image", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface)
    }

    Text(
      if (isBn) "যে বাইকের ছবি নেই সেটি বেছে গ্যালারি থেকে ছবি আপলোড করো। আপলোড হলে Cloud Database-এ সেভ হবে।"
      else "Choose a bike without a photo and upload one from your gallery. It will be saved to the cloud database.",
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    Box {
      OutlinedButton(
        onClick = { menuExpanded = true },
        modifier = Modifier.fillMaxWidth().height(54.dp),
        shape = RoundedCornerShape(14.dp),
      ) {
        Text(
          selectedBike?.let { "${it.brand?.name.orEmpty()} ${it.model.name}" }
            ?: if (isBn) "বাইক নির্বাচন করুন" else "Select a bike",
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
        )
      }
      DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
        bikes.sortedBy { it.model.name }.forEach { bike ->
          DropdownMenuItem(
            text = { Text("${bike.brand?.name.orEmpty()} ${bike.model.name}") },
            onClick = {
              selectedModelId = bike.model.id
              menuExpanded = false
              status = ""
            },
          )
        }
      }
    }

    Card(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        if (imageUri != null) {
          AsyncImage(
            model = imageUri,
            contentDescription = "Selected motorcycle image",
            modifier = Modifier.fillMaxWidth().height(190.dp),
          )
        } else {
          Box(
            modifier = Modifier.fillMaxWidth().height(150.dp),
            contentAlignment = Alignment.Center,
          ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
              androidx.compose.material3.Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(42.dp))
              Text(if (isBn) "এখনো কোনো ছবি নির্বাচন করা হয়নি" else "No image selected", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
          }
        }
        OutlinedButton(
          onClick = { imagePicker.launch("image/*") },
          modifier = Modifier.fillMaxWidth(),
        ) {
          androidx.compose.material3.Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null)
          Spacer(Modifier.size(8.dp))
          Text(if (isBn) "গ্যালারি থেকে ছবি নাও" else "Choose from gallery")
        }
      }
    }

    Text(
      if (isBn) "JPG, PNG বা WebP • সর্বোচ্চ ৫ MB। তোমার আপলোড করা ছবি অন্য ব্যবহারকারীদের Sync-এও আসবে।"
      else "JPG, PNG or WebP • Maximum 5 MB. Your uploaded image will appear on other devices after Sync.",
      style = MaterialTheme.typography.labelMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    if (status.isNotBlank()) {
      Text(status, color = if (statusSuccess) MaterialTheme.colorScheme.primary else Color(0xFFFF8A80), style = MaterialTheme.typography.bodyMedium)
    }

    Spacer(Modifier.weight(1f))

    Button(
      onClick = {
        val uri = imageUri ?: return@Button
        scope.launch {
          isUploading = true
          status = if (isBn) "ছবি প্রস্তুত করা হচ্ছে..." else "Preparing image..."
          statusSuccess = false
          try {
            val compressedBytes = withContext(Dispatchers.IO) {
              val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
              context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
              if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                throw IllegalArgumentException("Selected file is not a valid image.")
              }
              var sampleSize = 1
              val longestSide = maxOf(bounds.outWidth, bounds.outHeight)
              while (longestSide / (sampleSize * 2) >= 1600) sampleSize *= 2
              val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
              val bitmap = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, options)
              } ?: throw IllegalStateException("Could not read selected image.")
              var resized: Bitmap? = null
              try {
                val scale = minOf(1f, 1600f / maxOf(bitmap.width, bitmap.height))
                val outputBitmap = if (scale < 1f) {
                  Bitmap.createScaledBitmap(
                    bitmap,
                    (bitmap.width * scale).toInt().coerceAtLeast(1),
                    (bitmap.height * scale).toInt().coerceAtLeast(1),
                    true,
                  ).also { resized = it }
                } else bitmap
                val output = ByteArrayOutputStream()
                var quality = 86
                do {
                  output.reset()
                  outputBitmap.compress(Bitmap.CompressFormat.JPEG, quality, output)
                  quality -= 8
                } while (output.size() > 4_700_000 && quality >= 54)
                if (output.size() > 5 * 1024 * 1024) {
                  throw IllegalArgumentException("Image is too large after compression.")
                }
                output.toByteArray()
              } finally {
                resized?.recycle()
                bitmap.recycle()
              }
            }
            status = if (isBn) "Cloud-এ আপলোড হচ্ছে..." else "Uploading to cloud..."
            val result = onUpload(selectedModelId, pin, compressedBytes, "image/jpeg")
            status = result
            statusSuccess = true
            imageUri = null
            onSyncNow()
          } catch (e: Exception) {
            status = e.message ?: if (isBn) "আপলোড ব্যর্থ হয়েছে।" else "Upload failed."
            statusSuccess = false
          } finally {
            isUploading = false
          }
        }
      },
      enabled = !isUploading && selectedModelId.isNotBlank() && imageUri != null && pin.length >= 8,
      modifier = Modifier.fillMaxWidth().height(52.dp),
      colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.onSurface, contentColor = MaterialTheme.colorScheme.background),
      shape = RoundedCornerShape(14.dp),
    ) {
      if (isUploading) {
        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.background)
        Spacer(Modifier.size(8.dp))
      } else {
        androidx.compose.material3.Icon(Icons.Filled.CloudUpload, contentDescription = null)
        Spacer(Modifier.size(8.dp))
      }
      Text(if (isUploading) (if (isBn) "অপেক্ষা করো..." else "Uploading...") else (if (isBn) "ছবি আপলোড ও সেভ" else "Upload & Save Image"))
    }
  }
}
