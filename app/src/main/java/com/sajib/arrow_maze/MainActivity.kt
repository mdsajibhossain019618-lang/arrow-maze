package com.sajib.arrow_maze

import android.app.Activity
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import java.io.File
import android.view.Gravity
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.LinearLayout
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback

/**
 * Arrow Maze - Kotlin WebView wrapper around the approved 3D game.
 * Ads: real Google AdMob units. Sound: hub music + effects, no voice.
 */
class MainActivity : Activity() {

    companion object {
        // Google TEST AdMob ad unit IDs
        const val BANNER_ID = "ca-app-pub-3940256099942544/6300978111"
        const val INTERSTITIAL_ID = "ca-app-pub-3940256099942544/1033173712"
        const val REWARDED_ID = "ca-app-pub-3940256099942544/5224354917"
    }

    private lateinit var web: WebView
    private lateinit var events: DashboardEvents
    private var music: MediaPlayer? = null
    private var banner: AdView? = null
    private var interstitial: InterstitialAd? = null
    private var rewarded: RewardedAd? = null
    private var foreground = true
    private var lastInterstitial = 0L
    private var musicPrepared = false
    private var musicWanted = true
    private var focusRequest: AudioFocusRequest? = null

    private val prefs get() = getSharedPreferences("arrow_maze_settings", Context.MODE_PRIVATE)
    private fun setting(k: String) = prefs.getBoolean(k, true)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        musicWanted = setting("music")
        events = DashboardEvents(this)
        events.installIfFirst()
        events.event("app_open")
        events.flush()

