package com.mrtanvir.jarvis

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import java.util.Locale

private val Navy = Color(0xFF030914)
private val Panel = Color(0xFF0A1B2D)
private val Cyan = Color(0xFF27B7FF)
private val Pale = Color(0xFFEAF7FF)

class MainActivity : ComponentActivity(), TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = null
    private var recognizer: SpeechRecognizer? = null
    private var ttsReady = false

    private var status by mutableStateOf("SYSTEM ONLINE")
    private var heard by mutableStateOf("তোমার কথা এখানে দেখা যাবে")
    private var reply by mutableStateOf("হ্যালো তানভীর। আমি জার্ভিস। কথা বলতে মাইক্রোফোনে চাপ দাও।")
    private var listening by mutableStateOf(false)

    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) startListening()
            else say("মাইক্রোফোন ব্যবহারের অনুমতি প্রয়োজন।")
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this, this)
        setContent {
            JarvisScreen(
                status = status, heard = heard, reply = reply, listening = listening,
                onMic = { requestAndListen() }
            )
        }
    }

    override fun onInit(result: Int) {
        if (result == TextToSpeech.SUCCESS) {
            ttsReady = true
            tts?.language = Locale("bn", "BD")
            // Android uses the best installed Bengali voice. Voice gender depends on the device's TTS engine.
            val voices = tts?.voices.orEmpty()
            val preferred = voices.firstOrNull {
                it.locale.language == "bn" && !it.isNetworkConnectionRequired
            } ?: voices.firstOrNull { it.locale.language == "bn" }
            if (preferred != null) tts?.voice = preferred
        }
    }

    private fun requestAndListen() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
            == PackageManager.PERMISSION_GRANTED) startListening()
        else permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }

    private fun startListening() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            say("এই ফোনে Speech Recognition সেবা পাওয়া যাচ্ছে না। Google app বা speech service পরীক্ষা করো।")
            return
        }
        recognizer?.destroy()
        recognizer = SpeechRecognizer.createSpeechRecognizer(this)
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "bn-BD")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "bn-BD")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        recognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { status = "LISTENING"; listening = true }
            override fun onBeginningOfSpeech() { status = "LISTENING..." }
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { listening = false; status = "THINKING" }
            override fun onError(error: Int) {
                listening = false
                status = "SYSTEM ONLINE"
                reply = "কথা বুঝতে পারিনি। আবার চেষ্টা করো।"
            }
            override fun onResults(results: Bundle?) {
                listening = false
                val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (text.isNullOrBlank()) {
                    status = "SYSTEM ONLINE"
                    return
                }
                heard = text
                handleCommand(text)
            }
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        try { recognizer?.startListening(intent) }
        catch (_: Exception) { listening = false; status = "SYSTEM ONLINE"; say("মাইক্রোফোন চালু করা যায়নি।") }
    }

    private fun handleCommand(raw: String) {
        val q = raw.lowercase(Locale.ROOT)
        when {
            q.contains("সময়") || q.contains("time") ->
                say("এখন সময় ${java.text.SimpleDateFormat("hh:mm a", Locale("bn", "BD")).format(java.util.Date())}")
            q.contains("তারিখ") || q.contains("date") ->
                say("আজ ${java.text.SimpleDateFormat("dd MMMM yyyy", Locale("bn", "BD")).format(java.util.Date())}")
            q.contains("তোমার নাম") || q.contains("তোমার পরিচয়") ->
                say("আমার নাম জার্ভিস। আমি তানভীরের ভয়েস অ্যাসিস্ট্যান্ট।")
            q.contains("ইউটিউব") || q.contains("youtube") -> {
                say("ইউটিউব খুলছি।")
                val search = raw.replace(Regex("(?i)ইউটিউব|youtube|সার্চ করো|খুঁজে দাও"), "").trim()
                val url = if (search.isBlank()) "https://www.youtube.com"
                          else "https://www.youtube.com/results?search_query=${Uri.encode(search)}"
                openUrl(url)
            }
            q.contains("গুগল") || q.contains("google") || q.contains("সার্চ") -> {
                say("গুগলে খুঁজে দেখাচ্ছি।")
                openUrl("https://www.google.com/search?q=${Uri.encode(raw)}")
            }
            q.contains("ক্রোম") || q.contains("chrome") -> {
                say("ক্রোম খোলার চেষ্টা করছি।")
                val launch = packageManager.getLaunchIntentForPackage("com.android.chrome")
                if (launch != null) startActivity(launch) else say("ক্রোম পাওয়া যায়নি।")
            }
            q.contains("বন্ধ করো") || q.contains("stop") -> say("ঠিক আছে তানভীর।")
            else -> say("এই সংস্করণে এখনো AI Brain যুক্ত হয়নি। পরের ধাপে Gemini যুক্ত করব।")
        }
    }

    private fun openUrl(url: String) {
        try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
        catch (_: Exception) { say("লিংকটি খোলা যায়নি।") }
    }

    private fun say(text: String) {
        reply = text
        status = "SPEAKING"
        if (ttsReady) {
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "jarvis_reply")
            status = "SYSTEM ONLINE"
        } else status = "SYSTEM ONLINE"
    }

    override fun onDestroy() {
        recognizer?.destroy()
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}

