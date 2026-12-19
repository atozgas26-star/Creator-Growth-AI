package com.example.ui.screens

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.UiState
import com.example.data.model.SavedThumbnail
import com.example.ui.viewmodel.CreatorViewModel

private val THUMBNAIL_PRESETS = listOf(
    "Bold Educational Contrast",
    "Kids Bright & Playful",
    "Clean Tech Minimal",
    "High-Energy Gaming",
    "Studio Documentary"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiThumbnailStudioTab(
    viewModel: CreatorViewModel,
    thumbnailBitmapState: UiState<Bitmap>,
    savedThumbnails: List<SavedThumbnail>
) {
    val context = LocalContext.current
    var titleInput by remember { mutableStateOf("") }
    var promptInput by remember { mutableStateOf("") }
    var overlayText by remember { mutableStateOf("") }
    var selectedPreset by remember { mutableStateOf(THUMBNAIL_PRESETS.first()) }
    var uploadedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var exportStatus by remember { mutableStateOf<String?>(null) }
    var lastSavedUri by remember { mutableStateOf<String?>(null) }

    // Zero-permission Android Photo Picker (Google Play compliant)
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                uploadedBitmap = decodeScaledBitmap(context, uri)
            }
        }
    )

    val activePreviewBitmap = when (thumbnailBitmapState) {
        is UiState.Success -> thumbnailBitmapState.data
        else -> uploadedBitmap
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("AI Thumbnail Studio (16:9 High-Res)", style = MaterialTheme.typography.titleMedium)
        Text(
            "Plan authentic, non-deceptive 16:9 YouTube thumbnails. Generate with Gemini, upload personal artwork, add crisp title overlay text, and export PNG/JPG.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        OutlinedTextField(
            value = titleInput,
            onValueChange = { titleInput = it },
            label = { Text("Project Title") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        OutlinedTextField(
            value = promptInput,
            onValueChange = { promptInput = it },
            label = { Text("Thumbnail Visual Concept Prompt") },
            placeholder = { Text("e.g., Colorful step-by-step rainbow drawing on a clean wooden desk") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 2
        )

        OutlinedTextField(
            value = overlayText,
            onValueChange = { overlayText = it.take(40) },
            label = { Text("Custom Overlay Text (2-5 bold words)") },
            placeholder = { Text("e.g., EASY RAINBOW!") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        Text("Design Concept Style", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            THUMBNAIL_PRESETS.forEach { preset ->
                FilterChip(
                    selected = selectedPreset == preset,
                    onClick = { selectedPreset = preset },
                    label = { Text(preset, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = { viewModel.generateThumbnail(promptInput, selectedPreset, uploadedBitmap) },
                enabled = thumbnailBitmapState !is UiState.Loading,
                modifier = Modifier.weight(1f).height(48.dp)
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (uploadedBitmap != null) "AI Remix" else "Generate AI")
            }
            OutlinedButton(
                onClick = {
                    photoPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                modifier = Modifier.height(48.dp)
            ) {
                Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Upload Art")
            }
        }

        // Live 16:9 Thumbnail Preview
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            when {
                thumbnailBitmapState is UiState.Loading -> {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator()
                        Text("Synthesizing 16:9 thumbnail (30-60s)...", style = MaterialTheme.typography.bodySmall)
                    }
                }
                activePreviewBitmap != null -> {
                    Image(
                        bitmap = activePreviewBitmap.asImageBitmap(),
                        contentDescription = "16:9 YouTube Thumbnail Preview",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    if (overlayText.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            contentAlignment = Alignment.BottomStart
                        ) {
                            Surface(
                                color = Color.Black.copy(alpha = 0.65f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = overlayText.uppercase(),
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.Yellow,
                                    textAlign = TextAlign.Start,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
                thumbnailBitmapState is UiState.Error -> {
                    Text(
                        text = thumbnailBitmapState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(16.dp)
                    )
                }
                else -> {
                    Text(
                        text = "16:9 Thumbnail Preview (1280×720 export)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (activePreviewBitmap != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        val composited = renderThumbnail1280x720(activePreviewBitmap, overlayText)
                        val saved = exportBitmapToGallery(context, composited, Bitmap.CompressFormat.PNG, "png")
                        lastSavedUri = saved
                        exportStatus = if (saved != null) "Exported 1280×720 PNG to Pictures/CreatorGrowthAI" else "Export failed"
                    },
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Export PNG")
                }
                OutlinedButton(
                    onClick = {
                        val composited = renderThumbnail1280x720(activePreviewBitmap, overlayText)
                        val saved = exportBitmapToGallery(context, composited, Bitmap.CompressFormat.JPEG, "jpg")
                        lastSavedUri = saved
                        exportStatus = if (saved != null) "Exported 1280×720 JPG to Pictures/CreatorGrowthAI" else "Export failed"
                    },
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text("Export JPG")
                }
                OutlinedButton(
                    onClick = {
                        viewModel.saveThumbnailMetadata(
                            title = titleInput.ifBlank { overlayText.ifBlank { "Thumbnail Plan" } },
                            overlayText = overlayText,
                            prompt = promptInput.ifBlank { "Uploaded artwork" },
                            stylePreset = selectedPreset,
                            localUri = lastSavedUri
                        )
                    },
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Default.Save, contentDescription = "Save Thumbnail Project", modifier = Modifier.size(18.dp))
                }
            }
        }

        if (exportStatus != null) {
            Text(exportStatus.orEmpty(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        }

        if (savedThumbnails.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            Text("Saved Thumbnail Projects (${savedThumbnails.size})", style = MaterialTheme.typography.titleSmall)
            savedThumbnails.take(5).forEach { item ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(12.dp).fillMaxWidth()) {
                        Text(item.title, style = MaterialTheme.typography.titleSmall)
                        Text("${item.stylePreset} · ${item.overlayText ?: "No overlay text"}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

private fun decodeScaledBitmap(context: Context, uri: Uri): Bitmap? = try {
    context.contentResolver.openInputStream(uri)?.use { stream ->
        val raw = BitmapFactory.decodeStream(stream) ?: return null
        Bitmap.createScaledBitmap(raw, 1280, 720, true)
    }
} catch (_: Exception) {
    null
}

private fun renderThumbnail1280x720(source: Bitmap, overlayText: String): Bitmap {
    val output = Bitmap.createScaledBitmap(source, 1280, 720, true).copy(Bitmap.Config.ARGB_8888, true)
    if (overlayText.isNotBlank()) {
        val canvas = Canvas(output)
        val label = overlayText.uppercase()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.YELLOW
            textSize = 78f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            setShadowLayer(12f, 4f, 4f, AndroidColor.BLACK)
        }
        val bounds = Rect()
        paint.getTextBounds(label, 0, label.length, bounds)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.argb(175, 15, 23, 42)
        }
        val left = 48f
        val bottom = 664f
        canvas.drawRoundRect(
            left - 18f,
            bottom - bounds.height() - 24f,
            (left + bounds.width() + 28f).coerceAtMost(1240f),
            bottom + 20f,
            18f,
            18f,
            bgPaint
        )
        canvas.drawText(label, left, bottom, paint)
    }
    return output
}

private fun exportBitmapToGallery(
    context: Context,
    bitmap: Bitmap,
    format: Bitmap.CompressFormat,
    ext: String
): String? {
    val filename = "CreatorGrowth_Thumb_${System.currentTimeMillis()}.$ext"
    val mime = if (format == Bitmap.CompressFormat.PNG) "image/png" else "image/jpeg"
    val values = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, filename)
        put(MediaStore.Images.Media.MIME_TYPE, mime)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/CreatorGrowthAI")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
    }
    val resolver = context.contentResolver
    val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return null
    return try {
        resolver.openOutputStream(uri)?.use { out ->
            bitmap.compress(format, 95, out)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        }
        uri.toString()
    } catch (_: Exception) {
        null
    }
}
