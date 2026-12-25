Showing lines 1-97 of 97
1: package com.jarvis.assistant.audio
2: 
3: import android.content.Context
4: import android.speech.tts.TextToSpeech
5: import android.speech.tts.UtteranceProgressListener
6: import kotlinx.coroutines.flow.MutableStateFlow
7: import kotlinx.coroutines.flow.StateFlow
8: import kotlinx.coroutines.flow.asStateFlow
9: import java.util.Locale
10: import java.util.UUID
11: 
12: class TtsManager(context: Context) : TextToSpeech.OnInitListener {
13: 
14:     private var tts: TextToSpeech? = TextToSpeech(context.applicationContext, this)
15:     private var ready = false
16: 
17:     private val _isSpeaking = MutableStateFlow(false)
18:     val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()
19: 
20:     var onDone: (() -> Unit)? = null
21: 
22:     override fun onInit(status: Int) {
23:         ready = status == TextToSpeech.SUCCESS
24:         if (!ready) return
25:         tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
26:             override fun onStart(utteranceId: String?) {
27:                 _isSpeaking.value = true
28:             }
29: 
30:             override fun onDone(utteranceId: String?) {
31:                 _isSpeaking.value = false
32:                 onDone?.invoke()
33:             }
34: 
35:             @Deprecated("Deprecated in Java")
36:             override fun onError(utteranceId: String?) {
37:                 _isSpeaking.value = false
38:                 onDone?.invoke()
39:             }
40:         })
41:     }
42: 
43:     fun speak(
44:         text: String,
45:         languageCode: String = "auto",
46:         speed: Float = 1.0f,
47:         pitch: Float = 1.0f,
48:         preferFemale: Boolean = true
49:     ) {
50:         if (!ready || text.isBlank()) return
51:         val clean = text
52:             .replace(Regex("""```[\s\S]*?```"""), " Code block omitted. ")
53:             .replace(Regex("""[*_`#>]"""), "")
54:             .trim()
55:         if (clean.isEmpty()) return
56: 
57:         val locale = when (languageCode) {
58:             "hi" -> Locale("hi", "IN")
59:             "gu" -> Locale("gu", "IN")
60:             "en" -> Locale("en", "IN")
61:             else -> detectLocale(clean)
62:         }
63:         tts?.language = locale
64:         tts?.setSpeechRate(speed.coerceIn(0.6f, 1.8f))
65:         tts?.setPitch(pitch.coerceIn(0.6f, 1.5f))
66: 
67:         if (preferFemale) {
68:             val femaleVoice = tts?.voices?.firstOrNull { v ->
69:                 v.locale.language == locale.language && !v.isNetworkConnectionRequired &&
70:                     (v.name.contains("female", true) || v.name.contains("f0", true) || v.name.contains("hia", true))
71:             }
72:             if (femaleVoice != null) tts?.voice = femaleVoice
73:         }
74: 
75:         tts?.speak(clean, TextToSpeech.QUEUE_FLUSH, null, UUID.randomUUID().toString())
76:     }
77: 
78:     fun stop() {
79:         runCatching { tts?.stop() }
80:         _isSpeaking.value = false
81:     }
82: 
83:     fun shutdown() {
84:         runCatching {
85:             tts?.stop()
86:             tts?.shutdown()
87:         }
88:         tts = null
89:         ready = false
90:     }
91: 
92:     private fun detectLocale(text: String): Locale {
93:         if (text.any { it in '\u0A80'..'\u0AFF' }) return Locale("gu", "IN")
94:         if (text.any { it in '\u0900'..'\u097F' }) return Locale("hi", "IN")
95:         return Locale("en", "IN")
96:     }
97: }