@Composable
private fun JarvisScreen(
    status: String, heard: String, reply: String, listening: Boolean, onMic: () -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "core")
    val pulse by infinite.animateFloat(
        initialValue = 0.92f, targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(1300), RepeatMode.Reverse), label = "pulse"
    )
    MaterialTheme(colorScheme = darkColorScheme(
        background = Navy, surface = Panel, primary = Cyan, onBackground = Pale, onSurface = Pale
    )) {
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(listOf(Color(0xFF07182A), Navy, Color(0xFF02060D)))
            )
        ) {
            Column(
                Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("M R TANVIR", color = Cyan, fontSize = 13.sp, letterSpacing = 5.sp)
                Spacer(Modifier.height(7.dp))
                Text("J.A.R.V.I.S", color = Pale, fontSize = 30.sp, fontWeight = FontWeight.Bold, letterSpacing = 4.sp)
                Text("PERSONAL VOICE INTELLIGENCE", color = Color(0xFF7DAAC8), fontSize = 10.sp, letterSpacing = 2.sp)
                Spacer(Modifier.height(32.dp))

                Box(
                    Modifier.size(230.dp).shadow(25.dp, CircleShape)
                        .border(2.dp, Cyan.copy(alpha = 0.7f), CircleShape)
                        .background(Color(0xFF071B30), CircleShape)
                        .padding(13.dp).border(1.dp, Cyan.copy(alpha = 0.35f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        Modifier.size((175 * pulse).dp).border(2.dp, Cyan.copy(alpha = 0.65f), CircleShape)
                            .background(Brush.radialGradient(listOf(Color(0xFF14517A), Color(0xFF061323))), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("AI", color = Cyan, fontSize = 42.sp, fontWeight = FontWeight.Light)
                            Text("CORE", color = Pale, fontSize = 11.sp, letterSpacing = 4.sp)
                        }
                    }
                }
                Spacer(Modifier.height(25.dp))
                Text(status, color = if (listening) Color(0xFF61E6FF) else Cyan, fontSize = 13.sp, letterSpacing = 3.sp)
                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = onMic,
                    modifier = Modifier.size(82.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0D3554))
                ) { Text("🎙", fontSize = 32.sp) }
                Text("TAP TO SPEAK", color = Color(0xFF83AFCB), fontSize = 10.sp, letterSpacing = 2.sp)
                Spacer(Modifier.height(25.dp))

                InfoPanel("YOU SAID", heard)
                Spacer(Modifier.height(12.dp))
                InfoPanel("JARVIS RESPONSE", reply)
                Spacer(Modifier.weight(1f))
                Text("VOICE-FIRST • BENGALI / ENGLISH", color = Color(0xFF54738D), fontSize = 10.sp)
            }
        }
    }
}

@Composable
private fun InfoPanel(title: String, body: String) {
    Column(
        Modifier.fillMaxWidth().background(Panel.copy(alpha = 0.92f), RoundedCornerShape(16.dp))
            .border(1.dp, Cyan.copy(alpha = 0.25f), RoundedCornerShape(16.dp)).padding(16.dp)
    ) {
        Text(title, color = Cyan, fontSize = 10.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(7.dp))
        Text(body, color = Pale, fontSize = 14.sp, lineHeight = 21.sp)
    }
}
