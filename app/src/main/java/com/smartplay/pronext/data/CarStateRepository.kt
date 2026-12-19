package com.smartplay.pronext.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.carDataStore: DataStore<Preferences> by preferencesDataStore(name = "smartplay_car_store")

class CarStateRepository(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val snapshotKey = stringPreferencesKey("car_snapshot_json")
    private val profileKey = stringPreferencesKey("saved_sync_profile_json")

    private val _snapshot = MutableStateFlow(CarSnapshot())
    val snapshot: StateFlow<CarSnapshot> = _snapshot.asStateFlow()

    private val _profile = MutableStateFlow(SavedSyncProfile())
    val profile: StateFlow<SavedSyncProfile> = _profile.asStateFlow()

    init {
        scope.launch {
            val prefs = context.carDataStore.data.first()
            prefs[snapshotKey]?.let { raw ->
                runCatching { json.decodeFromString<CarSnapshot>(raw) }.getOrNull()?.let {
                    _snapshot.value = it
                }
            }
            prefs[profileKey]?.let { raw ->
                runCatching { json.decodeFromString<SavedSyncProfile>(raw) }.getOrNull()?.let {
                    _profile.value = it
                }
            }
        }
    }

    fun updateSnapshot(transform: (CarSnapshot) -> CarSnapshot) {
        val updated = transform(_snapshot.value)
        _snapshot.value = updated
        persistSnapshot(updated)
    }

    fun updateProfile(markDirty: Boolean = true, transform: (SavedSyncProfile) -> SavedSyncProfile) {
        val next = transform(_profile.value).let {
            if (markDirty) {
                it.copy(hasPendingLocalEdits = true, lastSavedLocallyAtMs = System.currentTimeMillis())
            } else {
                it
            }
        }
        _profile.value = next
        persistProfile(next)
    }

    fun markProfilePushed() {
        updateProfile(markDirty = false) { it.copy(hasPendingLocalEdits = false) }
    }

    fun captureCurrentCarToProfile() {
        val snap = _snapshot.value
        updateProfile(markDirty = false) { prev ->
            prev.copy(
                preferredVolume = snap.audio.volume,
                preferredSource = snap.audio.currentSource,
                preferredEqPreset = snap.audio.eqPreset,
                preferredBass = snap.audio.bass,
                preferredMid = snap.audio.mid,
                preferredTreble = snap.audio.treble,
                preferredAmbientEnabled = snap.ambientLight.enabled,
                preferredAmbientBrightness = snap.ambientLight.brightness,
                preferredAmbientColor = snap.ambientLight.color,
                hasPendingLocalEdits = false,
                lastSavedLocallyAtMs = System.currentTimeMillis()
            )
        }
    }

    fun clearSavedData() {
        _snapshot.value = CarSnapshot()
        _profile.value = SavedSyncProfile()
        scope.launch {
            context.carDataStore.edit { it.clear() }
        }
    }

    suspend fun readRawDataStoreDump(): Map<String, String> {
        val prefs = context.carDataStore.data.first()
        return prefs.asMap().entries.associate { (key, value) ->
            key.name to value.toString()
        }
    }

    private fun persistSnapshot(value: CarSnapshot) {
        scope.launch {
            val encoded = json.encodeToString(value)
            context.carDataStore.edit { prefs -> prefs[snapshotKey] = encoded }
        }
    }

    private fun persistProfile(value: SavedSyncProfile) {
        scope.launch {
            val encoded = json.encodeToString(value)
            context.carDataStore.edit { prefs -> prefs[profileKey] = encoded }
        }
    }
}
