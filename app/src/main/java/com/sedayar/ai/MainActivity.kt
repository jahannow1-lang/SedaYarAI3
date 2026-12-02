package com.sedayar.ai

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import java.util.Locale

private val Navy = Color(0xFF10152B)
private val Panel = Color(0xFF1B2340)
private val Purple = Color(0xFF8875FF)
private val Cyan = Color(0xFF54D6D0)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { SedaYarApp() }
    }
}

@Composable
fun SedaYarApp() {
    val context = LocalContext.current
    var transcript by remember { mutableStateOf("") }
    var listening by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("آماده برای تبدیل گفتار") }
    var selectedDialect by remember { mutableStateOf("فارسی افغانستان") }
    var recognizer by remember { mutableStateOf<SpeechRecognizer?>(null) }
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            status = "فایل انتخاب شد؛ برای تبدیل فایل، سرویس پردازش صوت باید پیکربندی شود."
            context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
    val saveText = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri != null) context.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use { it.write(transcript) }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) recognizer = startListening(context, selectedDialect, { transcript += it }, { status = it }, { listening = it })
        else status = "اجازه دسترسی به میکروفون داده نشد."
    }

    MaterialTheme(colorScheme = darkColorScheme(primary = Purple, background = Navy, surface = Panel)) {
        CompositionLocalProvider(LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Rtl) {
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Navy, Color(0xFF171D38))))) {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("صدایار AI", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            Text("تبدیل هوشمند صدا به متن", color = Color.LightGray, fontSize = 13.sp)
                        }
                        Box(Modifier.size(48.dp).background(Brush.linearGradient(listOf(Purple, Cyan)), CircleShape), contentAlignment = Alignment.Center) {
                            Text("AI", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 19.sp)
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("ضبط زنده", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                            Spacer(Modifier.height(8.dp))
                            Text(status, color = Cyan, fontSize = 13.sp, textAlign = TextAlign.Center)
                            Spacer(Modifier.height(18.dp))
                            Box(Modifier.size(92.dp).background(if (listening) Color(0xFF633D70) else Color(0xFF34305E), CircleShape).clickable {
                                if (listening) { recognizer?.stopListening(); listening = false; status = "ضبط متوقف شد" }
                                else if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                                    recognizer = startListening(context, selectedDialect, { transcript += it }, { status = it }, { listening = it })
                                } else permission.launch(Manifest.permission.RECORD_AUDIO)
                            }, contentAlignment = Alignment.Center) {
                                Text(if (listening) "■" else "🎙", fontSize = 34.sp, color = Color.White)
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(if (listening) "برای توقف ضربه بزنید" else "برای شروع صحبت ضربه بزنید", color = Color.LightGray, fontSize = 12.sp)
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    Text("زبان و لهجه", color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    var expanded by remember { mutableStateOf(false) }
                    Box {
                        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) { Text(selectedDialect + "  ▾") }
                        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                            listOf("فارسی افغانستان", "هزارگی", "کابلی", "دری شمالی", "فارسی ایران", "تشخیص خودکار").forEach { dialect ->
                                DropdownMenuItem(text = { Text(dialect) }, onClick = { selectedDialect = dialect; expanded = false })
                            }
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ActionTile("انتخاب فایل", "صوت / ویدیو", Modifier.weight(1f)) { filePicker.launch(arrayOf("audio/*", "video/*")) }
                        ActionTile("ذخیره متن", "TXT", Modifier.weight(1f)) { if (transcript.isNotBlank()) saveText.launch("SedaYar-Transcript.txt") else status = "هنوز متنی برای ذخیره وجود ندارد." }
                    }
                    Spacer(Modifier.height(18.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("متن تشخیص داده‌شده", color = Color.White, fontWeight = FontWeight.Bold)
                        TextButton(onClick = { transcript = "" }) { Text("پاک کردن") }
                    }
                    OutlinedTextField(value = transcript, onValueChange = { transcript = it }, modifier = Modifier.fillMaxWidth().heightIn(min = 170.dp), placeholder = { Text("متن گفتار در اینجا نمایش داده می‌شود…") }, colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = Purple, unfocusedBorderColor = Color(0xFF555D7C)))
                    Spacer(Modifier.height(20.dp))
                    Text("نسخه 1.0.0  •  سازنده: عبدالعلی رحیمی", color = Color.Gray, fontSize = 11.sp)
                    Text("برای تبدیل فایل‌های ذخیره‌شده و خروجی‌های PDF / Word، اتصال سرویس هوش مصنوعی باید تکمیل شود.", color = Color.Gray, fontSize = 10.sp, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

@Composable
private fun ActionTile(title: String, subtitle: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Card(modifier.clickable(onClick = onClick), colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.padding(16.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, color = Color.White, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = Cyan, fontSize = 11.sp)
        }
    }
}

private fun startListening(
    context: android.content.Context,
    dialect: String,
    onText: (String) -> Unit,
    onStatus: (String) -> Unit,
    onListening: (Boolean) -> Unit
): SpeechRecognizer? {
    if (!SpeechRecognizer.isRecognitionAvailable(context)) { onStatus("موتور تشخیص گفتار در این دستگاه موجود نیست."); return null }
    val sr = SpeechRecognizer.createSpeechRecognizer(context)
    val locale = when (dialect) { "فارسی ایران" -> "fa-IR"; else -> "fa-AF" }
    sr.setRecognitionListener(object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) { onStatus("در حال شنیدن…"); onListening(true) }
        override fun onBeginningOfSpeech() { }
        override fun onRmsChanged(rmsdB: Float) { }
        override fun onBufferReceived(buffer: ByteArray?) { }
        override fun onEndOfSpeech() { onListening(false) }
        override fun onError(error: Int) { onStatus("تشخیص متوقف شد (کد $error). دوباره تلاش کنید."); onListening(false); sr.destroy() }
        override fun onResults(results: Bundle?) {
            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            matches?.firstOrNull()?.let { onText(it + "\n") }
            onStatus("گفتار تبدیل شد."); onListening(false); sr.destroy()
        }
        override fun onPartialResults(partialResults: Bundle?) {
            partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.let { onStatus("در حال تشخیص: $it") }
        }
        override fun onEvent(eventType: Int, params: Bundle?) { }
    })
    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE, locale)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, locale)
        putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
    }
    sr.startListening(intent)
    return sr
}
