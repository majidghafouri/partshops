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
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.SeekBar
import android.widget.TextView
import android.widget.VideoView
import ir.partshops.nativeapp.PartshopApplication
import ir.partshops.nativeapp.R
import okhttp3.Request
import java.util.Locale
import java.util.concurrent.Executors

class MediaPlayerActivity : Activity() {

    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())
    private var audioPlayer: MediaPlayer? = null
    private var videoView: VideoView? = null
    private var cleanup: (() -> Unit)? = null
    private var audioMode = false
    private var isUserSeeking = false

    private lateinit var label: TextView
    private lateinit var audioPanel: View
    private lateinit var videoControls: View
    private lateinit var audioSeek: SeekBar
    private lateinit var videoSeek: SeekBar
    private lateinit var audioPlay: ImageButton
    private lateinit var videoPlay: ImageButton
    private lateinit var audioCurrent: TextView
    private lateinit var audioDuration: TextView
    private lateinit var videoCurrent: TextView
    private lateinit var videoDuration: TextView

    private val progressUpdater = object : Runnable {
        override fun run() {
            if (isFinishing || isDestroyed) return
            if (audioMode) {
                val player = audioPlayer
                if (player != null && !isUserSeeking) {
                    val position = runCatching { player.currentPosition }.getOrDefault(0)
                    audioSeek.progress = position
                    audioCurrent.text = formatTime(position)
                }
            } else {
                val vv = videoView
                if (vv != null && !isUserSeeking) {
                    val position = runCatching { vv.currentPosition }.getOrDefault(0)
                    videoSeek.progress = position
                    videoCurrent.text = formatTime(position)
                }
            }
            mainHandler.postDelayed(this, 250)
        }
    }

    private val seekListener = object : SeekBar.OnSeekBarChangeListener {
        override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
            if (!fromUser) return
            when (seekBar?.id) {
                R.id.audio_seek -> audioCurrent.text = formatTime(progress)
                R.id.video_seek -> videoCurrent.text = formatTime(progress)
            }
        }

        override fun onStartTrackingTouch(seekBar: SeekBar?) {
            isUserSeeking = true
        }

        override fun onStopTrackingTouch(seekBar: SeekBar?) {
            isUserSeeking = false
            val progress = seekBar?.progress ?: 0
            when (seekBar?.id) {
                R.id.audio_seek -> audioPlayer?.seekTo(progress)
                R.id.video_seek -> videoView?.seekTo(progress)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.requestFeature(Window.FEATURE_NO_TITLE)
        window.setFlags(
            WindowManager.LayoutParams.FLAG_FULLSCREEN,
            WindowManager.LayoutParams.FLAG_FULLSCREEN,
        )
        setContentView(R.layout.activity_media_player)

        val url = intent.getStringExtra(EXTRA_URL) ?: ""
        val kind = intent.getStringExtra(EXTRA_KIND) ?: "VIDEO"
        val allowDelete = intent.getBooleanExtra(EXTRA_ALLOW_DELETE, false)

        val imageView = findViewById<ImageView>(R.id.image_view)
        label = findViewById(R.id.media_label)
        audioPanel = findViewById(R.id.audio_panel)
        videoControls = findViewById(R.id.video_controls)
        audioSeek = findViewById(R.id.audio_seek)
        videoSeek = findViewById(R.id.video_seek)
        audioPlay = findViewById(R.id.audio_play)
        videoPlay = findViewById(R.id.video_play)
        audioCurrent = findViewById(R.id.audio_current)
        audioDuration = findViewById(R.id.audio_duration)
        videoCurrent = findViewById(R.id.video_current)
        videoDuration = findViewById(R.id.video_duration)
        audioPlay.isEnabled = false
        videoPlay.isEnabled = false

        findViewById<ImageButton>(R.id.btn_close).setOnClickListener { finish() }
        val deleteButton = findViewById<ImageButton>(R.id.btn_delete)
        if (allowDelete) {
            deleteButton.visibility = View.VISIBLE
            deleteButton.setOnClickListener {
                setResult(RESULT_OK, Intent().putExtra(EXTRA_DELETED_URL, url))
                finish()
            }
        }

        audioSeek.setOnSeekBarChangeListener(seekListener)
        videoSeek.setOnSeekBarChangeListener(seekListener)
        audioPlay.setOnClickListener { toggleAudio() }
        videoPlay.setOnClickListener { toggleVideo() }

        val local = isLocalUri(url)

        when (kind) {
            "IMAGE" -> {
                imageView.visibility = View.VISIBLE
                label.visibility = View.VISIBLE
                label.text = "در حال بارگذاری تصویر..."
                if (local) loadLocalImage(url, imageView) else loadImage(url, imageView)
            }
            "AUDIO" -> {
                audioMode = true
                label.visibility = View.VISIBLE
                label.text = "در حال بارگذاری پیام صوتی..."
                if (local) playLocalAudio(url) else playAudio(url)
            }
            else -> {
                audioMode = false
                videoControls.visibility = View.VISIBLE
                label.visibility = View.VISIBLE
                label.text = "در حال بارگذاری ویدیو..."
                setupVideoView()
                if (local) playLocalVideo(url) else playVideo(url)
            }
        }
    }

    private fun isLocalUri(url: String): Boolean {
        val scheme = runCatching { Uri.parse(url).scheme }.getOrNull()
        return scheme == null || scheme == "file" || scheme == "content"
    }

    private fun setupVideoView() {
        val vv = findViewById<VideoView>(R.id.video_view)
        videoView = vv
        vv.visibility = View.VISIBLE
        vv.setOnPreparedListener { player ->
            if (isFinishing || isDestroyed) return@setOnPreparedListener
            label.visibility = View.GONE
            val duration = player.duration.coerceAtLeast(0)
            videoSeek.max = duration
            videoDuration.text = formatTime(duration)
            videoPlay.isEnabled = true
            player.start()
            updatePlayPause(true)
            startTicker()
        }
        vv.setOnCompletionListener {
            updatePlayPause(false)
            videoSeek.progress = 0
            videoCurrent.text = formatTime(0)
        }
        vv.setOnErrorListener { _, _, _ ->
            showError()
            true
        }
    }

    private fun playLocalVideo(url: String) {
        val vv = videoView ?: return
        try {
            vv.setVideoURI(Uri.parse(url))
            vv.requestFocus()
        } catch (_: Exception) {
            showError()
        }
    }

    private fun playVideo(url: String) {
        val app = application as? PartshopApplication ?: return
        executor.execute {
            try {
                val temp = downloadToCache(app, url, "video")
                mainHandler.post {
                    if (isFinishing || isDestroyed) {
                        temp.delete()
                        return@post
                    }
                    cleanup = { temp.delete() }
                    videoView?.setVideoPath(temp.absolutePath)
                    videoView?.requestFocus()
                }
            } catch (_: Exception) {
                mainHandler.post { showError() }
            }
        }
    }

    private fun playLocalAudio(url: String) {
        try {
            val uri = Uri.parse(url)
            val player = MediaPlayer()
            if (uri.scheme == "content") {
                player.setDataSource(this, uri)
            } else {
                player.setDataSource(uri.path ?: url)
            }
            attachAudio(player)
        } catch (_: Exception) {
            showError()
        }
    }

    private fun playAudio(url: String) {
        val app = application as? PartshopApplication ?: return
        executor.execute {
            try {
                val temp = downloadToCache(app, url, "audio")
                mainHandler.post {
                    if (isFinishing || isDestroyed) {
                        temp.delete()
                        return@post
                    }
                    cleanup = { temp.delete() }
                    try {
                        val player = MediaPlayer()
                        player.setDataSource(temp.absolutePath)
                        attachAudio(player)
                    } catch (_: Exception) {
                        showError()
                    }
                }
            } catch (_: Exception) {
                mainHandler.post { showError() }
            }
        }
    }

    private fun attachAudio(player: MediaPlayer) {
        audioPlayer = player
        player.setOnPreparedListener { mp ->
            if (isFinishing || isDestroyed) return@setOnPreparedListener
            label.visibility = View.GONE
            audioPanel.visibility = View.VISIBLE
            val duration = mp.duration.coerceAtLeast(0)
            audioSeek.max = duration
            audioDuration.text = formatTime(duration)
            audioPlay.isEnabled = true
            mp.start()
            updatePlayPause(true)
            startTicker()
        }
        player.setOnCompletionListener {
            updatePlayPause(false)
            audioSeek.progress = 0
            audioCurrent.text = formatTime(0)
        }
        player.setOnErrorListener { _, _, _ ->
            showError()
            true
        }
        player.prepareAsync()
    }

    private fun toggleAudio() {
        val player = audioPlayer ?: return
        if (player.isPlaying) {
            player.pause()
            updatePlayPause(false)
        } else {
            player.start()
            updatePlayPause(true)
            startTicker()
        }
    }

    private fun toggleVideo() {
        val vv = videoView ?: return
        if (vv.isPlaying) {
            vv.pause()
            updatePlayPause(false)
        } else {
            vv.start()
            updatePlayPause(true)
            startTicker()
        }
    }

    private fun updatePlayPause(playing: Boolean) {
        val icon = if (playing) R.drawable.ic_pause else R.drawable.ic_play
        audioPlay.setImageResource(icon)
        videoPlay.setImageResource(icon)
    }

    private fun startTicker() {
        mainHandler.removeCallbacks(progressUpdater)
        mainHandler.post(progressUpdater)
    }

    private fun showError() {
        if (isFinishing || isDestroyed) return
        label.visibility = View.VISIBLE
        label.text = "پخش این فایل ممکن نیست"
    }

    private fun formatTime(milliseconds: Int): String {
        val totalSeconds = (milliseconds / 1000).coerceAtLeast(0)
        return String.format(Locale.US, "%d:%02d", totalSeconds / 60, totalSeconds % 60)
    }

    private fun loadLocalImage(url: String, imageView: ImageView) {
        executor.execute {
            try {
                val uri = Uri.parse(url)
                val bitmap = if (uri.scheme == "content") {
                    contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                } else {
                    BitmapFactory.decodeFile(uri.path ?: url)
                } ?: error("decode")
                mainHandler.post {
                    if (isFinishing || isDestroyed) return@post
                    label.visibility = View.GONE
                    imageView.setImageBitmap(bitmap)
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

    private fun loadImage(url: String, imageView: ImageView) {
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
        mainHandler.removeCallbacks(progressUpdater)
        runCatching { videoView?.stopPlayback() }
        runCatching { audioPlayer?.stop() }
        runCatching { audioPlayer?.release() }
        audioPlayer = null
        cleanup?.invoke()
        executor.shutdownNow()
        super.onDestroy()
    }

    companion object {
        const val EXTRA_URL = "url"
        const val EXTRA_KIND = "kind"
        const val EXTRA_ALLOW_DELETE = "allow_delete"
        const val EXTRA_DELETED_URL = "deleted_url"

        fun intent(
            context: Context,
            url: String,
            kind: String = "VIDEO",
            allowDelete: Boolean = false,
            newTask: Boolean = true,
        ): Intent = Intent(context, MediaPlayerActivity::class.java).apply {
            putExtra(EXTRA_URL, url)
            putExtra(EXTRA_KIND, kind)
            putExtra(EXTRA_ALLOW_DELETE, allowDelete)
            if (newTask) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
}
