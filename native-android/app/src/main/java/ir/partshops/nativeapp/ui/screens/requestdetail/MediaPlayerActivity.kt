package ir.partshops.nativeapp.ui.screens.requestdetail

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.media.MediaPlayer
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.Window
import android.view.WindowManager
import android.widget.Button
import android.widget.ImageView
import android.widget.MediaController
import android.widget.TextView
import android.widget.VideoView
import ir.partshops.nativeapp.PartshopApplication
import ir.partshops.nativeapp.R
import okhttp3.Request
import java.util.concurrent.Executors

class MediaPlayerActivity : Activity() {

    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())
    private var audioPlayer: MediaPlayer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.requestFeature(Window.FEATURE_NO_TITLE)
        window.setFlags(
            WindowManager.LayoutParams.FLAG_FULLSCREEN,
            WindowManager.LayoutParams.FLAG_FULLSCREEN,
        )
        setContentView(R.layout.activity_media_player)

        val url = intent.getStringExtra("url") ?: ""
        val kind = intent.getStringExtra("kind") ?: "VIDEO"

        val videoView = findViewById<VideoView>(R.id.video_view)
        val imageView = findViewById<ImageView>(R.id.image_view)
        val label = findViewById<TextView>(R.id.media_label)
        findViewById<Button>(R.id.btn_close).setOnClickListener { finish() }

        when (kind) {
            "IMAGE" -> {
                videoView.visibility = View.GONE
                imageView.visibility = View.VISIBLE
                label.visibility = View.VISIBLE
                label.text = "در حال بارگذاری تصویر..."
                loadImage(url, imageView, label)
            }
            "AUDIO" -> {
                videoView.visibility = View.GONE
                imageView.visibility = View.GONE
                label.visibility = View.VISIBLE
                label.text = "در حال بارگذاری پیام صوتی..."
                playAudio(url, label)
            }
            else -> {
                imageView.visibility = View.GONE
                label.visibility = View.VISIBLE
                label.text = "در حال بارگذاری ویدیو..."
                playVideo(url, videoView, label)
            }
        }
    }

    private fun loadImage(url: String, imageView: ImageView, label: TextView) {
        val app = application as? PartshopApplication ?: return
        executor.execute {
            try {
                val request = Request.Builder().url(url).build()
                app.container.httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) error("HTTP ${response.code}")
                    val bytes = response.body?.bytes() ?: error("empty body")
                    val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: error("decode")
                    mainHandler.post {
                        if (isFinishing || isDestroyed) return@post
                        label.visibility = View.GONE
                        imageView.setImageBitmap(bitmap)
                    }
                }
            } catch (_: Exception) {
                mainHandler.post {
                    if (isFinishing || isDestroyed) return@post
                    label.visibility = View.VISIBLE
                    label.text = "نمایش این تصویر ممکن نیست"
                }
            }
        }
    }

    private fun playAudio(url: String, label: TextView) {
        val app = application as? PartshopApplication ?: return
        executor.execute {
            try {
                val temp = downloadToCache(app, url, "audio")
                mainHandler.post {
                    if (isFinishing || isDestroyed) {
                        temp.delete()
                        return@post
                    }
                    label.text = "در حال پخش پیام صوتی"
                    val player = MediaPlayer().apply {
                        setDataSource(temp.absolutePath)
                        setOnPreparedListener { start() }
                        setOnCompletionListener { temp.delete() }
                        setOnErrorListener { _, _, _ ->
                            label.text = "پخش این فایل ممکن نیست"
                            temp.delete()
                            true
                        }
                        prepareAsync()
                    }
                    audioPlayer = player
                }
            } catch (_: Exception) {
                mainHandler.post {
                    if (isFinishing || isDestroyed) return@post
                    label.visibility = View.VISIBLE
                    label.text = "پخش این فایل ممکن نیست"
                }
            }
        }
    }

    private fun playVideo(url: String, videoView: VideoView, label: TextView) {
        val app = application as? PartshopApplication ?: return
        executor.execute {
            try {
                val temp = downloadToCache(app, url, "video")
                mainHandler.post {
                    if (isFinishing || isDestroyed) {
                        temp.delete()
                        return@post
                    }
                    label.visibility = View.GONE
                    val controller = MediaController(this)
                    controller.setAnchorView(videoView)
                    videoView.setMediaController(controller)
                    videoView.setVideoPath(temp.absolutePath)
                    videoView.requestFocus()
                    videoView.setOnPreparedListener { it.start() }
                    videoView.setOnCompletionListener { temp.delete() }
                    videoView.setOnErrorListener { _, _, _ ->
                        label.visibility = View.VISIBLE
                        label.text = "پخش این فایل ممکن نیست"
                        temp.delete()
                        true
                    }
                }
            } catch (_: Exception) {
                mainHandler.post {
                    if (isFinishing || isDestroyed) return@post
                    label.visibility = View.VISIBLE
                    label.text = "پخش این فایل ممکن نیست"
                }
            }
        }
    }

    private fun downloadToCache(app: PartshopApplication, url: String, prefix: String): java.io.File {
        val request = Request.Builder().url(url).build()
        app.container.httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("HTTP ${response.code}")
            val body = response.body ?: error("empty body")
            val ext = when {
                url.contains(".mp4") -> ".mp4"
                url.contains(".webm") -> ".webm"
                url.contains(".mov") -> ".mov"
                url.contains(".m4a") -> ".m4a"
                url.contains(".mp3") -> ".mp3"
                url.contains(".ogg") -> ".ogg"
                url.contains(".wav") -> ".wav"
                else -> ".bin"
            }
            val temp = java.io.File(cacheDir, "$prefix-${System.currentTimeMillis()}$ext")
            temp.outputStream().use { out -> body.byteStream().use { it.copyTo(out) } }
            return temp
        }
    }

    override fun onDestroy() {
        runCatching { findViewById<VideoView>(R.id.video_view).stopPlayback() }
        runCatching { audioPlayer?.stop() }
        runCatching { audioPlayer?.release() }
        executor.shutdownNow()
        super.onDestroy()
    }

    companion object {
        fun intent(context: Context, url: String, kind: String = "VIDEO"): Intent =
            Intent(context, MediaPlayerActivity::class.java).apply {
                putExtra("url", url)
                putExtra("kind", kind)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
    }
}
