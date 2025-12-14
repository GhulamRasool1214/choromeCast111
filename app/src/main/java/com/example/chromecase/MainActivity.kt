package com.example.chromecase


import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.example.chromecase.MediaProvider.toJson
import com.example.chromecase.databinding.ActivityMainBinding
import fi.iki.elonen.NanoHTTPD
import java.io.IOException
import java.net.NetworkInterface

class MainActivity : AppCompatActivity() {

    private val binding: ActivityMainBinding by lazy { ActivityMainBinding.inflate(layoutInflater) }
    private var httpServer: LocalWebServer? = null
    private var serverPort = 5621
    private var isServerRunning = false

    private val screenCaptureRequest = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            Toast.makeText(this, "Screen sharing ready", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(binding.root)

        setupUI()
        startWebServer()
    }

    private fun setupUI() {
        binding.toolbar.setNavigationOnClickListener {
            finish()
        }

        binding.btnCopyUrl.setOnClickListener {
            copyUrlToClipboard()
        }

        binding.btnShareUrl.setOnClickListener {
            shareUrl()
        }

        binding.btnRefresh.setOnClickListener {
            restartServer()
        }

        updateConnectionStatus()
    }

    private fun startWebServer() {
        try {
            httpServer = LocalWebServer(serverPort)
            httpServer?.start()
            isServerRunning = true

            val ipAddress = getLocalIpAddress()
            val url = "http://$ipAddress:$serverPort"

            binding.tvUrl.text = url
            binding.tvIpAddress.text = "IP: $ipAddress"
            binding.tvPort.text = "Port: $serverPort"

            updateConnectionStatus()

            Toast.makeText(this, "Server started successfully", Toast.LENGTH_SHORT).show()

        } catch (e: IOException) {
            Toast.makeText(this, "Failed to start server: ${e.message}", Toast.LENGTH_LONG).show()
            isServerRunning = false
            updateConnectionStatus()
        }
    }

    private fun restartServer() {
        stopWebServer()
        startWebServer()
    }

    private fun stopWebServer() {
        httpServer?.stop()
        httpServer = null
        isServerRunning = false
        updateConnectionStatus()
    }

    private fun updateConnectionStatus() {
        if (isServerRunning) {
            binding.statusIndicator.setBackgroundResource(R.drawable.ic_wifi)
            binding.tvStatus.text = "Server Running"
            binding.tvStatus.setTextColor(getColor(R.color.black))
        } else {
            binding.statusIndicator.setBackgroundResource(R.drawable.ic_share)
            binding.tvStatus.text = "Server Stopped"
            binding.tvStatus.setTextColor(getColor(R.color.white))
        }
    }

