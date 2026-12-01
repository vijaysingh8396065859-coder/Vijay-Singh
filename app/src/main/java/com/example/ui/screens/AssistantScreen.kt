package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.AppLang
import java.util.Locale

/**
 * v3.1: "Sahayak" — app samjhane wala sahayak (competitor ke "Poochho" ka
 * hamara jawab, lekin samjhane par focus).
 *
 * Sawal tap karo → jawab step-by-step dikhta hai AUR Android TextToSpeech
 * se Hindi me bolkar sunata hai। Mic button se bolkar bhi sawal chun sakte
 * ho (phone ki apni speech pehchan, koi internet/API nahi — system speech
 * screen khulti hai, isliye koi extra permission bhi nahi chahiye)।
 * TTS na ho to sirf text jawab dikhta hai, app crash nahi hota।
 */
private data class SahayakQA(
    val questionHi: String,
    val questionEn: String,
    val stepsHi: List<String>,
    val stepsEn: List<String>,
    val keywords: List<String>
)

private val SAHAYAK_QA: List<SahayakQA> = listOf(
    SahayakQA(
        questionHi = "Doodh entry kaise karein?",
        questionEn = "How do I enter milk collection?",
        stepsHi = listOf(
            "Home par 'Doodh Entry' wala card dabao — Collection screen khulegi",
            "Ghar (supplier) ke saamne Sample नंबर aur लीटर bharo",
            "Save dabao — entry lag gayi"
        ),
        stepsEn = listOf(
            "Tap the 'Milk Entry' card on Home — the Collection screen opens",
            "Against the supplier, fill the Sample number and litres",
            "Tap Save — the entry is recorded"
        ),
        keywords = listOf("entry", "doodh", "दूध", "collect", "collection", "bharo")
    ),
    SahayakQA(
        questionHi = "Line Mode (Route) kya hai?",
        questionEn = "What is Line Mode (Route)?",
        stepsHi = listOf(
            "Line Mode me ek ghar ki entry save hote hi agla ghar khud khul jata hai",
            "Collection screen par 'Route शुरू करो' dabao",
            "Har ghar par sirf Sample नंबर aur लीटर bharo, Save dabate jao — naam dhundhna nahi padta"
        ),
        stepsEn = listOf(
            "In Line Mode, saving one house automatically opens the next house",
            "Tap 'Start Route' on the Collection screen",
            "At each house fill only the Sample number and litres, keep tapping Save — no searching for names"
        ),
        keywords = listOf("line", "route", "लाइन", "रूट", "agla", "next")
    ),
    SahayakQA(
        questionHi = "FAT/SNF baad me kaise bharein?",
        questionEn = "How do I fill FAT/SNF later?",
        stepsHi = listOf(
            "Ghar par doodh lete samay FAT/SNF nahi bharna — sirf Sample नंबर aur लीटर",
            "Dairy par aakar Collection screen ke 'FAT/SNF Bharo' hisse me jao",
            "Har sample ke saamne machine ka FAT aur SNF bharo — rate aur rakam khud lag jayegi"
        ),
        stepsEn = listOf(
            "While collecting at homes, do not fill FAT/SNF — only Sample number and litres",
            "Back at the dairy, open the 'Fill FAT/SNF' section on the Collection screen",
            "Fill the machine FAT and SNF against each sample — rate and amount apply automatically"
        ),
        keywords = listOf("fat", "snf", "एफएटी", "baad", "machine", "मशीन")
    ),
    SahayakQA(
        questionHi = "Rate chart kaise lagayein / import karein?",
        questionEn = "How do I set or import the rate chart?",
        stepsHi = listOf(
            "Home par 'Rate Chart' card dabao",
            "Nayi list aayi ho to 'PDF Import' se file chuno — chart turant app ke andar lag jata hai, koi wait nahi",
            "Koi ek rate badalna ho to use tap karke naya rate bhar do"
        ),
        stepsEn = listOf(
            "Tap the 'Rate Chart' card on Home",
            "For a new list, choose the file with 'PDF Import' — the chart applies instantly inside the app, no waiting",
            "To change a single rate, tap it and type the new rate"
        ),
        keywords = listOf("rate", "chart", "रेट", "चार्ट", "import", "pdf", "list")
    ),
    SahayakQA(
        questionHi = "10-din ka hisaab kaise dekhein?",
        questionEn = "How do I see the 10-day hisaab?",
        stepsHi = listOf(
            "Home par 'Samaan / Hisaab' card dabao — Supplier Hisaab khulega",
            "Hisaab khud 10-10 din ke hisse me banta hai: 1–10, 11–20, 21–mahine ke aakhir",
            "Har supplier ka kul doodh, samaan, advance aur bakaya ek saath dikhta hai"
        ),
        stepsEn = listOf(
            "Tap the 'Goods / Hisaab' card on Home — Supplier Hisaab opens",
            "The hisaab is made automatically in 10-day cycles: 1–10, 11–20, 21–month end",
            "Each supplier's total milk, goods, advance and balance show together"
        ),
        keywords = listOf("hisaab", "हिसाब", "10", "das din", "cycle", "bakaya", "बकाया")
    ),
    SahayakQA(
        questionHi = "Samaan ya advance kaise jodein?",
        questionEn = "How do I add goods or advance?",
        stepsHi = listOf(
            "Supplier Hisaab kholo aur supplier chuno, ya Collection me ghar par entry ke samay hi jodo",
            "Khal/chara diya ho to samaan ki entry banao — बोरी ke rate se ya किलो se",
            "Paise pehle diye hon to Advance entry banao (Cash ya UPI) — rakam hisaab me khud kat jayegi"
        ),
        stepsEn = listOf(
            "Open Supplier Hisaab and pick the supplier, or add it during collection at the house itself",
            "For feed given, make a goods entry — by sack rate or by kilo",
            "For money given early, make an Advance entry (Cash or UPI) — it deducts automatically in the hisaab"
        ),
        keywords = listOf("samaan", "सामान", "khal", "खल", "advance", "एडवांस", "chara")
    ),
    SahayakQA(
        questionHi = "Customer ko kilo me doodh kaise dein?",
        questionEn = "How do I sell milk to a customer in kilos?",
        stepsHi = listOf(
            "Graahak wala hissa suppliers se bilkul alag hai — wahan doodh किलो me jata hai, लीटर me nahi",
            "Pehle graahak jodo aur uska rate ₹ per kilo rakho",
            "Roz Aaj wali screen se graahak ke naam par kilo bhar kar entry kar do — hisaab kilo se hi banta hai"
        ),
        stepsEn = listOf(
            "The Customer section is fully separate from suppliers — milk there goes in kilos, not litres",
            "First add the customer and set their rate in ₹ per kilo",
            "Each day, enter the kilos against the customer's name from the Today screen — the account is kept in kilos"
        ),
        keywords = listOf("customer", "graahak", "ग्राहक", "kilo", "किलो", "bech", "sale", "bikri")
    ),
    SahayakQA(
        questionHi = "Hisaab sheet WhatsApp par kaise bhejein?",
        questionEn = "How do I send the hisaab sheet on WhatsApp?",
        stepsHi = listOf(
            "Supplier Hisaab me supplier ka hisaab kholo",
            "Sheet wala button dabao — hisaab ki saaf photo (sheet) taiyaar ho jayegi",
            "WhatsApp par supplier ko bhej do — Send tum khud dabaoge, taaki galat jagah na jaye"
        ),
        stepsEn = listOf(
            "Open the supplier's hisaab in Supplier Hisaab",
            "Tap the sheet button — a clean photo of the hisaab sheet is prepared",
            "Send it to the supplier on WhatsApp — you tap Send yourself, so it never goes to the wrong place"
        ),
        keywords = listOf("whatsapp", "व्हाट्सएप", "sheet", "शीट", "bhej", "photo", "फोटो")
    ),
    SahayakQA(
        questionHi = "Bill aur payment kaise jodein?",
        questionEn = "How do I add a bill payment?",
        stepsHi = listOf(
            "Neeche 'Payment' dabao ya graahak ke khaate me jao",
            "'+ Payment' dabakar rakam aur tareeka (Cash / UPI / Bank) bharo",
            "Bill dekhna ho to Report (Bill) kholo — mahine ka poora bill share bhi kar sakte ho"
        ),
        stepsEn = listOf(
            "Tap 'Payment' below, or open the customer's account",
            "Tap '+ Payment' and fill the amount and mode (Cash / UPI / Bank)",
            "For the bill, open Reports (Bill) — you can share the full monthly bill too"
        ),
        keywords = listOf("bill", "बिल", "payment", "पेमेंट", "paise", "पैसे", "jama")
    ),
    SahayakQA(
        questionHi = "Data ka backup kaise lein? Data safe hai na?",
        questionEn = "How do I back up? Is my data safe?",
        stepsHi = listOf(
            "Tumhara saara data tumhare Google account ke saath cloud me apne aap save hota hai",
            "Phone badlo ya app dobara lagao — usi Google account se login karte hi data wapas aa jayega",
            "Dashboard ke backup card se poora data file (CSV) ke roop me bhi nikaal sakte ho"
        ),
        stepsEn = listOf(
            "All your data saves automatically to the cloud with your Google account",
            "Change phones or reinstall — sign in with the same Google account and the data comes back",
            "You can also export the full data as a file (CSV) from the backup card on the Dashboard"
        ),
        keywords = listOf("backup", "बैकअप", "data", "डेटा", "safe", "save", "cloud")
    ),
    SahayakQA(
        questionHi = "App ki bhasha (Hindi/English) kaise badlein?",
        questionEn = "How do I change the app language?",
        stepsHi = listOf(
            "Home par 'Settings' card dabao",
            "Upar 'भाषा' wale hisse me हिंदी ya English chuno",
            "Choice save ho jati hai — app usi bhasha me chalega, dobara chunna nahi padta"
        ),
        stepsEn = listOf(
            "Tap the 'Settings' card on Home",
            "In the 'Language' section at the top, choose Hindi or English",
            "The choice is saved — the app keeps running in that language"
        ),
        keywords = listOf("bhasha", "भाषा", "language", "english", "हिंदी", "badal")
    ),
    SahayakQA(
        questionHi = "Naya supplier ya graahak kaise jodein?",
        questionEn = "How do I add a new supplier or customer?",
        stepsHi = listOf(
            "Naya graahak: Home par 'Naya Graahak' dabao — naam, number bharo; number phone ke contacts se bhi chun sakte ho",
            "Naya supplier: Collection screen me neeche supplier jodne ka form hai — naam, number, गाँव bharo",
            "Save karte hi bada 'Save ho gaya' popup aayega — matlab kaam pakka ho gaya"
        ),
        stepsEn = listOf(
            "New customer: tap 'New Customer' on Home — fill name and number; the number can also be picked from phone contacts",
            "New supplier: the add-supplier form is at the bottom of the Collection screen — fill name, number, village",
            "On saving, a big 'Saved' popup appears — that confirms it is done"
        ),
        keywords = listOf("naya", "नया", "jodo", "add", "supplier", "सप्लायर", "kaise jodein")
    )
)

