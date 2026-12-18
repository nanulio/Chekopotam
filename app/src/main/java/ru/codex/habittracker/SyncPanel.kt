package ru.codex.habittracker

import android.app.job.*
import android.content.*
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import ru.codex.habittracker.data.BackupManager
import ru.codex.habittracker.reminders.ReminderScheduler
import ru.codex.habittracker.widget.TodayWidgetUpdater
import java.io.File
import java.time.LocalTime
import java.time.format.DateTimeFormatter

private val gate = Mutex()
private const val JOB = 47831
private fun Context.keyFile() = File(noBackupFilesDir, "pairing")
private fun Context.settings() = getSharedPreferences("pc-sync", Context.MODE_PRIVATE)
private fun Context.schedule() {
    val job = JobInfo.Builder(JOB, ComponentName(this, ExchangeJob::class.java))
        .setRequiredNetworkType(JobInfo.NETWORK_TYPE_UNMETERED)
        .setPeriodic(900000L).setPersisted(true).build()
    check(getSystemService(JobScheduler::class.java).schedule(job) == JobScheduler.RESULT_SUCCESS) { "Android не запустил фоновый обмен" }
}

private suspend fun Context.runExchange(address:String? = null, secret:String? = null) = gate.withLock {
    withContext(Dispatchers.IO) {
        val prefs = settings()
        val key = secret ?: keyFile().takeIf { it.exists() }?.readText() ?: return@withContext
        val host = address ?: prefs.getString("host", null) ?: return@withContext
        try {
            val count = BackupManager(this@runExchange).sync(host, key)
            if (secret != null) {
                schedule()
                keyFile().writeText(key)
            }
            val stamp = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))
            prefs.edit().putString("result","Обмен в $stamp · записей: $count").apply()
            TodayWidgetUpdater.updateFromDatabase(this@runExchange)
            ReminderScheduler.rescheduleFromDatabase(this@runExchange)
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) {
            android.util.Log.w("ChekopotamSync", e.javaClass.simpleName)
            val reason = if (e is IllegalStateException || e is IllegalArgumentException) e.message else if (e is java.io.IOException) "ПК недоступен. Проверь сеть и адрес." else "Ошибка автоматического обмена"
            prefs.edit().putString("result", reason ?: "Ошибка обмена").apply()
        }
    }
}

class ExchangeJob : JobService() {
    private var running: Job? = null
    override fun onStartJob(params: JobParameters): Boolean {
        running = CoroutineScope(Dispatchers.IO).launch {
            try { applicationContext.runExchange() } finally { if (isActive) jobFinished(params,false) }
        }
        return true
    }
    override fun onStopJob(params: JobParameters): Boolean { running?.cancel(); return false }
}

@Composable
internal fun AutoExchange() {
    val context = LocalContext.current.applicationContext
    val lifecycle = (androidx.activity.compose.LocalActivity.current as? MainActivity)?.lifecycle ?: return
    LaunchedEffect(lifecycle) {
        while (isActive) {
            if (lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED) && !gate.isLocked)
                context.runExchange()
            delay(20000)
        }
    }
}

@Composable
internal fun SyncPanel() {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    val prefs = remember { context.settings() }
    var paired by remember { mutableStateOf(context.keyFile().exists()) }
    var host by remember { mutableStateOf(prefs.getString("host","").orEmpty()) }
    var code by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf(prefs.getString("result","").orEmpty()) }
    DisposableEffect(prefs) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { p,k ->
            if(k=="result") status=p.getString(k,"").orEmpty()
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    Text("Синхронизация с ПК",style=MaterialTheme.typography.titleMedium)
    if (paired) Text("Автообмен включён · $host. В фоне частоту определяет Android.")
    else {
        Text("Включи обмен на ПК в той же сети Wi-Fi. После подключения данные будут обновляться автоматически.")
        OutlinedTextField(host,{host=it.trim()},Modifier.fillMaxWidth(),enabled=!busy,label={Text("IP-адрес ПК")},singleLine=true)
        OutlinedTextField(code,{code=it},Modifier.fillMaxWidth(),enabled=!busy,label={Text("Код подключения")},singleLine=true,visualTransformation=PasswordVisualTransformation())
    }
    OutlinedButton(enabled=!busy && (paired || host.isNotBlank() && code.isNotBlank()),onClick={
        busy=true
        scope.launch {
            try {
                if(paired) context.runExchange() else context.runExchange(host,code)
                paired=context.keyFile().exists()
                if(paired) code=""
            } finally {busy=false}
        }
    }) {Text(if(busy) "Обмен…" else if(paired) "Обновить сейчас" else "Подключить и синхронизировать")}
    if(paired) TextButton(enabled=!busy,onClick={
        scope.launch { gate.withLock {
            context.getSystemService(JobScheduler::class.java).cancel(JOB)
            context.keyFile().delete()
            prefs.edit().remove("result").apply()
            paired=false
        } }
    }) {Text("Отключить автообмен")}
    if(status.isNotBlank()) Text(status)
}
