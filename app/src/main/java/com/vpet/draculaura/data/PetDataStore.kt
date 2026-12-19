package com.vpet.draculaura.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

private val Context.petDataStore: DataStore<Preferences> by preferencesDataStore(name = "draculaura_vpet_prefs")

class PetDataStore(private val context: Context) {

    private object Keys {
        val STAGE = stringPreferencesKey("stage")
        val HUNGER = intPreferencesKey("hunger")
        val MOOD = intPreferencesKey("mood")
        val ENERGY = intPreferencesKey("energy")
        val EFFORT = intPreferencesKey("effort")
        val WEIGHT = intPreferencesKey("weight")
        val DISCIPLINE = intPreferencesKey("discipline")
        val AGE_DAYS = intPreferencesKey("age_days")
        val COINS = intPreferencesKey("coins")
        val CARE_MISTAKES = intPreferencesKey("care_mistakes")
        val CHALLENGE_WINS = intPreferencesKey("challenge_wins")
        val MOOD_CARE_POINTS = intPreferencesKey("mood_care_points")

        val IS_SICK = booleanPreferencesKey("is_sick")
        val IS_SUNBURNED = booleanPreferencesKey("is_sunburned")
        val IS_GARLIC = booleanPreferencesKey("is_garlic_allergic")
        val IS_FAINTED = booleanPreferencesKey("is_fainted")
        val IS_TANTRUM = booleanPreferencesKey("is_tantrum")
        val MED_DOSES = intPreferencesKey("med_doses_needed")
        val CONSECUTIVE_SWEETS = intPreferencesKey("consecutive_sweets")

        val LIGHTS_ON = booleanPreferencesKey("lights_on")
        val UMBRELLA_OPEN = booleanPreferencesKey("umbrella_open")
        val MESS_COUNT = intPreferencesKey("mess_count")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")

        val BIRTH_TS = longPreferencesKey("birth_timestamp")
        val STAGE_STARTED_AT = longPreferencesKey("stage_started_at")
        val LAST_SAVED_AT = longPreferencesKey("last_saved_at")
        val LAST_HUNGER_DECAY = longPreferencesKey("last_hunger_decay_at")
        val LAST_MOOD_DECAY = longPreferencesKey("last_mood_decay_at")
        val LAST_ENERGY_GAIN = longPreferencesKey("last_energy_gain_at")
        val LAST_MESS_AT = longPreferencesKey("last_mess_at")
        val SUN_EXPOSURE_MS = longPreferencesKey("sun_exposure_ms")
        val LIGHT_SLEEP_MS = longPreferencesKey("light_sleep_ms")
        val ALERT_REASON = stringPreferencesKey("alert_reason")
        val ALERT_STARTED_AT = longPreferencesKey("alert_started_at")
    }

    suspend fun load(): GameState {
        val now = System.currentTimeMillis()
        val prefs = context.petDataStore.data.first()
        if (!prefs.contains(Keys.LAST_SAVED_AT)) {
            return GameState(
                stage = PetStage.BASE,
                birthTimestamp = now,
                stageStartedAt = now,
                lastSavedAt = now,
                lastHungerDecayAt = now,
                lastMoodDecayAt = now,
                lastEnergyGainAt = now,
                lastMessAt = now
            )
        }
        val messCount = prefs[Keys.MESS_COUNT] ?: 0
        val messes = (0 until messCount).map { idx ->
            MessItem(
                id = now + idx,
                xFraction = 0.16f + ((idx * 0.21f) % 0.68f),
                yFraction = if (idx % 2 == 0) 0.72f else 0.80f
            )
        }
        val savedStage = PetStage.fromName(prefs[Keys.STAGE] ?: PetStage.BASE.name)
        val effectiveStage = if (GameState.EVOLUTION_ENABLED) savedStage else PetStage.BASE
        val savedAlert = runCatching {
            AlertReason.valueOf(prefs[Keys.ALERT_REASON] ?: AlertReason.NONE.name)
        }.getOrDefault(AlertReason.NONE)

        return GameState(
            stage = effectiveStage,
            hunger = (prefs[Keys.HUNGER] ?: 4).coerceIn(0, GameState.MAX_HUNGER),
            mood = (prefs[Keys.MOOD] ?: 3).coerceIn(0, GameState.MAX_MOOD),
            energy = (prefs[Keys.ENERGY] ?: 4).coerceIn(0, GameState.MAX_ENERGY),
            effort = prefs[Keys.EFFORT] ?: 0,
            weight = prefs[Keys.WEIGHT] ?: 20,
            discipline = prefs[Keys.DISCIPLINE] ?: 20,
            ageDays = prefs[Keys.AGE_DAYS] ?: 0,
            coins = prefs[Keys.COINS] ?: 25,
            careMistakes = prefs[Keys.CARE_MISTAKES] ?: 0,
            challengeWins = prefs[Keys.CHALLENGE_WINS] ?: 0,
            moodCarePoints = prefs[Keys.MOOD_CARE_POINTS] ?: 0,
            isSick = prefs[Keys.IS_SICK] ?: false,
            isSunburned = prefs[Keys.IS_SUNBURNED] ?: false,
            isGarlicAllergic = prefs[Keys.IS_GARLIC] ?: false,
            isFainted = prefs[Keys.IS_FAINTED] ?: false,
            isTantrum = prefs[Keys.IS_TANTRUM] ?: false,
            medDosesNeeded = prefs[Keys.MED_DOSES] ?: 0,
            consecutiveSweets = prefs[Keys.CONSECUTIVE_SWEETS] ?: 0,
            lightsOn = prefs[Keys.LIGHTS_ON] ?: true,
            umbrellaOpen = prefs[Keys.UMBRELLA_OPEN] ?: false,
            messes = messes,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            birthTimestamp = prefs[Keys.BIRTH_TS] ?: now,
            stageStartedAt = prefs[Keys.STAGE_STARTED_AT] ?: now,
            lastSavedAt = prefs[Keys.LAST_SAVED_AT] ?: now,
            lastHungerDecayAt = prefs[Keys.LAST_HUNGER_DECAY] ?: now,
            lastMoodDecayAt = prefs[Keys.LAST_MOOD_DECAY] ?: now,
            lastEnergyGainAt = prefs[Keys.LAST_ENERGY_GAIN] ?: now,
            lastMessAt = prefs[Keys.LAST_MESS_AT] ?: now,
            sunExposureMs = prefs[Keys.SUN_EXPOSURE_MS] ?: 0L,
            lightWhileSleepingMs = prefs[Keys.LIGHT_SLEEP_MS] ?: 0L,
            alertReason = savedAlert,
            alertStartedAt = prefs[Keys.ALERT_STARTED_AT]
        )
    }

