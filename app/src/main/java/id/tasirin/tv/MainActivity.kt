package id.tasirin.tv

import android.app.AlertDialog
import android.content.SharedPreferences
import android.content.pm.ActivityInfo
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.TextWatcher
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.PlayerView
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.util.concurrent.Executors

/**
 * Tasirin TV — pemutar TV live sederhana untuk HP dan Android TV/STB.
 * Player di atas, grid channel di bawah. Tanpa popup, tanpa iklan.
 */
class MainActivity : AppCompatActivity() {

    private enum class Tab { ALL, FAVORITES, RECENT }

    private lateinit var prefs: SharedPreferences
    private lateinit var repository: PlaylistRepository
    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

    private lateinit var playerWrap: FrameLayout
    private lateinit var playerView: PlayerView
    private lateinit var playerHint: TextView
    private lateinit var header: LinearLayout
    private lateinit var nowPlaying: TextView
    private lateinit var nowGroup: TextView
    private lateinit var nowLogo: ImageView
    private lateinit var playerControls: FrameLayout
    private lateinit var playPauseButton: ImageButton
    private lateinit var muteButton: ImageButton
    private lateinit var favButton: ImageButton
    private lateinit var listWrap: FrameLayout
    private lateinit var bottomHint: TextView
    private lateinit var grid: RecyclerView
    private lateinit var loading: ProgressBar
    private lateinit var emptyText: TextView
    private lateinit var searchInput: EditText
    private lateinit var categoryButton: Button
    private lateinit var adapter: ChannelAdapter

