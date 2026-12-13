package com.example.jarvis

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.RecognitionListener
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.view.View
import android.widget.*
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private lateinit var tts: TextToSpeech
    private var recognizer: SpeechRecognizer? = null
    private lateinit var status: TextView
    private lateinit var transcript: TextView
    private lateinit var reply: TextView
    private lateinit var mic: Button
    private lateinit var languageButton: Button
    private lateinit var endpointInput: EditText
    private lateinit var accessTokenInput: EditText
    private var hinglish = true
    private val executor = Executors.newSingleThreadExecutor()
    private val cyan = Color.rgb(45, 220, 255)
    private val bg = Color.rgb(4, 10, 22)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        tts = TextToSpeech(this, this)
        buildUi()
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 44)
        }
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(24, 28, 24, 24)
            setBackgroundColor(bg)
        }
        val title = TextView(this).apply {
            text = "J.A.R.V.I.S."
            textSize = 32f
            typeface = Typeface.DEFAULT_BOLD
            letterSpacing = 0.18f
            gravity = Gravity.CENTER
            setTextColor(cyan)
        }
        val sub = TextView(this).apply {
            text = "PERSONAL AI ASSISTANT"
            textSize = 11f
            letterSpacing = 0.22f
            gravity = Gravity.CENTER
            setTextColor(Color.LTGRAY)
        }
        val orb = TextView(this).apply {
            text = "◎"
            textSize = 112f
            gravity = Gravity.CENTER
            setTextColor(cyan)
            setPadding(0, 18, 0, 8)
        }
        status = TextView(this).apply {
            text = "● SYSTEM READY"
            textSize = 13f
            gravity = Gravity.CENTER
            setTextColor(cyan)
        }
        transcript = TextView(this).apply {
            text = "You: Tap the microphone and speak."
            textSize = 15f
            gravity = Gravity.CENTER
            setTextColor(Color.LTGRAY)
            setPadding(8, 22, 8, 8)
        }
        reply = TextView(this).apply {
            text = "Hello. I am JARVIS. How may I help you?"
            textSize = 19f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setPadding(12, 14, 12, 22)
        }
        mic = Button(this).apply {
            text = "🎙  TAP TO SPEAK"
            textSize = 15f
            setTextColor(Color.BLACK)
            background = rounded(cyan)
            setOnClickListener { startListening() }
        }
        languageButton = Button(this).apply {
            text = "LANGUAGE: HINGLISH"
            setOnClickListener {
                hinglish = !hinglish
                text = if (hinglish) "LANGUAGE: HINGLISH" else "LANGUAGE: ENGLISH"
                speak(if (hinglish) "Hinglish mode on, boss." else "English mode on, boss.")
            }
        }
        endpointInput = EditText(this).apply {
            hint = "Paste your secure Worker URL here"
            setHintTextColor(Color.GRAY)
            setTextColor(Color.WHITE)
            textSize = 13f
            isSingleLine = true
            setPadding(12, 8, 12, 8)
            setBackground(rounded(Color.rgb(20, 32, 52)))
        }
        accessTokenInput = EditText(this).apply {
            hint = "Your private JARVIS access token"
            setHintTextColor(Color.GRAY)
            setTextColor(Color.WHITE)
            textSize = 13f
            isSingleLine = true
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
            setPadding(12, 8, 12, 8)
            setBackground(rounded(Color.rgb(20, 32, 52)))
        }
        val saveEndpoint = Button(this).apply {
            text = "SAVE AI CONNECTION"
            setOnClickListener {
                val value = endpointInput.text.toString().trim()
                val token = accessTokenInput.text.toString().trim()
                if (value.startsWith("https://") && token.length >= 20) {
                    getPreferences(MODE_PRIVATE).edit()
                        .putString("endpoint", value)
                        .putString("access_token", token)
                        .apply()
                    speak("Secure AI connection details saved.")
                } else speak("Enter a valid HTTPS Worker URL and access token.")
            }
        }
        val saved = getPreferences(MODE_PRIVATE).getString("endpoint", "") ?: ""
        val savedToken = getPreferences(MODE_PRIVATE).getString("access_token", "") ?: ""
        endpointInput.setText(saved)
        accessTokenInput.setText(savedToken)

        root.addView(title)
        root.addView(sub)
        root.addView(orb)
        root.addView(status)
        root.addView(transcript)
        root.addView(reply)
        root.addView(mic, LinearLayout.LayoutParams(-1, 58).apply { topMargin = 10; bottomMargin = 8 })
        root.addView(languageButton)
        val help = TextView(this).apply {
            text = "AI setup: deploy the included Cloudflare Worker, then paste its HTTPS URL below."
            textSize = 11f
            gravity = Gravity.CENTER
            setTextColor(Color.LTGRAY)
            setPadding(4, 16, 4, 8)
        }
        root.addView(help)
        root.addView(endpointInput, LinearLayout.LayoutParams(-1, 48))
        root.addView(accessTokenInput, LinearLayout.LayoutParams(-1, 48).apply { topMargin = 8 })
        root.addView(saveEndpoint)
        setContentView(root)
    }

    private fun rounded(color: Int): GradientDrawable =
        GradientDrawable().apply { setColor(color); cornerRadius = 32f }

    override fun onInit(result: Int) {
        if (result == TextToSpeech.SUCCESS) {
            tts.language = Locale("en", "IN")
            tts.setSpeechRate(1.0f)
        }
    }

    private fun startListening() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            speak("Speech recognition is unavailable on this device.")
            return
        }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 44)
            return
        }
        recognizer?.destroy()
        recognizer = SpeechRecognizer.createSpeechRecognizer(this)
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-IN")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "en-IN")
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
        }
        recognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                status.text = "● LISTENING..."
                mic.text = "LISTENING..."
            }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { status.text = "● THINKING..." }
            override fun onError(error: Int) {
                status.text = "● SYSTEM READY"
                mic.text = "🎙  TAP TO SPEAK"
                reply.text = "I couldn't hear that clearly. Please try again."
            }
            override fun onResults(results: Bundle?) {
                val phrase = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                status.text = "● SYSTEM READY"
                mic.text = "🎙  TAP TO SPEAK"
                if (phrase.isNotBlank()) {
                    transcript.text = "You: $phrase"
                    handleCommand(phrase)
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        recognizer?.startListening(intent)
    }

    private fun handleCommand(raw: String) {
        val q = raw.lowercase(Locale.ROOT).trim()
        when {
            q.contains("what time") || q == "time" || q.contains("current time") ->
                speak("The time is " + SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date()))
            q.contains("today's date") || q == "date" || q.contains("what date") ->
                speak("Today is " + SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault()).format(Date()))
            q.contains("your name") || q.contains("who are you") ->
                speak("I am JARVIS, your personal AI assistant.")
            q.contains("open youtube") -> openUrl("https://www.youtube.com")
            q.contains("open google") || q.contains("search google") -> openUrl("https://www.google.com")
            q.contains("open maps") -> openUrl("https://maps.google.com")
            q == "hello" || q == "hi" || q.contains("hey jarvis") ->
                speak(if (hinglish) "Hello boss! Bataiye, kya help chahiye?" else "Hello boss. How can I help?")
            q.contains("thank you") || q == "thanks" -> speak("You're welcome, boss.")
            q == "stop speaking" -> { tts.stop(); reply.text = "Speech stopped." }
            else -> askAi(raw)
        }
    }

    private fun askAi(question: String) {
        val endpoint = getPreferences(MODE_PRIVATE).getString("endpoint", "").orEmpty()
        val accessToken = getPreferences(MODE_PRIVATE).getString("access_token", "").orEmpty()
        if (endpoint.isBlank() || accessToken.isBlank()) {
            speak("AI is not connected yet. Deploy the included secure backend and save its HTTPS address.")
            return
        }
        status.text = "● CONNECTING TO GEMINI..."
        mic.isEnabled = false
        executor.execute {
            try {
                val url = URL(endpoint)
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 15000
                    readTimeout = 30000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json")
                    setRequestProperty("Authorization", "Bearer $accessToken")
                }
                val body = JSONObject().put("message", question)
                    .put("language", if (hinglish) "Hinglish" else "English")
                    .put("style", "short and direct").toString()
                conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                val stream = if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream
                val response = stream.bufferedReader().use { it.readText() }
                conn.disconnect()
                val json = JSONObject(response)
                if (!json.has("reply")) throw Exception(json.optString("error", "AI request failed"))
                val answerText = json.getString("reply")
                runOnUiThread { speak(answerText) }
            } catch (e: Exception) {
                runOnUiThread { speak("Sorry boss, I could not reach the AI service. Check your internet and backend URL.") }
            } finally {
                runOnUiThread {
                    status.text = "● SYSTEM READY"
                    mic.isEnabled = true
                    mic.text = "🎙  TAP TO SPEAK"
                }
            }
        }
    }

    private fun openUrl(value: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(value)))
            speak("Opening now, boss.")
        } catch (_: Exception) { speak("I could not open that app or website.") }
    }

    private fun speak(message: String) {
        reply.text = message
        tts.speak(message, TextToSpeech.QUEUE_FLUSH, null, "JARVIS_REPLY")
    }

    override fun onDestroy() {
        recognizer?.destroy()
        tts.stop()
        tts.shutdown()
        executor.shutdownNow()
        super.onDestroy()
    }
}