        val root = LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
        web = WebView(this).apply {
layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,0,1f)
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.mediaPlaybackRequiresUserGesture = false
            webViewClient = WebViewClient()
            webChromeClient = WebChromeClient()
            addJavascriptInterface(Bridge(), "AndroidBridge")
            loadUrl("file:///android_asset/game.html")
        }
        root.addView(web)
        setContentView(root)

        // Native ambient hub music: starts immediately on open, no tap needed.
        // JS WebAudio music/sound in game.html (separate toggles)

        // AdMob ads: non-personalized, G rating.
        MobileAds.setRequestConfiguration(
            RequestConfiguration.Builder()
                .setMaxAdContentRating(RequestConfiguration.MAX_AD_CONTENT_RATING_G)
                .build()
        )
        MobileAds.initialize(this) {
            banner = AdView(this).apply {
                setAdSize(AdSize.BANNER)
                adUnitId = BANNER_ID
                adListener = object : AdListener() {
                    override fun onAdLoaded() { events.event("ad_banner") }
                }
                loadAd(adRequest())
layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT)
            }
            root.addView(banner)
            loadInterstitial()
            loadRewarded()
        }
    }

    private fun adRequest(): AdRequest =
        AdRequest.Builder().addNetworkExtrasBundle(
            com.google.ads.mediation.admob.AdMobAdapter::class.java,
            Bundle().apply { putString("npa", "1") } // non-personalized
        ).build()

    private fun loadInterstitial() {
        InterstitialAd.load(this, INTERSTITIAL_ID, adRequest(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) { interstitial = ad }
                override fun onAdFailedToLoad(e: LoadAdError) { interstitial = null }
            })
    }

    private fun loadRewarded() {
        RewardedAd.load(this, REWARDED_ID, adRequest(),
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) { rewarded = ad }
                override fun onAdFailedToLoad(e: LoadAdError) { rewarded = null }
            })
    }

    // ---------- music ----------
    // Robust loader: v1.0.3/v1.0.4 shipped music_loop.wav DEFLATED in the APK,
    // so assets.openFd() threw and music silently never played. Now: try the
    // file descriptor, and if the asset is compressed copy it to cache and
    // play from there. build.gradle also sets noCompress 'wav'.
    private fun startMusicPlayer() {
        if (!musicWanted || !foreground) return
        try {
            val am = getSystemService(AudioManager::class.java)
            if (focusRequest == null) {
                focusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                    .setAudioAttributes(AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                    .setOnAudioFocusChangeListener { change ->
                        if (change == AudioManager.AUDIOFOCUS_GAIN) applyMusic()
                        else if (change == AudioManager.AUDIOFOCUS_LOSS ||
                                 change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) pauseMusicPlayer()
                    }
                    .build()
            }
            am?.requestAudioFocus(focusRequest!!) // result never gates playback
            val existing = music
            if (existing != null) {
                if (musicPrepared && !existing.isPlaying) existing.start()
                return // if still preparing, OnPrepared starts it
            }
            musicPrepared = false
            music = MediaPlayer().apply {
                setAudioAttributes(AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                try {
                    val afd = assets.openFd("music_loop.wav")
                    setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                    afd.close()
                } catch (e: Exception) {
                    // Compressed asset: copy to cache, play from real file.
                    val f = File(cacheDir, "music_loop_hub.wav")
                    if (!f.exists() || f.length() == 0L) {
                        assets.open("music_loop.wav").use { input ->
                            f.outputStream().use { input.copyTo(it) }
                        }
                    }
                    setDataSource(f.absolutePath)
                }
                isLooping = true
                setVolume(1.0f, 1.0f)
                setOnPreparedListener {
                    musicPrepared = true
                    if (musicWanted && foreground) it.start()
                }
                setOnErrorListener { _, _, _ ->
                    musicPrepared = false; music?.release(); music = null; true
                }
                prepareAsync()
            }
        } catch (e: Exception) {
            musicPrepared = false; music?.release(); music = null
        }
    }

    private fun pauseMusicPlayer() {
        try { if (musicPrepared && music?.isPlaying == true) music?.pause() }
        catch (e: Exception) { /* not prepared yet; OnPrepared checks state */ }
    }

    private fun applyMusic() {
        if (musicWanted && foreground) startMusicPlayer() else pauseMusicPlayer()
    }

    // ---------- JS bridge ----------
    inner class Bridge {
        // Only the user's Settings toggle persists a choice.
        @JavascriptInterface fun setSetting(key: String, value: Boolean) {
            prefs.edit().putBoolean(key, value).apply()
            runOnUiThread {
                if (key == "music") { musicWanted = value; applyMusic() }
            }
        }

        // Lifecycle/JS playback control: never saves a preference.
        @JavascriptInterface fun pauseMusic() { runOnUiThread { pauseMusicPlayer() } }

        @JavascriptInterface fun setMusic(on: Boolean) {
            runOnUiThread { musicWanted = on; applyMusic() }
        }

        @JavascriptInterface fun vibrate(ms: Int) {
            if (!setting("vibration")) return
            val v = getSystemService(Vibrator::class.java) ?: return
            v.vibrate(VibrationEffect.createOneShot(ms.toLong().coerceIn(10, 300), VibrationEffect.DEFAULT_AMPLITUDE))
        }

        @JavascriptInterface fun event(type: String, score: Int, level: Int) {
            events.event(type, score, level)
        }

        @JavascriptInterface fun levelComplete(level: Int) {
            // Interstitial only at a level break, every 3 levels.
            if (level <= 5 || level % 3 != 0) return
            val now=System.currentTimeMillis(); if (now-lastInterstitial<60000) return; lastInterstitial=now
            runOnUiThread {
                val ad = interstitial ?: return@runOnUiThread
                ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                    override fun onAdDismissedFullScreenContent() { interstitial = null; loadInterstitial() }
                    override fun onAdShowedFullScreenContent() { events.event("ad_interstitial", 0, level) }
                }
                ad.show(this@MainActivity)
            }
        }

        @JavascriptInterface fun showRewarded() {
            runOnUiThread {
                val ad = rewarded
                if (ad == null) {
                    loadRewarded()
                    web.evaluateJavascript("window.onRewardFailed&&onRewardFailed()", null)
                    return@runOnUiThread
                }
                ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                    override fun onAdDismissedFullScreenContent() { rewarded = null; loadRewarded() }
                }
                ad.show(this@MainActivity) {
                    events.event("ad_rewarded")
                    web.evaluateJavascript("window.onRewardEarned&&onRewardEarned()", null)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume(); foreground = true
        banner?.resume(); applyMusic(); web.onResume()
    }

    override fun onPause() {
        foreground = false
        pauseMusicPlayer()      // background music stops when leaving the app
        banner?.pause(); web.onPause()
        super.onPause()
    }

    override fun onDestroy() {
        musicPrepared = false; music?.release(); music = null
        banner?.destroy()
        super.onDestroy()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        web.evaluateJavascript("window.goHome&&goHome()", null)
    }
}
