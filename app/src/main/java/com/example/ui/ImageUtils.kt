package com.example.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.google.firebase.Timestamp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.abs

suspend fun compressImageUriToBase64(context: Context, uri: Uri): String? =
    withContext(Dispatchers.IO) {
        try {
            val input = context.contentResolver.openInputStream(uri) ?: return@withContext null
            val original = input.use { BitmapFactory.decodeStream(it) } ?: return@withContext null
            val maxDim = 480f
            val scale = minOf(maxDim / original.width, maxDim / original.height, 1f)
            val targetW = (original.width * scale).toInt().coerceAtLeast(1)
            val targetH = (original.height * scale).toInt().coerceAtLeast(1)
            val resized = if (scale < 1f) {
                Bitmap.createScaledBitmap(original, targetW, targetH, true)
            } else {
                original
            }
            val out = ByteArrayOutputStream()
            resized.compress(Bitmap.CompressFormat.JPEG, 65, out)
            if (resized !== original) resized.recycle()
            original.recycle()
            val encoded = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            val dataUri = "data:image/jpeg;base64,$encoded"
            if (dataUri.length <= 185_000) dataUri else null
        } catch (_: Exception) {
            null
        }
    }

@Composable
fun PostMediaImage(
    presetImageKey: String?,
    imageData: String?,
    modifier: Modifier = Modifier,
    contentDescription: String = stringResource(R.string.cd_post_image)
) {
    when {
        presetImageKey == "jaipur" -> {
            Image(
                painter = painterResource(id = R.drawable.img_post_jaipur),
                contentDescription = contentDescription,
                modifier = modifier,
                contentScale = ContentScale.Crop
            )
        }
        presetImageKey == "chai" -> {
            Image(
                painter = painterResource(id = R.drawable.img_post_chai),
                contentDescription = contentDescription,
                modifier = modifier,
                contentScale = ContentScale.Crop
            )
        }
        !imageData.isNullOrBlank() -> {
            val bitmapState = produceState<ImageBitmap?>(initialValue = null, imageData) {
                value = withContext(Dispatchers.Default) {
                    try {
                        val pureBase64 = imageData.substringAfter("base64,", imageData)
                        val bytes = Base64.decode(pureBase64, Base64.DEFAULT)
                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                    } catch (_: Exception) {
                        null
                    }
                }
            }
            val bitmap = bitmapState.value
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = contentDescription,
                    modifier = modifier,
                    contentScale = ContentScale.Crop
                )
            }
        }
    }
}

private val avatarPalettes = listOf(
    listOf(Color(0xFFD54812), Color(0xFFF59E0B)),
    listOf(Color(0xFF0F766E), Color(0xFF14B8A6)),
    listOf(Color(0xFF4338CA), Color(0xFF6366F1)),
    listOf(Color(0xFFBE123C), Color(0xFFF43F5E)),
    listOf(Color(0xFFB45309), Color(0xFFEAB308))
)

@Composable
fun UserAvatar(
    photoUrl: String?,
    displayName: String,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val cleanInitial = displayName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "व"
    val palette = avatarPalettes[abs(displayName.hashCode()) % avatarPalettes.size]

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Brush.linearGradient(palette))
            .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = cleanInitial,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = (size.value * 0.42f).sp
        )
        if (!photoUrl.isNullOrBlank()) {
            AsyncImage(
                model = photoUrl,
                contentDescription = stringResource(R.string.cd_user_avatar),
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        }
    }
}

fun formatRelativeTimeHindi(timestamp: Timestamp?): String {
    val ts = timestamp ?: return "अभी"
    val diffSeconds = ((System.currentTimeMillis() - ts.toDate().time) / 1000L).coerceAtLeast(0L)
    return when {
        diffSeconds < 60L -> "अभी"
        diffSeconds < 3600L -> "${diffSeconds / 60L} मि. पहले"
        diffSeconds < 86400L -> "${diffSeconds / 3600L} घंटे पहले"
        else -> "${diffSeconds / 86400L} दिन पहले"
    }
}