    private fun getLocalIpAddress(): String {
        try {
            val interfaces = NetworkInterface.getNetworkInterfaces()
            while (interfaces.hasMoreElements()) {
                val networkInterface = interfaces.nextElement()
                val addresses = networkInterface.inetAddresses

                while (addresses.hasMoreElements()) {
                    val address = addresses.nextElement()

                    if (!address.isLoopbackAddress && address is java.net.Inet4Address) {
                        val hostAddress = address.hostAddress
                        if (hostAddress != null && hostAddress.startsWith("192.168.")) {
                            return hostAddress
                        }
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return "Unable to get IP"
    }

    private fun copyUrlToClipboard() {
        val clipboard =
            getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
        val clip = android.content.ClipData.newPlainText("Cast URL", binding.tvUrl.text)
        clipboard.setPrimaryClip(clip)
        Toast.makeText(this, "URL copied to clipboard", Toast.LENGTH_SHORT).show()
    }

    private fun shareUrl() {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(
                Intent.EXTRA_TEXT,
                "Open this URL in your car browser to cast: ${binding.tvUrl.text}"
            )
            putExtra(Intent.EXTRA_SUBJECT, "Car Display Casting URL")
        }
        startActivity(Intent.createChooser(shareIntent, "Share URL"))
    }

    private fun requestScreenCapture() {
        val mediaProjectionManager =
            getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        screenCaptureRequest.launch(mediaProjectionManager.createScreenCaptureIntent())
    }

    override fun onDestroy() {
        super.onDestroy()
        stopWebServer()
    }

    // Local Web Server using NanoHTTPD
    inner class LocalWebServer(port: Int) : NanoHTTPD(port) {

        override fun serve(session: IHTTPSession): Response {
            val uri = session.uri

            return when {
                uri == "/" || uri == "/index.html" -> {
                    val html = getMainHtml()
                    newFixedLengthResponse(Response.Status.OK, "text/html", html)
                }

                uri == "/style.css" -> {
                    val css = getStyleCss()
                    newFixedLengthResponse(Response.Status.OK, "text/css", css)
                }

                uri == "/app.js" -> {
                    val js = getAppJs()
                    newFixedLengthResponse(Response.Status.OK, "application/javascript", js)
                }

                uri.startsWith("/media/") -> {
                    serveMediaFile(uri)
                }

                uri == "/api/media-list" -> {
                    serveMediaList(session)
                }

                else -> {
                    newFixedLengthResponse(Response.Status.NOT_FOUND, "text/plain", "404 Not Found")
                }
            }
        }

        private fun serveMediaList(session: IHTTPSession): Response {
            // Get media files from the device
            val mediaFiles = MediaProvider.getMediaFiles(this@MainActivity)
            val json = mediaFiles.toJson()

            return newFixedLengthResponse(Response.Status.OK, "application/json", json)
        }

        private fun serveMediaFile(uri: String): Response {
            try {
                val fileName = uri.substring(uri.lastIndexOf("/") + 1)
                val mediaFile =
                    MediaProvider.getMediaFileByName(this@MainActivity, fileName)

                if (mediaFile != null) {
                    val inputStream = contentResolver.openInputStream(mediaFile.uri)
                    return newChunkedResponse(
                        Response.Status.OK,
                        mediaFile.mimeType,
                        inputStream
                    )
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }

            return newFixedLengthResponse(
                Response.Status.NOT_FOUND,
                "text/plain",
                "Media file not found"
            )
        }

        private fun getMainHtml(): String {
            return """
                <!DOCTYPE html>
                <html lang="en">
                <head>
                    <meta charset="UTF-8">
                    <meta name="viewport" content="width=device-width, initial-scale=1.0">
                    <title>Car Display Media Cast</title>
                    <link rel="stylesheet" href="/style.css">
                </head>
                <body>
                    <div class="container">
                        <header>
                            <h1>🚗 Car Media Cast</h1>
                            <p class="subtitle">Stream your media to car display</p>
                        </header>
                        
                        <nav class="tabs">
                            <button class="tab active" data-type="images">📷 Images</button>
                            <button class="tab" data-type="videos">🎬 Videos</button>
                            <button class="tab" data-type="audios">🎵 Audios</button>
                        </nav>
                        
                        <div class="media-container" id="mediaContainer">
                            <div class="loading">Loading media files...</div>
                        </div>
                        
                        <div class="player" id="player" style="display: none;">
                            <button class="close-btn" id="closePlayer">✕</button>
                            <div class="player-content" id="playerContent"></div>
                            <div class="controls" id="controls" style="display: none;">
                                <button id="playPause">▶️</button>
                                <input type="range" id="seekBar" min="0" max="100" value="0">
                                <span id="timeDisplay">0:00 / 0:00</span>
                                <input type="range" id="volumeControl" min="0" max="100" value="70">
                            </div>
                        </div>
                    </div>
                    
                    <script src="/app.js"></script>
                </body>
                </html>
            """.trimIndent()
        }

        private fun getStyleCss(): String {
            return """
                * {
                    margin: 0;
                    padding: 0;
                    box-sizing: border-box;
                }
                
                body {
                    font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, Oxygen, Ubuntu, Cantarell, sans-serif;
                    background: linear-gradient(135deg, #1e3c72 0%, #2a5298 100%);
                    color: #fff;
                    min-height: 100vh;
                    padding: 20px;
                }
                
                .container {
                    max-width: 1400px;
                    margin: 0 auto;
                }
                
                header {
                    text-align: center;
                    margin-bottom: 30px;
                }
                
                header h1 {
                    font-size: 2.5em;
                    margin-bottom: 10px;
                    text-shadow: 2px 2px 4px rgba(0,0,0,0.3);
                }
                
                .subtitle {
                    font-size: 1.2em;
                    opacity: 0.9;
                }
                
                .tabs {
                    display: flex;
                    gap: 10px;
                    margin-bottom: 30px;
                    flex-wrap: wrap;
                }
                
                .tab {
                    flex: 1;
                    min-width: 150px;
                    padding: 15px 25px;
                    background: rgba(255, 255, 255, 0.1);
                    border: 2px solid rgba(255, 255, 255, 0.2);
                    border-radius: 12px;
                    color: white;
                    font-size: 1.1em;
                    cursor: pointer;
                    transition: all 0.3s ease;
                    backdrop-filter: blur(10px);
                }
                
                .tab:hover {
                    background: rgba(255, 255, 255, 0.2);
                    transform: translateY(-2px);
                }
                
                .tab.active {
                    background: rgba(74, 144, 226, 0.8);
                    border-color: #4A90E2;
                    box-shadow: 0 4px 15px rgba(74, 144, 226, 0.4);
                }
                
                .media-container {
                    display: grid;
                    grid-template-columns: repeat(auto-fill, minmax(250px, 1fr));
                    gap: 20px;
                    padding: 20px;
                    background: rgba(255, 255, 255, 0.05);
                    border-radius: 15px;
                    backdrop-filter: blur(10px);
                    min-height: 400px;
                }
                
                .media-item {
                    background: rgba(255, 255, 255, 0.1);
                    border-radius: 12px;
                    overflow: hidden;
                    cursor: pointer;
                    transition: all 0.3s ease;
                    border: 2px solid transparent;
                }
                
                .media-item:hover {
                    transform: translateY(-5px);
                    box-shadow: 0 10px 30px rgba(0,0,0,0.3);
                    border-color: #4A90E2;
                }
                
                .media-item img {
                    width: 100%;
                    height: 200px;
                    object-fit: cover;
                }
                
                .media-item video {
                    width: 100%;
                    height: 200px;
                    object-fit: cover;
                }
                
                .media-info {
                    padding: 15px;
                }
                
                .media-title {
                    font-weight: 600;
                    font-size: 1em;
                    margin-bottom: 5px;
                    white-space: nowrap;
                    overflow: hidden;
                    text-overflow: ellipsis;
                }
                
                .media-subtitle {
                    font-size: 0.9em;
                    opacity: 0.7;
                }
                
                .audio-item {
                    display: flex;
                    align-items: center;
                    padding: 15px;
                    gap: 15px;
                }
                
                .audio-icon {
                    width: 60px;
                    height: 60px;
                    background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
                    border-radius: 12px;
                    display: flex;
                    align-items: center;
                    justify-content: center;
                    font-size: 2em;
                }
                
                .loading {
                    grid-column: 1 / -1;
                    text-align: center;
                    padding: 60px;
                    font-size: 1.2em;
                    opacity: 0.7;
                }
                
                .player {
                    position: fixed;
                    top: 0;
                    left: 0;
                    width: 100%;
                    height: 100%;
                    background: rgba(0, 0, 0, 0.95);
                    display: flex;
                    flex-direction: column;
                    align-items: center;
                    justify-content: center;
                    z-index: 1000;
                    padding: 20px;
                }
                
                .close-btn {
                    position: absolute;
                    top: 20px;
                    right: 20px;
                    width: 50px;
                    height: 50px;
                    background: rgba(255, 255, 255, 0.2);
                    border: none;
                    border-radius: 50%;
                    color: white;
                    font-size: 1.5em;
                    cursor: pointer;
                    transition: all 0.3s ease;
                }
                
                .close-btn:hover {
                    background: rgba(255, 255, 255, 0.3);
                    transform: scale(1.1);
                }
                
                .player-content {
                    max-width: 90%;
                    max-height: 80vh;
                    display: flex;
                    align-items: center;
                    justify-content: center;
                }
                
                .player-content img {
                    max-width: 100%;
                    max-height: 80vh;
                    object-fit: contain;
                    border-radius: 8px;
                }
                
                .player-content video {
                    max-width: 100%;
                    max-height: 70vh;
                    border-radius: 8px;
                }
                
                .player-content audio {
                    width: 400px;
                }
                
                .controls {
                    position: absolute;
                    bottom: 30px;
                    left: 50%;
                    transform: translateX(-50%);
                    background: rgba(0, 0, 0, 0.8);
                    padding: 20px 30px;
                    border-radius: 50px;
                    display: flex;
                    gap: 15px;
                    align-items: center;
                    backdrop-filter: blur(10px);
                }
                
                .controls button {
                    background: none;
                    border: none;
                    color: white;
                    font-size: 1.5em;
                    cursor: pointer;
                    padding: 10px;
                    border-radius: 50%;
                    transition: all 0.3s ease;
                }
                
                .controls button:hover {
                    background: rgba(255, 255, 255, 0.2);
                }
                
                #seekBar {
                    width: 300px;
                }
                
                #volumeControl {
                    width: 100px;
                }
                
                input[type="range"] {
                    -webkit-appearance: none;
                    background: rgba(255, 255, 255, 0.3);
                    border-radius: 5px;
                    height: 5px;
                    outline: none;
                }
                
                input[type="range"]::-webkit-slider-thumb {
                    -webkit-appearance: none;
                    width: 15px;
                    height: 15px;
                    background: #4A90E2;
                    border-radius: 50%;
                    cursor: pointer;
                }
                
                #timeDisplay {
                    font-size: 0.9em;
                    white-space: nowrap;
                }
                
                @media (max-width: 768px) {
                    .media-container {
                        grid-template-columns: repeat(auto-fill, minmax(150px, 1fr));
                        gap: 10px;
                    }
                    
                    .controls {
                        width: 90%;
                        padding: 15px;
                    }
                    
                    #seekBar {
                        width: 150px;
                    }
                }
            """.trimIndent()
        }

        private fun getAppJs(): String {
            return """
        let currentMediaType = 'images';
        let currentMedia = null;
        let isPlaying = false;
        
        document.addEventListener('DOMContentLoaded', () => {
            setupTabs();
            setupPlayer();
            loadMedia('images');
        });
        
        function setupTabs() {
            const tabs = document.querySelectorAll('.tab');
            tabs.forEach(tab => {
                tab.addEventListener('click', () => {
                    tabs.forEach(t => t.classList.remove('active'));
                    tab.classList.add('active');
                    currentMediaType = tab.dataset.type;
                    loadMedia(currentMediaType);
                });
            });
        }
        
        function setupPlayer() {
            document.getElementById('closePlayer').addEventListener('click', closePlayer);
            document.getElementById('playPause').addEventListener('click', togglePlayPause);
            document.getElementById('seekBar').addEventListener('input', seek);
            document.getElementById('volumeControl').addEventListener('input', changeVolume);
        }
        
        async function loadMedia(type) {
            const container = document.getElementById('mediaContainer');
            container.innerHTML = '<div class="loading">Loading ' + type + '...</div>';
            
            try {
                const response = await fetch('/api/media-list?type=' + type);
                const mediaList = await response.json();
                
                if (!mediaList.length) {
                    container.innerHTML = '<div class="loading">No ' + type + ' found</div>';
                    return;
                }
                
                container.innerHTML = '';
                mediaList.forEach(media => {
                    container.appendChild(createMediaItem(media, type));
                });
            } catch {
                container.innerHTML = '<div class="loading">Error loading media</div>';
            }
        }
        
        function createMediaItem(media, type) {
            const item = document.createElement('div');
            item.className = 'media-item';
            item.onclick = () => playMedia(media, type);
            
            if (type === 'audios') {
                item.classList.add('audio-item');
                item.innerHTML = `
                    <div class="audio-icon">🎵</div>
       <div class="media-info" style="flex:1;">
    <div class="media-title">${'$'}{'$'}{media.name}</div>
    <div class="media-subtitle">${'$'}{'$'}{media.artist || "Unknown Artist"}</div>
</div>

                `;
            } else if (type === 'images') {
                item.innerHTML = `
                   <img src="/media/${'$'}{media.id}" alt="${'$'}{media.name}" loading="lazy">

                    <div class="media-info">
                       <div class="media-title">${'$'}{'$'}{media.name}</div>

                    </div>
                `;
            } else if (type === 'videos') {
    item.innerHTML = `
        <video src="/media/${'$'}{'$'}{media.id}" preload="metadata"></video>
        <div class="media-info">
            <div class="media-title">${'$'}{'$'}{media.name}</div>
            <div class="media-subtitle">${'$'}{'$'}{formatDuration(media.duration)}</div>
        </div>
    `;
}

            return item;
        }
        
        function playMedia(media, type) {
            const player = document.getElementById('player');
            const playerContent = document.getElementById('playerContent');
            const controls = document.getElementById('controls');
            
            player.style.display = 'flex';
            currentMedia = media;
            
          if (type === "images") {
    playerContent.innerHTML = "<img src=\"/media/${'$'}{'$'}{media.id}\" alt=\"${'$'}{'$'}{media.name}\">";
    controls.style.display = "none";
} else if (type === "videos") {
    playerContent.innerHTML = "<video id=\"videoPlayer\" src=\"/media/${'$'}{'$'}{media.id}\" controls autoplay></video>";
    controls.style.display = "flex";
    setupMediaControls("videoPlayer");
} else { // audio
    playerContent.innerHTML = 
        "<h2>${'$'}{'$'}{media.name}</h2>" +
        "<audio id=\"audioPlayer\" src=\"/media/${'$'}{'$'}{media.id}\" autoplay></audio>";
    controls.style.display = "flex";
    setupMediaControls("audioPlayer");
}

        }
        
        function setupMediaControls(id) {
            const media = document.getElementById(id);
            const seekBar = document.getElementById('seekBar');
            const timeDisplay = document.getElementById('timeDisplay');
            
            media.addEventListener('timeupdate', () => {
                seekBar.value = (media.currentTime / media.duration) * 100 || 0;
                timeDisplay.textContent =
                    formatTime(media.currentTime) + ' / ' + formatTime(media.duration);
            });
            
            media.onplay = () => {
                isPlaying = true;
                playPause.textContent = '⏸️';
            };
            media.onpause = () => {
                isPlaying = false;
                playPause.textContent = '▶️';
            };
        }
        
        function togglePlayPause() {
            const media = document.getElementById('videoPlayer') || document.getElementById('audioPlayer');
            if (media) isPlaying ? media.pause() : media.play();
        }
        
        function seek(e) {
            const media = document.getElementById('videoPlayer') || document.getElementById('audioPlayer');
            if (media) media.currentTime = (e.target.value / 100) * media.duration;
        }
        
        function changeVolume(e) {
            const media = document.getElementById('videoPlayer') || document.getElementById('audioPlayer');
            if (media) media.volume = e.target.value / 100;
        }
        
        function closePlayer() {
            player.style.display = 'none';
            playerContent.innerHTML = '';
            currentMedia = null;
            isPlaying = false;
        }
        
        function formatDuration(ms) {
            const s = Math.floor(ms / 1000);
            return Math.floor(s / 60) + ':' + (s % 60).toString().padStart(2, '0');
        }
        
        function formatTime(s) {
            if (isNaN(s)) return '0:00';
            return Math.floor(s / 60) + ':' + Math.floor(s % 60).toString().padStart(2, '0');
        }
    """.trimIndent()
        }

    }
}