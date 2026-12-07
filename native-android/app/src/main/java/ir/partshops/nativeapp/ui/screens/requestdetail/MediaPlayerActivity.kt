package ir.partshops.nativeapp.ui.screens.requestdetail

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.view.Window
import android.view.WindowManager
import android.widget.Button
import android.widget.ImageView
import android.widget.MediaController
import android.widget.TextView
import android.widget.VideoView
import coil.load
import ir.partshops.nativeapp.R

class MediaPlayerActivity : Activity() {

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
                label.visibility = View.GONE
                imageView.load(url)
            }
            else -> {
                imageView.visibility = View.GONE
                if (kind == "AUDIO") {
                    label.visibility = View.VISIBLE
                    label.text = "در حال پخش پیام صوتی"
                } else {
                    label.visibility = View.GONE
                }
                val controller = MediaController(this)
                controller.setAnchorView(videoView)
                videoView.setMediaController(controller)
                videoView.setVideoURI(Uri.parse(url))
                videoView.requestFocus()
                videoView.setOnPreparedListener { it.start() }
                videoView.setOnErrorListener { _, _, _ ->
                    label.visibility = View.VISIBLE
                    label.text = "پخش این فایل ممکن نیست"
                    true
                }
            }
        }
    }

    override fun onDestroy() {
        runCatching { findViewById<VideoView>(R.id.video_view).stopPlayback() }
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
