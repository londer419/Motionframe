package com.motionframe.app

import android.content.ContentValues
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.MediaStore
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.SeekBar
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import androidx.media3.effect.Effects
import androidx.media3.effect.Presentation
import java.io.File
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlin.math.max
import kotlin.random.Random

private data class PhotoEntry(val uri: Uri, var durationSeconds: Int = 3)

class MainActivity : ComponentActivity() {
    private val photos = mutableListOf<PhotoEntry>()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val ioExecutor: ExecutorService = Executors.newSingleThreadExecutor()
    private var firstMovesRight = Random.nextBoolean()
    private var transformer: Transformer? = null
    private var exporting = false
    private var activeOutputFile: File? = null
    private var previewStartedAt = 0L
    private var previewRunning = false
    private var previewIndex = -1
    private var previewBitmap: Bitmap? = null
    private var previewGeneration = 0
    private val progressHolder = ProgressHolder()

    private lateinit var preview: MotionPreviewView
    private lateinit var photoList: LinearLayout
    private lateinit var status: TextView
    private lateinit var progress: ProgressBar
    private lateinit var exportButton: Button
    private lateinit var cancelButton: Button
    private lateinit var playButton: Button

    private val picker = registerForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) {
            if (photos.isEmpty()) firstMovesRight = Random.nextBoolean()
            uris.forEach { uri ->
                try {
                    contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                } catch (_: SecurityException) {
                    // Some document providers do not offer persistable grants; the URI remains usable for this session.
                }
                if (photos.none { it.uri == uri }) photos.add(PhotoEntry(uri))
            }
            renderPhotoList()
            status.text = "${photos.size} fotografia(s) no projeto."
            showPreviewPhoto(0)
        }
    }

    private val previewTicker = object : Runnable {
        override fun run() {
            if (!previewRunning || photos.isEmpty()) return
            val totalMs = photos.sumOf { it.durationSeconds * 1000L }
            val elapsed = (SystemClock.elapsedRealtime() - previewStartedAt).coerceAtLeast(0L)
            if (elapsed >= totalMs) {
                previewRunning = false
                previewIndex = photos.lastIndex
                preview.setProgress(1f)
                playButton.text = "Reproduzir prévia"
                return
            }
            var offset = 0L
            var index = 0
            while (index < photos.lastIndex && elapsed >= offset + photos[index].durationSeconds * 1000L) {
                offset += photos[index].durationSeconds * 1000L
                index++
            }
            if (index != previewIndex) showPreviewPhoto(index)
            val duration = photos[index].durationSeconds * 1000L
            preview.setCamera(index, MotionMath.directionFor(index, firstMovesRight))
            preview.setProgress(((elapsed - offset).toFloat() / duration).coerceIn(0f, 1f))
            mainHandler.postDelayed(this, 33L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildInterface()
    }

    private fun buildInterface() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(12))
            setBackgroundColor(Color.rgb(9, 11, 16))
        }
        val title = TextView(this).apply {
            text = "MOTIONFRAME"
            textSize = 24f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
        }
        val subtitle = TextView(this).apply {
            text = "EDITOR CINEMATOGRÁFICO · 9:16"
            textSize = 12f
            gravity = Gravity.CENTER
            setTextColor(Color.LTGRAY)
        }
        preview = MotionPreviewView(this)
        val previewParams = LinearLayout.LayoutParams(dp(169), dp(300)).apply { gravity = Gravity.CENTER }
        previewParams.topMargin = dp(12)
        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        playButton = Button(this).apply {
            text = "Reproduzir prévia"
            isEnabled = false
            setOnClickListener { togglePreview() }
        }
        val selectButton = Button(this).apply {
            text = "Adicionar fotografias"
            setOnClickListener { picker.launch(arrayOf("image/*")) }
        }
        controls.addView(playButton)
        controls.addView(selectButton)
        status = TextView(this).apply {
            text = "Selecione várias fotografias para começar."
            textSize = 13f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, dp(8))
        }
        photoList = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val listScroll = ScrollView(this).apply { addView(photoList) }
        val listParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
        progress = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            visibility = View.GONE
        }
        exportButton = Button(this).apply {
            text = "Exportar MP4 · 1080 × 1920"
            isEnabled = false
            setOnClickListener { startExport() }
        }
        cancelButton = Button(this).apply {
            text = "Cancelar exportação"
            visibility = View.GONE
            setOnClickListener { cancelExport() }
        }
        root.addView(title)
        root.addView(subtitle)
        root.addView(preview, previewParams)
        root.addView(controls)
        root.addView(status)
        root.addView(listScroll, listParams)
        root.addView(progress)
        root.addView(exportButton)
        root.addView(cancelButton)
        setContentView(root)
    }

    private fun renderPhotoList() {
        photoList.removeAllViews()
        photos.forEachIndexed { index, photo ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(4), dp(6), dp(4), dp(6))
            }
            val thumb = ImageView(this).apply {
                scaleType = ImageView.ScaleType.CENTER_CROP
                layoutParams = LinearLayout.LayoutParams(dp(54), dp(64))
            }
            row.addView(thumb)
            loadThumbnail(photo.uri, thumb)
            val details = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(8), 0, dp(4), 0)
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }
            val label = TextView(this).apply {
                text = "Fotografia ${index + 1} · ${photo.durationSeconds}s"
                setTextColor(Color.WHITE)
                textSize = 13f
            }
            val duration = SeekBar(this).apply {
                max = 14
                progress = photo.durationSeconds - 1
                setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(bar: SeekBar?, value: Int, fromUser: Boolean) {
                        if (fromUser) {
                            photo.durationSeconds = value + 1
                            label.text = "Fotografia ${index + 1} · ${photo.durationSeconds}s"
                        }
                    }
                    override fun onStartTrackingTouch(bar: SeekBar?) {}
                    override fun onStopTrackingTouch(bar: SeekBar?) { renderPhotoList() }
                })
            }
            details.addView(label)
            details.addView(duration)
            row.addView(details)
            val actions = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            val up = Button(this).apply {
                text = "↑"
                isEnabled = index > 0
                setOnClickListener { movePhoto(index, -1) }
            }
            val down = Button(this).apply {
                text = "↓"
                isEnabled = index < photos.lastIndex
                setOnClickListener { movePhoto(index, 1) }
            }
            val remove = Button(this).apply {
                text = "×"
                setOnClickListener {
                    photos.removeAt(index)
                    stopPreview()
                    renderPhotoList()
                    if (photos.isNotEmpty()) showPreviewPhoto(0) else {
                        preview.setBitmap(null)
                        playButton.isEnabled = false
                        exportButton.isEnabled = false
                    }
                }
            }
            actions.addView(up)
            actions.addView(down)
            actions.addView(remove)
            row.addView(actions)
            row.setOnClickListener {
                stopPreview()
                showPreviewPhoto(index)
                preview.setProgress(0f)
                status.text = "Fotografia ${index + 1} selecionada para prévia."
            }
            photoList.addView(row)
        }
        exportButton.isEnabled = photos.isNotEmpty() && !exporting
        playButton.isEnabled = photos.isNotEmpty()
    }

    private fun movePhoto(index: Int, delta: Int) {
        val target = index + delta
        if (target !in photos.indices) return
        val item = photos.removeAt(index)
        photos.add(target, item)
        stopPreview()
        renderPhotoList()
        showPreviewPhoto(target)
    }

    private fun loadThumbnail(uri: Uri, target: ImageView) {
        ioExecutor.execute {
            val bitmap = decodeBitmap(uri, 160, 160)
            runOnUiThread {
                if (!isFinishing && bitmap != null) target.setImageBitmap(bitmap)
            }
        }
    }

    private fun decodeBitmap(uri: Uri, maxWidth: Int, maxHeight: Int): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            var sample = 1
            while (bounds.outWidth / sample > maxWidth * 2 || bounds.outHeight / sample > maxHeight * 2) sample *= 2
            val options = BitmapFactory.Options().apply { inSampleSize = sample.coerceAtLeast(1); inPreferredConfig = Bitmap.Config.RGB_565 }
            contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
        } catch (_: Exception) { null }
    }

    private fun showPreviewPhoto(index: Int) {
        if (index !in photos.indices) return
        previewIndex = index
        preview.setBitmap(null)
        previewBitmap?.recycle()
        previewBitmap = null
        val generation = ++previewGeneration
        val uri = photos[index].uri
        ioExecutor.execute {
            val bitmap = decodeBitmap(uri, 1440, 1920)
            runOnUiThread {
                if (generation == previewGeneration && !isFinishing) {
                    previewBitmap = bitmap
                    preview.setBitmap(bitmap)
                    preview.setCamera(index, MotionMath.directionFor(index, firstMovesRight))
                } else if (bitmap != null) bitmap.recycle()
            }
        }
    }

    private fun togglePreview() {
        if (photos.isEmpty()) return
        if (previewRunning) {
            stopPreview()
            return
        }
        previewRunning = true
        previewStartedAt = SystemClock.elapsedRealtime()
        previewIndex = -1
        playButton.text = "Pausar prévia"
        mainHandler.removeCallbacks(previewTicker)
        mainHandler.post(previewTicker)
    }

    private fun stopPreview() {
        previewRunning = false
        mainHandler.removeCallbacks(previewTicker)
        playButton.text = "Reproduzir prévia"
    }

    @androidx.annotation.OptIn(UnstableApi::class)
    private fun startExport() {
        if (photos.isEmpty() || exporting) return
        stopPreview()
        exporting = true
        exportButton.isEnabled = false
        progress.progress = 0
        progress.visibility = View.VISIBLE
        cancelButton.visibility = View.VISIBLE
        status.text = "Preparando renderização…"
        val output = File(cacheDir, "motionframe-${System.currentTimeMillis()}.mp4")
        activeOutputFile = output
        try {
            val editedItems = photos.mapIndexed { index, photo ->
                val durationUs = photo.durationSeconds * 1_000_000L
                val image = MediaItem.Builder()
                    .setUri(photo.uri)
                    .setImageDurationMs(photo.durationSeconds * 1000L)
                    .build()
                val presentation = Presentation.createForWidthAndHeight(
                    1080, 1920, Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP
                )
                val pan = CinematicPanTransformation(
                    durationUs,
                    MotionMath.directionFor(index, firstMovesRight)
                )
                EditedMediaItem.Builder(image)
                    .setFrameRate(30)
                    .setEffects(Effects(emptyList(), listOf(presentation, pan)))
                    .build()
            }
            val sequence = EditedMediaItemSequence.Builder(editedItems).build()
            val composition = Composition.Builder(sequence).build()
            val activeTransformer = Transformer.Builder(this)
                .setVideoMimeType(MimeTypes.VIDEO_H264)
                .addListener(object : Transformer.Listener {
                    override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                        if (!exporting) { output.delete(); return }
                        mainHandler.removeCallbacks(progressTicker)
                        cancelButton.visibility = View.GONE
                        status.text = "Renderização concluída. Salvando na galeria…"
                        saveToGallery(output)
                    }

                    override fun onError(
                        composition: Composition,
                        exportResult: ExportResult,
                        exportException: ExportException
                    ) {
                        if (!exporting) { output.delete(); return }
                        mainHandler.removeCallbacks(progressTicker)
                        finishExport("Falha na renderização: ${exportException.message}")
                        output.delete()
                    }
                }).build()
            transformer = activeTransformer
            status.text = "Renderizando movimento cinematográfico…"
            activeTransformer.start(composition, output.absolutePath)
            mainHandler.post(progressTicker)
        } catch (error: Exception) {
            output.delete()
            finishExport("Não foi possível iniciar: ${error.message}")
        }
    }

    private val progressTicker = object : Runnable {
        override fun run() {
            val current = transformer ?: return
            if (!exporting) return
            try {
                when (current.getProgress(progressHolder)) {
                    Transformer.PROGRESS_STATE_AVAILABLE -> {
                        progress.progress = progressHolder.progress
                        status.text = "Exportando MP4… ${progressHolder.progress}%"
                    }
                    Transformer.PROGRESS_STATE_UNAVAILABLE -> status.text = "Preparando codificador de vídeo…"
                }
            } catch (_: IllegalStateException) { }
            mainHandler.postDelayed(this, 250L)
        }
    }

    private fun saveToGallery(source: File) {
        ioExecutor.execute {
            var destination: Uri? = null
            try {
                val values = android.content.ContentValues().apply {
                    put(MediaStore.Video.Media.DISPLAY_NAME, "MotionFrame-${System.currentTimeMillis()}.mp4")
                    put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                    put(MediaStore.Video.Media.RELATIVE_PATH, Environment.DIRECTORY_MOVIES + "/MotionFrame")
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }
                destination = contentResolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                    ?: throw IllegalStateException("Não foi possível criar o arquivo na galeria")
                contentResolver.openOutputStream(destination!!, "w")?.use { output ->
                    source.inputStream().use { input -> input.copyTo(output, 1024 * 1024) }
                } ?: throw IllegalStateException("Não foi possível gravar o vídeo")
                val publish = ContentValues().apply { put(MediaStore.Video.Media.IS_PENDING, 0) }
                contentResolver.update(destination!!, publish, null, null)
                source.delete()
                runOnUiThread { if (!isFinishing && !isDestroyed) finishExport("Vídeo salvo em Filmes/MotionFrame.") }
            } catch (error: Exception) {
                destination?.let { contentResolver.delete(it, null, null) }
                source.delete()
                runOnUiThread { if (!isFinishing && !isDestroyed) finishExport("Falha ao salvar o MP4: ${error.message}") }
            }
        }
    }

    private fun cancelExport() {
        if (!exporting) return
        try { transformer?.cancel() } catch (_: IllegalStateException) { }
        activeOutputFile?.delete()
        mainHandler.removeCallbacks(progressTicker)
        finishExport("Exportação cancelada.")
    }

    private fun finishExport(message: String) {
        exporting = false
        transformer = null
        progress.visibility = View.GONE
        progress.progress = 0
        cancelButton.visibility = View.GONE
        activeOutputFile = null
        status.text = message
        exportButton.isEnabled = photos.isNotEmpty()
    }

    override fun onDestroy() {
        stopPreview()
        mainHandler.removeCallbacks(progressTicker)
        if (exporting) {
            exporting = false
            try { transformer?.cancel() } catch (_: IllegalStateException) { }
        }
        activeOutputFile?.delete()
        previewBitmap?.recycle()
        ioExecutor.shutdown()
        super.onDestroy()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}

private class MotionPreviewView(context: android.content.Context) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private var bitmap: Bitmap? = null
    private var progress = 0f
    private var movesRight = true
    private val destination = RectF()

    fun setBitmap(value: Bitmap?) {
        bitmap = value
        invalidate()
    }

    fun setCamera(index: Int, right: Boolean) {
        movesRight = right
        invalidate()
    }

    fun setProgress(value: Float) {
        progress = value.coerceIn(0f, 1f)
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(Color.BLACK)
        val image = bitmap ?: return
        val scale = max(width.toFloat() / image.width, height.toFloat() / image.height) * 1.5f
        val scaledWidth = image.width * scale
        val scaledHeight = image.height * scale
        val overflowX = (scaledWidth - width).coerceAtLeast(0f)
        val eased = MotionMath.smoothStep(progress)
        val horizontalOffset = if (movesRight) -overflowX * eased else -overflowX * (1f - eased)
        val verticalOffset = (height - scaledHeight) / 2f
        destination.set(horizontalOffset, verticalOffset, horizontalOffset + scaledWidth, verticalOffset + scaledHeight)
        canvas.drawBitmap(image, null, destination, paint)
    }
}