    private var player: ExoPlayer? = null
    private var allChannels: List<Channel> = emptyList()
    private var tab = Tab.ALL
    private var category: String? = null
    private var query = ""
    private var currentChannel: Channel? = null
    private var fullscreen = false
    private var wasPlaying = false
    private var currentList: List<Channel> = emptyList()
    private var muted = false
    private val hideControls = Runnable {
        if (player?.isPlaying == true) {
            playerControls.visibility = View.GONE
        }
    }
    private var skipAttempts = 0
    private var awaitingPlayback = false
    private var initialFocusDone = false
    private val watchdog = Runnable {
        if (awaitingPlayback && player?.isPlaying != true) {
            skipDeadChannel()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        prefs = getSharedPreferences(PREFS, MODE_PRIVATE)
        repository = PlaylistRepository(this)

        playerWrap = findViewById(R.id.playerWrap)
        playerView = findViewById(R.id.playerView)
        playerHint = findViewById(R.id.playerHint)
        header = findViewById(R.id.header)
        nowPlaying = findViewById(R.id.nowPlaying)
        nowGroup = findViewById(R.id.nowGroup)
        nowLogo = findViewById(R.id.nowLogo)
        playerControls = findViewById(R.id.playerControls)
        playPauseButton = findViewById(R.id.playPauseButton)
        muteButton = findViewById(R.id.muteButton)
        favButton = findViewById(R.id.favButton)
        listWrap = findViewById(R.id.listWrap)
        bottomHint = findViewById(R.id.bottomHint)
        loading = findViewById(R.id.loading)
        emptyText = findViewById(R.id.emptyText)
        searchInput = findViewById(R.id.searchInput)
        categoryButton = findViewById(R.id.categoryButton)

        // Tinggi player mengikuti rasio 16:9 lebar layar.
        playerWrap.post {
            if (!fullscreen && playerWrap.width > 0) {
                val params = playerWrap.layoutParams
                params.height = playerWrap.width * 9 / 16
                playerWrap.layoutParams = params
            }
        }

        adapter = ChannelAdapter(
            onClick = { play(it) },
            onLongClick = { toggleFavorite(it) },
        )
        grid = findViewById(R.id.channelGrid)
        val widthDp = resources.displayMetrics.widthPixels /
            resources.displayMetrics.density
        val span = (widthDp / 88).toInt().coerceIn(4, 8)
        grid.layoutManager = GridLayoutManager(this, span)
        grid.adapter = adapter

        searchInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) = Unit
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {
                query = s?.toString().orEmpty().trim()
                applyFilter()
            }
            override fun afterTextChanged(s: Editable?) = Unit
        })

        categoryButton.setOnClickListener { showCategoryDialog() }
        findViewById<View>(R.id.fullscreenButton).setOnClickListener {
            setFullscreen(!fullscreen)
            showControls()
        }
        // Ketuk player: tampil/sembunyi kontrol.
        playerWrap.setOnClickListener {
            if (playerControls.visibility == View.VISIBLE) {
                playerControls.visibility = View.GONE
                mainHandler.removeCallbacks(hideControls)
            } else {
                showControls()
            }
        }
        playPauseButton.setOnClickListener {
            val exo = player ?: return@setOnClickListener
            if (exo.isPlaying) exo.pause() else exo.play()
            showControls()
        }
        findViewById<View>(R.id.prevButton).setOnClickListener {
            playAdjacent(-1); showControls()
        }
        findViewById<View>(R.id.nextButton).setOnClickListener {
            playAdjacent(1); showControls()
        }
        muteButton.setOnClickListener {
            muted = !muted
            player?.volume = if (muted) 0f else 1f
            muteButton.setImageResource(
                if (muted) R.drawable.ic_volume_off else R.drawable.ic_volume
            )
            showControls()
        }
        favButton.setOnClickListener {
            currentChannel?.let { toggleFavorite(it) }
            showControls()
        }
        findViewById<View>(R.id.settingsButton).setOnClickListener {
            showSettingsDialog()
        }
        // Ketuk logo = pulang ke Semua; ketuk pil aktif lagi = Semua juga.
        findViewById<View>(R.id.logoArea).setOnClickListener {
            tab = Tab.ALL
            category = null
            categoryButton.text = "INDONESIA  ▾"
            searchInput.setText("")
            searchInput.visibility = View.GONE
            applyFilter()
        }
        findViewById<View>(R.id.searchButton).setOnClickListener {
            if (searchInput.visibility == View.VISIBLE) {
                searchInput.setText("")
                searchInput.visibility = View.GONE
            } else {
                searchInput.visibility = View.VISIBLE
                searchInput.requestFocus()
            }
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        loadPlaylist()
    }

    // ---------- Playlist ----------

    private fun playlistUrl(): String =
        prefs.getString(KEY_PLAYLIST_URL, null)
            ?.takeIf { it.isNotBlank() }
            ?: PlaylistRepository.DEFAULT_PLAYLIST_URL

    private fun loadPlaylist() {
        loading.visibility = View.VISIBLE
        emptyText.visibility = View.GONE
        val url = playlistUrl()
        executor.execute {
            try {
                val result = repository.load(url)
                mainHandler.post {
                    loading.visibility = View.GONE
                    allChannels = result.channels
                    if (result.fromCache) {
                        toast("Jaringan bermasalah, memakai daftar channel tersimpan")
                    }
                    applyFilter()
                    resumeLastChannel()
                }
            } catch (e: Exception) {
                mainHandler.post {
                    loading.visibility = View.GONE
                    emptyText.text =
                        "Gagal memuat daftar channel.\nPeriksa koneksi internet, lalu buka menu Playlist untuk mencoba lagi."
                    emptyText.visibility = View.VISIBLE
                }
            }
        }
    }

    /** Buka aplikasi langsung putar: channel terakhir, atau pertama. */
    private fun resumeLastChannel() {
        if (currentChannel != null || allChannels.isEmpty()) return
        val lastKey = prefs.getString(KEY_LAST, null)
        val channel = allChannels.firstOrNull { it.key == lastKey }
            ?: ChannelOrdering.sort(allChannels).first()
        play(channel)
    }

    // ---------- Filter ----------

    private fun favoriteKeys(): Set<String> =
        prefs.getStringSet(KEY_FAVORITES, emptySet()) ?: emptySet()

    private fun recentKeys(): List<String> =
        prefs.getString(KEY_RECENT, "").orEmpty()
            .split('\n').filter { it.isNotBlank() }

    private fun applyFilter() {
        if (!::adapter.isInitialized) return
        var list = when (tab) {
            Tab.ALL -> ChannelOrdering.sort(allChannels)
            Tab.FAVORITES -> allChannels.filter { it.key in favoriteKeys() }
            Tab.RECENT -> {
                val byKey = allChannels.associateBy { it.key }
                recentKeys().mapNotNull { byKey[it] }
            }
        }
        category?.let { cat -> list = list.filter { it.group == cat } }
        if (query.isNotEmpty()) {
            list = list.filter { it.name.contains(query, ignoreCase = true) }
        }
        currentList = list
        adapter.submit(list, favoriteKeys(), currentChannel?.key)
        if (!initialFocusDone && list.isNotEmpty()) {
            initialFocusDone = true
            grid.post { grid.getChildAt(0)?.requestFocus() }
        }
        if (allChannels.isNotEmpty() && list.isEmpty()) {
            emptyText.text = when (tab) {
                Tab.FAVORITES ->
                    "Belum ada favorit.\nTekan lama channel untuk menjadikannya favorit."
                Tab.RECENT -> "Belum ada channel yang ditonton."
                Tab.ALL -> "Tidak ada channel yang cocok."
            }
            emptyText.visibility = View.VISIBLE
        } else {
            emptyText.visibility = View.GONE
        }
    }

    private fun toggleFavorite(channel: Channel) {
        val favorites = favoriteKeys().toMutableSet()
        val added = if (channel.key in favorites) {
            favorites.remove(channel.key); false
        } else {
            favorites.add(channel.key); true
        }
        prefs.edit().putStringSet(KEY_FAVORITES, favorites).apply()
        updateFavButton()
        toast(
            if (added) "${channel.name} ditambahkan ke Favorit"
            else "${channel.name} dihapus dari Favorit"
        )
        applyFilter()
    }

    private fun showCategoryDialog() {
        if (allChannels.isEmpty()) {
            toast("Daftar channel belum termuat")
            return
        }
        val counts = allChannels.groupingBy { it.group }.eachCount()
        val groups = M3uParser.sortGroups(counts.keys)
        val labels = mutableListOf("Semua kategori (${allChannels.size})")
        labels += groups.map { "$it (${counts[it]})" }
        AlertDialog.Builder(this)
            .setTitle("Kategori")
            .setItems(labels.toTypedArray()) { _, which ->
                category = if (which == 0) null else groups[which - 1]
                categoryButton.text = (category?.uppercase() ?: "INDONESIA") + "  ▾"
                applyFilter()
            }
            .show()
    }

    private fun showSettingsDialog() {
        val items = arrayOf(
            "Semua channel",
            "Favorit",
            "Terakhir ditonton",
            "Playlist channel",
            "Muat ulang daftar channel",
            "Tentang Tasirin TV v0.2.0",
        )
        AlertDialog.Builder(this)
            .setTitle("Pengaturan")
            .setItems(items) { _, which ->
                when (which) {
                    0 -> { tab = Tab.ALL; applyFilter() }
                    1 -> { tab = Tab.FAVORITES; applyFilter() }
                    2 -> { tab = Tab.RECENT; applyFilter() }
                    3 -> showPlaylistDialog()
                    4 -> loadPlaylist()
                    5 -> toast("Tasirin TV v0.2.0 — ringan, tanpa popup")
                }
            }
            .show()
    }

    private fun showPlaylistDialog() {
        val input = EditText(this).apply {
            setText(playlistUrl())
            setSelection(text.length)
            hint = "Alamat playlist M3U"
            setPadding(48, 32, 48, 32)
        }
        AlertDialog.Builder(this)
            .setTitle("Playlist channel")
            .setMessage(
                "Bawaan memakai daftar publik Indonesia dari iptv-org. " +
                    "Kamu bisa menggantinya dengan alamat playlist M3U milikmu sendiri."
            )
            .setView(input)
            .setPositiveButton("Simpan & muat") { _, _ ->
                val url = input.text.toString().trim()
                if (url.startsWith("http://") || url.startsWith("https://")) {
                    prefs.edit().putString(KEY_PLAYLIST_URL, url).apply()
                    category = null
                    categoryButton.text = "INDONESIA  ▾"
                    loadPlaylist()
                } else {
                    toast("Alamat playlist tidak valid")
                }
            }
            .setNeutralButton("Pakai bawaan") { _, _ ->
                prefs.edit().remove(KEY_PLAYLIST_URL).apply()
                category = null
                categoryButton.text = "INDONESIA  ▾"
                loadPlaylist()
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    // ---------- Pemutaran ----------

    private fun play(channel: Channel, autoSkip: Boolean = false) {
        if (!autoSkip) skipAttempts = 0
        currentChannel = channel
        playerHint.visibility = View.GONE
        nowPlaying.text = channel.name
        nowGroup.text = channel.group
        if (channel.logoUrl.isNotEmpty()) {
            Glide.with(nowLogo).load(channel.logoUrl)
                .placeholder(R.drawable.bg_logo)
                .error(R.drawable.bg_logo)
                .into(nowLogo)
        } else {
            Glide.with(nowLogo).clear(nowLogo)
            nowLogo.setImageDrawable(null)
        }
        updateFavButton()
        applyFilter()
        showControls()

        val recents = (listOf(channel.key) + recentKeys())
            .distinct().take(30)
        prefs.edit()
            .putString(KEY_RECENT, recents.joinToString("\n"))
            .putString(KEY_LAST, channel.key)
            .apply()

        // Header khusus per channel (referer/user-agent dari playlist).
        val headers = mutableMapOf<String, String>()
        if (channel.referer.isNotEmpty()) headers["Referer"] = channel.referer
        val httpFactory = DefaultHttpDataSource.Factory()
            .setUserAgent(channel.userAgent.ifEmpty { "TasirinTV/0.2.0" })
            .setDefaultRequestProperties(headers)
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(8_000)
            .setReadTimeoutMs(12_000)
        val dataSourceFactory = DefaultDataSource.Factory(this, httpFactory)
        val mediaSourceFactory = DefaultMediaSourceFactory(this)
            .setDataSourceFactory(dataSourceFactory)

        // Satu player dipakai ulang: lebih ringan di STB.
        val exo = player ?: ExoPlayer.Builder(this).build().also {
            player = it
            playerView.player = it
            it.addListener(playerListener)
        }
        exo.volume = if (muted) 0f else 1f
        exo.stop()
        exo.clearMediaItems()
        exo.setMediaSource(
            mediaSourceFactory.createMediaSource(
                MediaItem.fromUri(channel.url)
            )
        )
        exo.prepare()
        exo.playWhenReady = true
        awaitingPlayback = true
        mainHandler.removeCallbacks(watchdog)
        mainHandler.postDelayed(watchdog, 12_000)
    }

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            playPauseButton.setImageResource(
                if (isPlaying) R.drawable.ic_pause else R.drawable.ic_play
            )
            if (isPlaying) {
                awaitingPlayback = false
                skipAttempts = 0
                mainHandler.removeCallbacks(watchdog)
                showControls()
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            if (awaitingPlayback) skipDeadChannel()
        }
    }

    /** Channel mati/gagal: lompat ke berikutnya, maks 15 kali. */
    private fun skipDeadChannel() {
        awaitingPlayback = false
        mainHandler.removeCallbacks(watchdog)
        if (currentList.size < 2 || skipAttempts >= 15) {
            toast("Channel tidak bisa diputar. Periksa koneksi atau pilih channel lain.")
            return
        }
        skipAttempts++
        if (skipAttempts == 1) {
            toast("Channel mati, mencari yang hidup…")
        }
        val index = currentList.indexOfFirst { it.key == currentChannel?.key }
        val next = currentList[
            (index + 1 + currentList.size) % currentList.size
        ]
        play(next, autoSkip = true)
    }

    private fun showControls() {
        playerControls.visibility = View.VISIBLE
        mainHandler.removeCallbacks(hideControls)
        mainHandler.postDelayed(hideControls, 3_500)
    }

    private fun updateFavButton() {
        val isFav = currentChannel?.key in favoriteKeys()
        favButton.setImageResource(
            if (isFav) R.drawable.ic_star else R.drawable.ic_star_border
        )
        favButton.setColorFilter(
            if (isFav) 0xFFFFC107.toInt() else 0xFFFFFFFF.toInt()
        )
    }

    private fun playAdjacent(step: Int) {
        if (currentList.isEmpty()) return
        val index = currentList.indexOfFirst { it.key == currentChannel?.key }
        val next = if (index < 0) {
            currentList.first()
        } else {
            currentList[(index + step + currentList.size) % currentList.size]
        }
        play(next)
    }

    private fun setFullscreen(enabled: Boolean) {
        fullscreen = enabled
        val visibility = if (enabled) View.GONE else View.VISIBLE
        header.visibility = visibility
        if (enabled) searchInput.visibility = View.GONE
        listWrap.visibility = visibility
        bottomHint.visibility = visibility
        val params = playerWrap.layoutParams
        params.height = if (enabled) {
            LinearLayout.LayoutParams.MATCH_PARENT
        } else {
            playerWrap.width * 9 / 16
        }
        playerWrap.layoutParams = params
        requestedOrientation = if (enabled) {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        } else {
            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = if (enabled) {
            View.SYSTEM_UI_FLAG_FULLSCREEN or
                View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
        } else {
            View.SYSTEM_UI_FLAG_VISIBLE
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_CHANNEL_UP,
                KeyEvent.KEYCODE_MEDIA_NEXT,
                KeyEvent.KEYCODE_PAGE_DOWN -> {
                    playAdjacent(1); showControls(); return true
                }
                KeyEvent.KEYCODE_CHANNEL_DOWN,
                KeyEvent.KEYCODE_MEDIA_PREVIOUS,
                KeyEvent.KEYCODE_PAGE_UP -> {
                    playAdjacent(-1); showControls(); return true
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (fullscreen) {
            setFullscreen(false)
        } else {
            @Suppress("DEPRECATION")
            super.onBackPressed()
        }
    }

    override fun onStop() {
        super.onStop()
        wasPlaying = player?.playWhenReady == true
        player?.pause()
    }

    override fun onStart() {
        super.onStart()
        if (wasPlaying) player?.play()
    }

    override fun onDestroy() {
        player?.release()
        player = null
        executor.shutdownNow()
        super.onDestroy()
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    companion object {
        private const val PREFS = "tasirin_tv"
        private const val KEY_PLAYLIST_URL = "playlist_url"
        private const val KEY_FAVORITES = "favorites"
        private const val KEY_RECENT = "recent"
        private const val KEY_LAST = "last_channel"
    }
}