    suspend fun save(state: GameState) {
        val now = System.currentTimeMillis()
        context.petDataStore.edit { prefs ->
            prefs[Keys.STAGE] = if (GameState.EVOLUTION_ENABLED) state.stage.name else PetStage.BASE.name
            prefs[Keys.HUNGER] = state.hunger
            prefs[Keys.MOOD] = state.mood
            prefs[Keys.ENERGY] = state.energy
            prefs[Keys.EFFORT] = state.effort
            prefs[Keys.WEIGHT] = state.weight
            prefs[Keys.DISCIPLINE] = state.discipline
            prefs[Keys.AGE_DAYS] = state.ageDays
            prefs[Keys.COINS] = state.coins
            prefs[Keys.CARE_MISTAKES] = state.careMistakes
            prefs[Keys.CHALLENGE_WINS] = state.challengeWins
            prefs[Keys.MOOD_CARE_POINTS] = state.moodCarePoints
            prefs[Keys.IS_SICK] = state.isSick
            prefs[Keys.IS_SUNBURNED] = state.isSunburned
            prefs[Keys.IS_GARLIC] = state.isGarlicAllergic
            prefs[Keys.IS_FAINTED] = state.isFainted
            prefs[Keys.IS_TANTRUM] = state.isTantrum
            prefs[Keys.MED_DOSES] = state.medDosesNeeded
            prefs[Keys.CONSECUTIVE_SWEETS] = state.consecutiveSweets
            prefs[Keys.LIGHTS_ON] = state.lightsOn
            prefs[Keys.UMBRELLA_OPEN] = state.umbrellaOpen
            prefs[Keys.MESS_COUNT] = state.messes.size
            prefs[Keys.SOUND_ENABLED] = state.soundEnabled
            prefs[Keys.BIRTH_TS] = state.birthTimestamp
            prefs[Keys.STAGE_STARTED_AT] = state.stageStartedAt
            prefs[Keys.LAST_SAVED_AT] = now
            prefs[Keys.LAST_HUNGER_DECAY] = state.lastHungerDecayAt
            prefs[Keys.LAST_MOOD_DECAY] = state.lastMoodDecayAt
            prefs[Keys.LAST_ENERGY_GAIN] = state.lastEnergyGainAt
            prefs[Keys.LAST_MESS_AT] = state.lastMessAt
            prefs[Keys.SUN_EXPOSURE_MS] = state.sunExposureMs
            prefs[Keys.LIGHT_SLEEP_MS] = state.lightWhileSleepingMs
            prefs[Keys.ALERT_REASON] = state.alertReason.name
            state.alertStartedAt?.let { prefs[Keys.ALERT_STARTED_AT] = it } ?: prefs.remove(Keys.ALERT_STARTED_AT)
        }
    }

    suspend fun clear() {
        context.petDataStore.edit { it.clear() }
    }
}
