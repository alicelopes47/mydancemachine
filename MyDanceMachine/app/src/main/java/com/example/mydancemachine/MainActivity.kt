package com.example.mydancemachine

import android.net.Uri
import android.os.Bundle
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView


class MainActivity : AppCompatActivity() {

    private lateinit var playerView: PlayerView
    private var player: ExoPlayer? = null
    private var isFullscreen = false

    private var loopStart: Long = 0L
    private var loopEnd: Long = 0L
    private var isLoopActive = false
    private var selectingLoop = false
    private var loopClicks = 0
    private lateinit var playerContainer: FrameLayout

    private val pickVideoLauncher =
        registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            uri?.let { playVideo(it) }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_main)

        playerView = findViewById(R.id.playerView)
        val btnSelectVideo: Button = findViewById(R.id.btnSelectVideo)
        val btnLoop: Button = findViewById(R.id.btnLoop)
        playerContainer = findViewById(R.id.player_container)

        btnSelectVideo.setOnClickListener {
            val request = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
            pickVideoLauncher.launch(request)
        }

        playerView.setFullscreenButtonClickListener(object : PlayerView.FullscreenButtonClickListener {
            override fun onFullscreenButtonClick(isFullscreenButton: Boolean) {
                isFullscreen = !isFullscreen

                if (isFullscreen) {
                    supportActionBar?.hide()
                    window.decorView.systemUiVisibility = (
                            android.view.View.SYSTEM_UI_FLAG_FULLSCREEN or
                                    android.view.View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                                    android.view.View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                            )
                    playerContainer.layoutParams.height = ViewGroup.LayoutParams.MATCH_PARENT
                } else {
                    supportActionBar?.show()
                    window.decorView.systemUiVisibility = android.view.View.SYSTEM_UI_FLAG_VISIBLE
                    playerContainer.layoutParams.height =
                        resources.getDimensionPixelSize(R.dimen.player_height)
                }
                playerContainer.requestLayout()
            }
        })

        btnLoop.setOnClickListener {
            if (!isLoopActive) {
                Toast.makeText(this, "Clique duas vezes para definir início e fim do loop", Toast.LENGTH_SHORT).show()
                selectingLoop = true
                loopClicks = 0
                isLoopActive = true
            } else {
                // Desativa loop
                isLoopActive = false
                selectingLoop = false
                loopStart = 0L
                loopEnd = 0L
                Toast.makeText(this, "Loop desativado", Toast.LENGTH_SHORT).show()
            }
        }

        playerView.setOnClickListener {
            toggleFullscreen() // Alterna fullscreen ao tocar no PlayerView
        }

        val handler = android.os.Handler(mainLooper)
        val runnable = object : Runnable {
            override fun run() {
                player?.let {
                    if (isLoopActive && loopEnd > loopStart) {
                        val pos = it.currentPosition
                        if (pos >= loopEnd) it.seekTo(loopStart)
                    }
                }
                handler.postDelayed(this, 100)
            }
        }
        handler.post(runnable)

        // Clique no PlayerView define loopStart e loopEnd
        playerView.setOnClickListener {
            if (selectingLoop) {
                loopClicks++
                val currentPos = player?.currentPosition ?: 0L
                if (loopClicks == 1) {
                    loopStart = currentPos
                    Toast.makeText(this, "Início do loop definido: ${loopStart}ms", Toast.LENGTH_SHORT).show()
                } else if (loopClicks == 2) {
                    loopEnd = currentPos
                    selectingLoop = false
                    Toast.makeText(this, "Fim do loop definido: ${loopEnd}ms", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun initializePlayer() {
        player = ExoPlayer.Builder(this).build()
        playerView.player = player
    }


    private fun toggleFullscreen() {
        isFullscreen = !isFullscreen

        if (isFullscreen) {
            // Ativa fullscreen
            supportActionBar?.hide() // Esconde ActionBar
            window.decorView.systemUiVisibility = (
                    android.view.View.SYSTEM_UI_FLAG_FULLSCREEN or
                            android.view.View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                            android.view.View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    )

            playerView.layoutParams.height = android.view.ViewGroup.LayoutParams.MATCH_PARENT
            playerView.layoutParams.width = android.view.ViewGroup.LayoutParams.MATCH_PARENT
        } else {
            // Sai do fullscreen
            supportActionBar?.show()
            window.decorView.systemUiVisibility = android.view.View.SYSTEM_UI_FLAG_VISIBLE

            val params = playerView.layoutParams
            params.height = resources.getDimensionPixelSize(R.dimen.player_height) // Defina altura padrão
            params.width = android.view.ViewGroup.LayoutParams.MATCH_PARENT
            playerView.layoutParams = params
        }

        playerView.requestLayout()
    }
    private fun playVideo(uri: Uri) {
        if (player == null) initializePlayer()

        val mediaItem = MediaItem.fromUri(uri)
        player?.apply {
            setMediaItem(mediaItem)
            prepare()
            playWhenReady = true
        }
    }

    override fun onStop() {
        super.onStop()
        player?.release()
        player = null
    }
}