/** Bolkar suna gaya text kis sawal se milta hai — simple keyword match. */
private fun matchQuestion(heard: String): Int? {
    val text = heard.lowercase()
    var bestIndex: Int? = null
    var bestScore = 0
    SAHAYAK_QA.forEachIndexed { index, qa ->
        var score = 0
        qa.keywords.forEach { kw -> if (text.contains(kw.lowercase())) score++ }
        // Sawal ke apne shabdon se bhi mila lo (bina chhote shabdon ke).
        (qa.questionHi + " " + qa.questionEn).lowercase()
            .split(" ", "?", "/")
            .filter { it.length > 3 }
            .forEach { word -> if (text.contains(word)) score++ }
        if (score > bestScore) {
            bestScore = score
            bestIndex = index
        }
    }
    return if (bestScore > 0) bestIndex else null
}

@Composable
fun AssistantScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val english = AppLang.isEnglish()

    var selectedIndex by remember { mutableStateOf<Int?>(null) }
    var speakingId by remember { mutableStateOf<String?>(null) }
    var heardText by remember { mutableStateOf("") }
    var noMatchMessage by remember { mutableStateOf("") }

    // --- TextToSpeech: lifecycle-safe, na ho to chup-chaap text-only ---
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    DisposableEffect(Unit) {
        var engine: TextToSpeech? = null
        engine = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val hindi = Locale("hi", "IN")
                val result = engine?.setLanguage(hindi)
                if (result == TextToSpeech.LANG_MISSING_DATA ||
                    result == TextToSpeech.LANG_NOT_SUPPORTED
                ) {
                    engine?.setLanguage(Locale.getDefault())
                }
                engine?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) = Unit
                    override fun onDone(utteranceId: String?) {
                        if (speakingId == utteranceId) speakingId = null
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        if (speakingId == utteranceId) speakingId = null
                    }
                })
            }
        }
        tts = engine
        onDispose {
            engine.stop()
            engine.shutdown()
            tts = null
        }
    }

    fun stopSpeaking() {
        runCatching { tts?.stop() }
        speakingId = null
    }

    fun speakAnswer(index: Int) {
        val qa = SAHAYAK_QA[index]
        val text = if (english) {
            qa.stepsEn.joinToString(". ")
        } else {
            qa.stepsHi.joinToString("। ")
        }
        val engine = tts ?: return
        val id = "sahayak_$index"
        val result = runCatching {
            engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, id)
        }.getOrDefault(TextToSpeech.ERROR)
        speakingId = if (result == TextToSpeech.SUCCESS) id else null
    }

    fun selectQuestion(index: Int) {
        selectedIndex = index
        noMatchMessage = ""
        speakAnswer(index)
    }

    // --- Mic: system speech screen (koi RECORD_AUDIO permission nahi chahiye) ---
    val recognitionAvailable = remember {
        runCatching { SpeechRecognizer.isRecognitionAvailable(context) }
            .getOrDefault(false)
    }
    val voiceLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val results = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val heard = results?.firstOrNull().orEmpty()
            if (heard.isNotBlank()) {
                heardText = heard
                val match = matchQuestion(heard)
                if (match != null) {
                    selectQuestion(match)
                } else {
                    noMatchMessage = AppLang.s(
                        "Ye sawal samajh nahi aaya — neeche diye sawalon me se tap kar do",
                        "I could not match that question — please tap one from the list below"
                    )
                }
            }
        }
    }

    fun launchVoice() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (english) "en-IN" else "hi-IN")
            putExtra(
                RecognizerIntent.EXTRA_PROMPT,
                AppLang.s("Apna sawal bolo…", "Speak your question…")
            )
        }
        runCatching { voiceLauncher.launch(intent) }.onFailure {
            noMatchMessage = AppLang.s(
                "Is phone par bolkar sawal chunna uplabdh nahi hai — neeche se tap kar do",
                "Voice questions are not available on this phone — please tap below"
            )
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "sah_header") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 8.dp)
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = AppLang.s("वापस", "Back")
                    )
                }
                Column {
                    Text(
                        text = "🗣️ " + AppLang.s("सहायक", "Sahayak"),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = AppLang.s(
                            "Sawal dabao — jawab dikhega bhi aur sunai bhi dega",
                            "Tap a question — see the answer and hear it too"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (recognitionAvailable) {
            item(key = "sah_mic") {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { launchVoice() },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Mic,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = AppLang.s(
                                    "  Mic dabakar sawal bolo",
                                    "  Tap the mic and speak your question"
                                )
                            )
                        }
                        if (heardText.isNotBlank()) {
                            Text(
                                text = AppLang.s("Tumne kaha: ", "You said: ") + heardText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (noMatchMessage.isNotBlank()) {
                            Text(
                                text = noMatchMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }

        if (speakingId != null) {
            item(key = "sah_stop") {
                OutlinedButton(
                    onClick = { stopSpeaking() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Stop,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(AppLang.s("  Bolna band karo", "  Stop speaking"))
                }
            }
        }

        itemsIndexed(SAHAYAK_QA, key = { index, _ -> "sah_q_$index" }) { index, qa ->
            val selected = selectedIndex == index
            Card(
                onClick = { selectQuestion(index) },
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (selected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surface
                    }
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (english) qa.questionEn else qa.questionHi,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    if (selected) {
                        val steps = if (english) qa.stepsEn else qa.stepsHi
                        steps.forEachIndexed { stepIndex, step ->
                            Text(
                                text = "${stepIndex + 1}. $step",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        OutlinedButton(onClick = { speakAnswer(index) }) {
                            Icon(
                                imageVector = Icons.Rounded.RecordVoiceOver,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(AppLang.s("  Dobara sunao", "  Hear it again"))
                        }
                    }
                }
            }
        }
    }
}
