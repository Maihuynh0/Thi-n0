package com.example.domain

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class VideoMetadata(
  val durationMs: Long,
  val width: Int,
  val height: Int,
)

class VideoFrameExtractor(private val context: Context) {

  suspend fun extractMetadata(uri: Uri): VideoMetadata? =
    withContext(Dispatchers.IO) {
      val retriever = MediaMetadataRetriever()
      try {
        retriever.setDataSource(context, uri)
        val durationMs =
          retriever
            .extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
            ?.toLongOrNull()
            ?.coerceAtLeast(1000L) ?: 10_000L
        val rawWidth =
          retriever
            .extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
            ?.toIntOrNull() ?: 1920
        val rawHeight =
          retriever
            .extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
            ?.toIntOrNull() ?: 1080
        val rotation =
          retriever
            .extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)
            ?.toIntOrNull() ?: 0

        val isRotated = rotation == 90 || rotation == 270
        val effectiveW = if (isRotated) rawHeight else rawWidth
        val effectiveH = if (isRotated) rawWidth else rawHeight
        VideoMetadata(
          durationMs = durationMs,
          width = effectiveW.coerceAtLeast(1),
          height = effectiveH.coerceAtLeast(1),
        )
      } catch (_: Exception) {
        null
      } finally {
        runCatching { retriever.release() }
      }
    }

  suspend fun extractFrameAt(uri: Uri, timeMs: Long): Bitmap? =
    withContext(Dispatchers.IO) {
      val retriever = MediaMetadataRetriever()
      try {
        retriever.setDataSource(context, uri)
        val timeUs = timeMs.coerceAtLeast(0L) * 1000L
        retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST)
          ?: retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
      } catch (_: Exception) {
        null
      } finally {
        runCatching { retriever.release() }
      }
    }
}
