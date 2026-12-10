package com.koshelek.app.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.time.LocalDate

class WalletRepository(
    filesDir: File,
    private val onDataChanged: ((AppData) -> Unit)? = null,
) {

    private val file = File(filesDir, "koshelek.json")
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val saveSignal = Channel<Unit>(Channel.CONFLATED)

    private val _state = MutableStateFlow<AppData?>(null)
    val state: StateFlow<AppData?> = _state.asStateFlow()

    init {
        scope.launch { saveLoop() }
        scope.launch { load() }
    }

    private suspend fun saveLoop() {
        for (ignored in saveSignal) {
            val snapshot = _state.value ?: continue
            runCatching {
                write(snapshot)
                onDataChanged?.invoke(snapshot)
            }
        }
    }

    private fun load() {
        val loaded = runCatching {
            if (file.exists()) json.decodeFromString<AppData>(file.readText()) else null
        }.getOrNull()

        var data = loaded ?: Defaults.seed()
        if (data.schema < 3) data = Defaults.migrateCategories(data)
        if (!data.seeded) data = data.copy(seeded = true)
        data = RecurringEngine.applyDue(data, LocalDate.now())

        _state.value = data
        runCatching { onDataChanged?.invoke(data) }
        saveSignal.trySend(Unit)
    }

    private fun write(data: AppData) {
        val text = json.encodeToString(data)
        val tmp = File(file.parentFile, "koshelek.json.tmp")
        tmp.writeText(text)
        if (!tmp.renameTo(file)) {
            file.writeText(text)
            tmp.delete()
        }
    }

    fun update(transform: (AppData) -> AppData) {
        _state.update { current -> if (current == null) current else transform(current) }
        saveSignal.trySend(Unit)
    }

    fun replaceAll(data: AppData) {
        _state.value = data
        saveSignal.trySend(Unit)
    }

    fun refreshRecurring() {
        update { RecurringEngine.applyDue(it, LocalDate.now()) }
    }
}
