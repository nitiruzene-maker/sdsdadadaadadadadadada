package com.vpet.draculaura.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.vpet.draculaura.audio.RetroBeep
import com.vpet.draculaura.data.ActiveScreen
import com.vpet.draculaura.data.AlertReason
import com.vpet.draculaura.data.GameState
import com.vpet.draculaura.data.MealType
import com.vpet.draculaura.data.MenuIcon
import com.vpet.draculaura.data.MessItem
import com.vpet.draculaura.data.PetAnim
import com.vpet.draculaura.data.PetDataStore
import com.vpet.draculaura.data.PetStage
import com.vpet.draculaura.data.SweetType
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.random.Random

class VPetViewModel(application: Application) : AndroidViewModel(application) {
    private val dataStore = PetDataStore(application)

    private val _state = MutableStateFlow(GameState())
    val state: StateFlow<GameState> = _state.asStateFlow()

    private val _screen = MutableStateFlow(ActiveScreen.HOME)
    val screen: StateFlow<ActiveScreen> = _screen.asStateFlow()

    private val _selectedIcon = MutableStateFlow(MenuIcon.STATUS)
    val selectedIcon: StateFlow<MenuIcon> = _selectedIcon.asStateFlow()

    private val _frameIndex = MutableStateFlow(1)
    val frameIndex: StateFlow<Int> = _frameIndex.asStateFlow()

    private val _showDebug = MutableStateFlow(false)
    val showDebug: StateFlow<Boolean> = _showDebug.asStateFlow()

    private val _clockMs = MutableStateFlow(System.currentTimeMillis())
    val clockMs: StateFlow<Long> = _clockMs.asStateFlow()

    private var loadedFromDisk = false

    companion object {
        private const val MINUTE_MS = 60_000L
        private const val HOUR_MS = 60 * MINUTE_MS
        private const val DAY_MS = 24 * HOUR_MS

        private const val EGG_TO_BAT_MS = 2 * MINUTE_MS
        private const val BAT_TO_BASE_MS = 15 * MINUTE_MS
        private const val BASE_TO_ADULT_MS = 24 * HOUR_MS

        private const val HUNGER_DECAY_MS = 40 * MINUTE_MS
        private const val MOOD_DECAY_MS = 50 * MINUTE_MS
        private const val ENERGY_RECOVER_MS = 40 * MINUTE_MS
        private const val MESS_INTERVAL_MS = 90 * MINUTE_MS
        private const val SUN_BURN_THRESHOLD_MS = 35 * MINUTE_MS
        private const val LIGHT_SLEEP_THRESHOLD_MS = 25 * MINUTE_MS
        private const val CARE_TIMEOUT_MS = 20 * MINUTE_MS
    }

    init {
        viewModelScope.launch {
            syncFromDeviceClock()
            loadedFromDisk = true
        }
        // Loop de alternância dos 2 frames do sprite
        viewModelScope.launch {
            while (true) {
                delay(SpriteRegistry.FRAME_INTERVAL_MS)
                _frameIndex.value = if (_frameIndex.value == 1) 2 else 1
            }
        }
        // Loop de simulação ancorado ao relógio real do celular (1 segundo)
        viewModelScope.launch {
            while (true) {
                delay(1000L)
                _clockMs.value = System.currentTimeMillis()
                if (loadedFromDisk) {
                    tickOneSecond()
                }
            }
        }
    }

    /** Chamado ao abrir o app ou voltar do segundo plano (Lifecycle ON_RESUME). */
    fun onAppResume() {
        _clockMs.value = System.currentTimeMillis()
        if (!loadedFromDisk) return
        viewModelScope.launch {
            syncFromDeviceClock()
        }
    }

    /** Chamado ao minimizar ou fechar o app (Lifecycle ON_PAUSE / ON_STOP). */
    fun onAppPause() {
        if (!loadedFromDisk) return
        val snapshot = _state.value.copy(lastSavedAt = System.currentTimeMillis())
        _state.value = snapshot
        viewModelScope.launch {
            dataStore.save(snapshot)
        }
    }

    private suspend fun syncFromDeviceClock() {
        val now = System.currentTimeMillis()
        _clockMs.value = now
        val loaded = dataStore.load()
        val updated = applyOfflineElapsed(loaded, now)
        RetroBeep.enabled = updated.soundEnabled
        _state.value = updated
        dataStore.save(updated)
    }

    fun currentSpriteName(): String {
        val s = _state.value
        val f = _frameIndex.value
        return when (s.stage) {
            PetStage.EGG -> "egg_$f"
            PetStage.BAT -> "bat_$f"
            else -> {
                val prefix = if (GameState.EVOLUTION_ENABLED) s.stage.prefix else "drac"
                "${prefix}_${s.resolveCurrentAnim(_clockMs.value).key}_$f"
            }
        }
    }

    fun pressA() {
        RetroBeep.play(RetroBeep.Kind.NAV)
        val icons = MenuIcon.entries
        val next = (icons.indexOf(_selectedIcon.value) + 1) % icons.size
        _selectedIcon.value = icons[next]
    }

    fun pressB() {
        if (_screen.value == ActiveScreen.HOME) {
            activateIcon(_selectedIcon.value)
        }
    }

    fun pressC() {
        RetroBeep.play(RetroBeep.Kind.CANCEL)
        _screen.value = when (_screen.value) {
            ActiveScreen.MEAL_MENU, ActiveScreen.SWEET_MENU, ActiveScreen.GARLIC_CONFIRM -> ActiveScreen.FOOD_MENU
            ActiveScreen.MINIGAME_GUESS, ActiveScreen.MINIGAME_TIMING -> ActiveScreen.TRAIN_MENU
            ActiveScreen.CHALLENGE_MEMORY, ActiveScreen.CHALLENGE_RUNNER -> ActiveScreen.CHALLENGE_MENU
            else -> ActiveScreen.HOME
        }
    }

    fun selectAndActivate(icon: MenuIcon) {
        _selectedIcon.value = icon
        activateIcon(icon)
    }

    fun openSubScreen(target: ActiveScreen) {
        RetroBeep.play(RetroBeep.Kind.CONFIRM)
        _screen.value = target
    }

    fun openDebug() {
        RetroBeep.play(RetroBeep.Kind.ALERT)
        _showDebug.value = true
    }

    fun closeDebug() {
        _showDebug.value = false
    }

    fun activateIcon(icon: MenuIcon) {
        val now = System.currentTimeMillis()
        when (icon) {
            MenuIcon.STATUS -> {
                RetroBeep.play(RetroBeep.Kind.CONFIRM)
                _screen.value = ActiveScreen.STATUS
            }
            MenuIcon.FOOD -> {
                RetroBeep.play(RetroBeep.Kind.CONFIRM)
                _screen.value = ActiveScreen.FOOD_MENU
            }
            MenuIcon.TRAIN -> {
                RetroBeep.play(RetroBeep.Kind.CONFIRM)
                _screen.value = ActiveScreen.TRAIN_MENU
            }
            MenuIcon.BATTLE -> {
                val s = _state.value
                if (s.energy <= 0) {
                    RetroBeep.play(RetroBeep.Kind.ANGRY)
                    toast("Sem Energia! Descanse ou tome Ferro.")
                    return
                }
                RetroBeep.play(RetroBeep.Kind.CONFIRM)
                _screen.value = ActiveScreen.CHALLENGE_MENU
            }
            MenuIcon.CLEAN -> cleanMesses(now)
            MenuIcon.LIGHT -> toggleLightOrUmbrella(now)
            MenuIcon.MED -> useMedicine(now)
            MenuIcon.ALERT -> {
                RetroBeep.play(RetroBeep.Kind.ALERT)
                _screen.value = ActiveScreen.ALERT_TANTRUM
            }
        }
    }

    fun toggleSound() {
        updateAndSave {
            val next = !it.soundEnabled
            RetroBeep.enabled = next
            it.copy(soundEnabled = next)
        }
    }

    fun feedMeal(meal: MealType) {
        val now = System.currentTimeMillis()
        val s = _state.value
        if (s.isTantrum) {
            RetroBeep.play(RetroBeep.Kind.ANGRY)
            toast("Ela está de birra! Abra Atenção.")
            return
        }
        if (s.isFainted) {
            RetroBeep.play(RetroBeep.Kind.ANGRY)
            toast("Ela desmaiou! Use o Kit FPS 500.")
            return
        }
        if (s.coins < meal.price) {
            RetroBeep.play(RetroBeep.Kind.ANGRY)
            toast("Faltam ${meal.price - s.coins} moedas! Treine ou faça Desafios.")
            return
        }

        RetroBeep.play(RetroBeep.Kind.EAT)
        updateAndSave {
            refreshAlert(
                it.copy(
                    coins = it.coins - meal.price,
                    hunger = (it.hunger + meal.hungerGain).coerceIn(0, GameState.MAX_HUNGER),
                    mood = (it.mood + meal.moodGain).coerceIn(0, GameState.MAX_MOOD),
                    weight = (it.weight + meal.weightGain).coerceIn(10, 99),
                    energy = (it.energy + meal.energyGain).coerceIn(0, GameState.MAX_ENERGY),
                    consecutiveSweets = 0,
                    anim = PetAnim.EAT,
                    tempAnimUntil = now + 2200L,
                    tempProp = meal.spriteKey,
                    tempPropUntil = now + 2200L,
                    lastHungerDecayAt = now,
                    toastMessage = if (meal == MealType.FREE_SNACK) "Lanche simples! (+1 Fome)" else "${meal.labelPt}! (+${meal.hungerGain} Fome)",
                    toastUntil = now + 2400L
                ),
                now
            )
        }
        _screen.value = ActiveScreen.HOME
    }

    fun feedSweet(sweet: SweetType) {
        val now = System.currentTimeMillis()
        val s = _state.value
        if (s.isTantrum || s.isFainted) {
            RetroBeep.play(RetroBeep.Kind.ANGRY)
            toast(if (s.isFainted) "Use o Kit FPS 500 primeiro!" else "Birra! Não quer doce agora.")
            return
        }
        if (s.coins < sweet.price) {
            RetroBeep.play(RetroBeep.Kind.ANGRY)
            toast("Faltam ${sweet.price - s.coins} moedas! Treine ou faça Desafios.")
            return
        }
        val streak = s.consecutiveSweets + 1
        val stomachache = streak >= 3
        RetroBeep.play(if (stomachache) RetroBeep.Kind.SICK else RetroBeep.Kind.EAT)
        updateAndSave {
            refreshAlert(
                it.copy(
                    coins = it.coins - sweet.price,
                    mood = (it.mood + sweet.moodGain).coerceIn(0, GameState.MAX_MOOD),
                    moodCarePoints = it.moodCarePoints + 1,
                    weight = (it.weight + sweet.weightGain).coerceIn(10, 99),
                    consecutiveSweets = if (stomachache) 0 else streak,
                    isSick = it.isSick || stomachache,
                    medDosesNeeded = if (stomachache) maxOf(it.medDosesNeeded, 1) else it.medDosesNeeded,
                    anim = if (stomachache) PetAnim.SICK else PetAnim.EAT,
                    tempAnimUntil = now + 2400L,
                    tempProp = if (stomachache) "prop_sick_mark" else sweet.spriteKey,
                    tempPropUntil = now + 2200L,
                    lastMoodDecayAt = now,
                    toastMessage = if (stomachache) "Doces demais! Dor de barriga!" else "${sweet.labelPt}! (+${sweet.moodGain} Humor)",
                    toastUntil = now + 2800L
                ),
                now
            )
        }
        _screen.value = ActiveScreen.HOME
    }

    fun feedGarlic() {
        val now = System.currentTimeMillis()
        RetroBeep.play(RetroBeep.Kind.SICK)
        updateAndSave {
            refreshAlert(
                it.copy(
                    mood = (it.mood - 2).coerceIn(0, GameState.MAX_MOOD),
                    isGarlicAllergic = true,
                    isFainted = true,
                    medDosesNeeded = 2,
                    anim = PetAnim.SICK,
                    tempAnimUntil = now + 3000L,
                    tempProp = "prop_garlic",
                    tempPropUntil = now + 2500L,
                    toastMessage = "Alergia a alho! Ela desmaiou!",
                    toastUntil = now + 3500L
                ),
                now
            )
        }
        _screen.value = ActiveScreen.HOME
    }

    private fun cleanMesses(now: Long) {
        val count = _state.value.messes.size
        if (count == 0) {
            RetroBeep.play(RetroBeep.Kind.NAV)
            toast("Tudo limpinho e brilhante!")
            return
        }
        val reward = count * 2
        RetroBeep.play(RetroBeep.Kind.CLEAN)
        updateAndSave {
            refreshAlert(
                it.copy(
                    messes = emptyList(),
                    mood = (it.mood + 1).coerceIn(0, GameState.MAX_MOOD),
                    coins = it.coins + reward,
                    anim = PetAnim.HAPPY,
                    tempAnimUntil = now + 1800L,
                    toastMessage = "$count bagunça(s) limpa(s)! +$reward moedas",
                    toastUntil = now + 2400L
                ),
                now
            )
        }
    }

    private fun toggleLightOrUmbrella(now: Long) {
        val s = _state.value
        val night = s.isNightEffective(now)
        if (night) {
            val nextLight = !s.lightsOn
            RetroBeep.play(if (nextLight) RetroBeep.Kind.CONFIRM else RetroBeep.Kind.SLEEP)
            updateAndSave {
                refreshAlert(
                    it.copy(
                        lightsOn = nextLight,
                        isSleeping = !nextLight && !it.hasAnyAilment,
                        lightWhileSleepingMs = 0L,
                        toastMessage = if (nextLight) "Luz acesa!" else "Boa noite... Zzz",
                        toastUntil = now + 2200L
                    ),
                    now
                )
            }
        } else {
            val nextUmbrella = !s.umbrellaOpen
            RetroBeep.play(RetroBeep.Kind.CONFIRM)
            updateAndSave {
                refreshAlert(
                    it.copy(
                        umbrellaOpen = nextUmbrella,
                        sunExposureMs = if (nextUmbrella) 0L else it.sunExposureMs,
                        tempProp = if (nextUmbrella) "prop_umbrella" else null,
                        tempPropUntil = if (nextUmbrella) now + 2000L else 0L,
                        toastMessage = if (nextUmbrella) "Guarda-chuva rosa aberto!" else "Cuidado com o sol!",
                        toastUntil = now + 2200L
                    ),
                    now
                )
            }
        }
    }

    private fun useMedicine(now: Long) {
        val s = _state.value
        if (!s.hasAnyAilment) {
            RetroBeep.play(RetroBeep.Kind.NAV)
            toast("Ela está saudável! FPS 500 guardado.")
            return
        }
        val remaining = s.medDosesNeeded.coerceAtLeast(1) - 1
        RetroBeep.play(if (remaining == 0) RetroBeep.Kind.HEAL else RetroBeep.Kind.CONFIRM)
        updateAndSave {
            if (remaining > 0) {
                refreshAlert(
                    it.copy(
                        medDosesNeeded = remaining,
                        tempProp = "prop_sunscreen",
                        tempPropUntil = now + 1800L,
                        toastMessage = "1ª dose aplicada! Falta 1.",
                        toastUntil = now + 2600L
                    ),
                    now
                )
            } else {
                refreshAlert(
                    it.copy(
                        isSick = false,
                        isSunburned = false,
                        isGarlicAllergic = false,
                        isFainted = false,
                        medDosesNeeded = 0,
                        sunExposureMs = 0L,
                        mood = (it.mood + 1).coerceIn(0, GameState.MAX_MOOD),
                        anim = PetAnim.HAPPY,
                        tempAnimUntil = now + 2400L,
                        tempProp = "prop_sunscreen",
                        tempPropUntil = now + 2200L,
                        toastMessage = "Totalmente curada!",
                        toastUntil = now + 2600L
                    ),
                    now
                )
            }
        }
    }

    fun resolveTantrum(cuddle: Boolean) {
        val now = System.currentTimeMillis()
        RetroBeep.play(RetroBeep.Kind.HAPPY)
        updateAndSave {
            refreshAlert(
                it.copy(
                    isTantrum = false,
                    mood = (it.mood + if (cuddle) 2 else 1).coerceIn(0, GameState.MAX_MOOD),
                    moodCarePoints = it.moodCarePoints + if (cuddle) 2 else 0,
                    discipline = (it.discipline + if (cuddle) 8 else 20).coerceIn(0, 100),
                    effort = (it.effort + if (cuddle) 2 else 5).coerceIn(0, 100),
                    anim = PetAnim.HAPPY,
                    tempAnimUntil = now + 2200L,
                    toastMessage = if (cuddle) "Acolhida com carinho!" else "Bronca fofa! +Disciplina",
                    toastUntil = now + 2400L
                ),
                now
            )
        }
        _screen.value = ActiveScreen.HOME
    }

    fun petDraculaura() {
        val now = System.currentTimeMillis()
        RetroBeep.play(RetroBeep.Kind.HAPPY)
        updateAndSave {
            it.copy(
                moodCarePoints = it.moodCarePoints + 1,
                anim = PetAnim.HAPPY,
                tempAnimUntil = now + 1500L
            )
        }
    }

    fun tapCountFabulous() {
        if (!_state.value.countBatVisible) return
        val now = System.currentTimeMillis()
        RetroBeep.play(RetroBeep.Kind.COUNT_BAT)
        updateAndSave {
            refreshAlert(
                it.copy(
                    countBatVisible = false,
                    mood = (it.mood + 1).coerceIn(0, GameState.MAX_MOOD),
                    coins = it.coins + 5,
                    moodCarePoints = it.moodCarePoints + 1,
                    anim = PetAnim.HAPPY,
                    tempAnimUntil = now + 1800L,
                    toastMessage = "Count Fabulous! +1 Humor · +5 moedas",
                    toastUntil = now + 2400L
                ),
                now
            )
        }
    }

    fun finishGuessGame(hits: Int) {
        val now = System.currentTimeMillis()
        val moodGain = if (hits >= 4) 2 else if (hits >= 2) 1 else 0
        val coins = hits * 3 + 2
        updateAndSave {
            refreshAlert(
                it.copy(
                    mood = (it.mood + moodGain).coerceIn(0, GameState.MAX_MOOD),
                    coins = it.coins + coins,
                    effort = (it.effort + hits * 2).coerceIn(0, 100),
                    weight = (it.weight - (hits + 1) / 2).coerceIn(10, 99),
                    anim = if (hits >= 3) PetAnim.HAPPY else PetAnim.IDLE,
                    tempAnimUntil = now + 2200L,
                    toastMessage = "Acertou $hits/5! +$coins moedas",
                    toastUntil = now + 2800L
                ),
                now
            )
        }
        _screen.value = ActiveScreen.HOME
    }

    fun finishTimingGame(hits: Int) {
        val now = System.currentTimeMillis()
        val effortGain = hits * 8 + 4
        val coins = hits * 5 + 3
        updateAndSave {
            refreshAlert(
                it.copy(
                    energy = (it.energy + if (hits >= 2) 1 else 0).coerceIn(0, GameState.MAX_ENERGY),
                    coins = it.coins + coins,
                    effort = (it.effort + effortGain).coerceIn(0, 100),
                    weight = (it.weight - maxOf(1, hits)).coerceIn(10, 99),
                    anim = if (hits >= 2) PetAnim.HAPPY else PetAnim.IDLE,
                    tempAnimUntil = now + 2200L,
                    toastMessage = "Timing $hits/3! +$coins moedas",
                    toastUntil = now + 2800L
                ),
                now
            )
        }
        _screen.value = ActiveScreen.HOME
    }

    fun finishMemoryChallenge(won: Boolean, errorsUsed: Int, coinBonusFound: Boolean) {
        val now = System.currentTimeMillis()
        val bonus = if (coinBonusFound) 5 else 0
        val coins = if (won) 24 + maxOf(0, 6 - errorsUsed) * 2 + bonus else 6 + bonus
        RetroBeep.play(if (won) RetroBeep.Kind.WIN else RetroBeep.Kind.LOSE)
        updateAndSave {
            val updated = it.copy(
                energy = (it.energy - 1).coerceIn(0, GameState.MAX_ENERGY),
                coins = it.coins + coins,
                mood = (it.mood + if (won) 1 else 0).coerceIn(0, GameState.MAX_MOOD),
                effort = (it.effort + if (won) 10 else 3).coerceIn(0, 100),
                weight = (it.weight - 1).coerceIn(10, 99),
                challengeWins = it.challengeWins + if (won) 1 else 0,
                anim = if (won) PetAnim.HAPPY else PetAnim.ANGRY,
                tempAnimUntil = now + 2400L,
                toastMessage = if (won) "Memória vencida! +$coins moedas" else "Fim das tentativas! +$coins moedas",
                toastUntil = now + 3000L
            )
            refreshAlert(evaluateEvolution(updated, now), now)
        }
        _screen.value = ActiveScreen.HOME
    }

    fun finishRunnerChallenge(won: Boolean, holesCleared: Int, coinsCollected: Int) {
        val now = System.currentTimeMillis()
        val coins = if (won) 32 + coinsCollected else maxOf(4, holesCleared * 2) + coinsCollected
        RetroBeep.play(if (won) RetroBeep.Kind.WIN else RetroBeep.Kind.LOSE)
        updateAndSave {
            val updated = it.copy(
                energy = (it.energy - 1).coerceIn(0, GameState.MAX_ENERGY),
                coins = it.coins + coins,
                mood = (it.mood + if (won) 2 else 0).coerceIn(0, GameState.MAX_MOOD),
                effort = (it.effort + if (won) 14 else 4).coerceIn(0, 100),
                weight = (it.weight - if (won) 2 else 1).coerceIn(10, 99),
                challengeWins = it.challengeWins + if (won) 1 else 0,
                anim = if (won) PetAnim.HAPPY else PetAnim.ANGRY,
                tempAnimUntil = now + 2400L,
                toastMessage = if (won) "Chegada! +$coins moedas" else "Caiu no buraco ($holesCleared/10)! +$coins moedas",
                toastUntil = now + 3000L
            )
            refreshAlert(evaluateEvolution(updated, now), now)
        }
        _screen.value = ActiveScreen.HOME
    }

    // DEBUG ACTIONS (toque longo de 2s no ícone Status)
    fun debugForceAnim(anim: PetAnim?) = updateAndSave { it.copy(forcedAnim = anim) }
    fun debugAddCoins() = updateAndSave { it.copy(coins = it.coins + 50, toastMessage = "+50 moedas!", toastUntil = System.currentTimeMillis() + 1800L) }
    fun debugAdvanceMs(ms: Long) {
        val now = System.currentTimeMillis()
        updateAndSave {
            val shifted = it.copy(
                birthTimestamp = it.birthTimestamp - ms,
                stageStartedAt = it.stageStartedAt - ms,
                lastSavedAt = now - ms,
                lastHungerDecayAt = it.lastHungerDecayAt - ms,
                lastMoodDecayAt = it.lastMoodDecayAt - ms,
                lastEnergyGainAt = it.lastEnergyGainAt - ms,
                lastMessAt = it.lastMessAt - ms
            )
            applyOfflineElapsed(shifted, now)
        }
    }
    fun debugSpawnMess() = updateAndSave {
        val now = System.currentTimeMillis()
        val list = it.messes + MessItem(now, 0.16f + (it.messes.size * 0.2f) % 0.68f, 0.76f)
        refreshAlert(it.copy(messes = list, isSick = it.isSick || list.size >= 4, medDosesNeeded = if (list.size >= 4) maxOf(1, it.medDosesNeeded) else it.medDosesNeeded), now)
    }
    fun debugSpawnBat() = updateAndSave { it.copy(countBatVisible = true, countBatX = 0.85f) }
    fun debugToggleNight() = updateAndSave {
        val next = !(it.nightOverride ?: it.isNightEffective())
        it.copy(nightOverride = next, isSleeping = next && !it.lightsOn && !it.hasAnyAilment)
    }
    fun debugToggleSick() = updateAndSave {
        val sick = !it.isSick
        refreshAlert(it.copy(isSick = sick, medDosesNeeded = if (sick) 1 else 0), System.currentTimeMillis())
    }
    fun debugReset() {
        viewModelScope.launch {
            dataStore.clear()
            val fresh = GameState(stage = PetStage.BASE)
            _state.value = fresh
            _screen.value = ActiveScreen.HOME
            _showDebug.value = false
        }
    }

    private fun tickOneSecond() {
        val now = System.currentTimeMillis()
        val cur = _state.value
        var next = evaluateEvolution(cur, now)
        val night = next.isNightEffective(now)
        next = next.copy(isSleeping = night && !next.lightsOn && !next.hasAnyAilment)

        if (!next.isSleeping && !next.hasAnyAilment && !next.isTantrum && next.forcedAnim == null && now >= next.tempAnimUntil) {
            if (next.anim == PetAnim.WALK) {
                var px = next.posX + next.walkDir * 0.18f
                var dir = next.walkDir
                if (px > 0.72f) { px = 0.72f; dir = -1 }
                if (px < -0.72f) { px = -0.72f; dir = 1 }
                next = next.copy(posX = px, walkDir = dir, facingLeft = dir < 0, anim = if (Random.nextFloat() < 0.14f) PetAnim.IDLE else PetAnim.WALK)
            } else if (Random.nextFloat() < 0.25f) {
                val dir = if (Random.nextBoolean()) 1 else -1
                next = next.copy(walkDir = dir, facingLeft = dir < 0, anim = PetAnim.WALK)
            }
        }

        if (next.countBatVisible) {
            val bx = next.countBatX - 0.04f
            next = if (bx < -0.1f) next.copy(countBatVisible = false) else next.copy(countBatX = bx)
        } else if (Random.nextFloat() < 0.008f) {
            next = next.copy(countBatVisible = true, countBatX = 0.92f)
        }

        if (next.toastMessage != null && now >= next.toastUntil) {
            next = next.copy(toastMessage = null)
        }
        if (next.tempProp != null && now >= next.tempPropUntil) {
            next = next.copy(tempProp = null)
        }
        _state.value = refreshAlert(next, now)
    }

    private fun evaluateEvolution(s: GameState, now: Long): GameState {
        if (!GameState.EVOLUTION_ENABLED) return s
        val elapsed = now - s.stageStartedAt
        if (s.stage in listOf(PetStage.BASE, PetStage.WITCH, PetStage.HEART, PetStage.DOTS) && s.challengeWins >= 5) {
            RetroBeep.play(RetroBeep.Kind.EVOLVE)
            return s.copy(stage = PetStage.SECRET, stageStartedAt = now, evoSparkleUntil = now + 3500L, toastMessage = "Evoluiu para Vampira Suprema!", toastUntil = now + 3500L)
        }
        if (s.stage == PetStage.EGG && elapsed >= EGG_TO_BAT_MS) {
            RetroBeep.play(RetroBeep.Kind.EVOLVE)
            return s.copy(stage = PetStage.BAT, stageStartedAt = now, evoSparkleUntil = now + 3000L, toastMessage = "Nasceu o Morceguinho!", toastUntil = now + 3000L)
        }
        if (s.stage == PetStage.BAT && elapsed >= BAT_TO_BASE_MS) {
            RetroBeep.play(RetroBeep.Kind.EVOLVE)
            return s.copy(stage = PetStage.BASE, stageStartedAt = now, evoSparkleUntil = now + 3000L, toastMessage = "Evoluiu para Draculaura!", toastUntil = now + 3000L)
        }
        if (s.stage == PetStage.BASE && elapsed >= BASE_TO_ADULT_MS) {
            val target = when {
                s.careMistakes >= 3 -> PetStage.DOTS
                s.effort >= 40 && s.effort >= s.moodCarePoints * 12 -> PetStage.WITCH
                else -> PetStage.HEART
            }
            RetroBeep.play(RetroBeep.Kind.EVOLVE)
            return s.copy(stage = target, stageStartedAt = now, evoSparkleUntil = now + 3500L, toastMessage = "Evoluiu para ${target.labelPt}!", toastUntil = now + 3500L)
        }
        return s
    }

    /**
     * Atualiza status com base no relógio real do celular (System.currentTimeMillis),
     * garantindo que o tempo conte corretamente mesmo com o app totalmente fechado.
     */
    private fun applyOfflineElapsed(input: GameState, now: Long): GameState {
        val rawDelta = now - input.lastSavedAt
        if (rawDelta <= 0L) {
            return refreshAlert(input.copy(lastSavedAt = now), now)
        }
        val delta = rawDelta.coerceIn(0L, 14 * DAY_MS)
        var s = input.copy(
            stage = if (GameState.EVOLUTION_ENABLED) input.stage else PetStage.BASE,
            ageDays = ((now - input.birthTimestamp) / DAY_MS).toInt().coerceAtLeast(0),
            lastSavedAt = now
        )

        val hSteps = ((now - s.lastHungerDecayAt) / HUNGER_DECAY_MS).toInt()
        if (hSteps > 0) {
            if (s.hunger == 0) s = s.copy(careMistakes = s.careMistakes + minOf(hSteps, 3))
            s = s.copy(
                hunger = (s.hunger - hSteps).coerceIn(0, GameState.MAX_HUNGER),
                lastHungerDecayAt = s.lastHungerDecayAt + hSteps * HUNGER_DECAY_MS
            )
        }
        val mSteps = ((now - s.lastMoodDecayAt) / MOOD_DECAY_MS).toInt()
        if (mSteps > 0) {
            if (s.mood == 0) s = s.copy(careMistakes = s.careMistakes + minOf(mSteps, 2))
            s = s.copy(
                mood = (s.mood - mSteps).coerceIn(0, GameState.MAX_MOOD),
                lastMoodDecayAt = s.lastMoodDecayAt + mSteps * MOOD_DECAY_MS
            )
        }
        val eSteps = ((now - s.lastEnergyGainAt) / ENERGY_RECOVER_MS).toInt()
        if (eSteps > 0) {
            s = s.copy(
                energy = (s.energy + eSteps).coerceIn(0, GameState.MAX_ENERGY),
                lastEnergyGainAt = s.lastEnergyGainAt + eSteps * ENERGY_RECOVER_MS
            )
        }
        val messSteps = ((now - s.lastMessAt) / MESS_INTERVAL_MS).toInt().coerceIn(0, 4)
        if (messSteps > 0 && s.messes.size < 4) {
            val added = (0 until minOf(messSteps, 4 - s.messes.size)).map { i ->
                MessItem(now + i, 0.18f + ((s.messes.size + i) * 0.2f) % 0.65f, 0.75f)
            }
            val list = s.messes + added
            s = s.copy(
                messes = list,
                lastMessAt = s.lastMessAt + messSteps * MESS_INTERVAL_MS,
                isSick = s.isSick || list.size >= 4,
                medDosesNeeded = if (list.size >= 4) maxOf(1, s.medDosesNeeded) else s.medDosesNeeded
            )
        }
        val night = s.isNightEffective(now)
        s = s.copy(isSleeping = night && !s.lightsOn && !s.hasAnyAilment)
        if (night && s.lightsOn && delta >= LIGHT_SLEEP_THRESHOLD_MS) {
            s = s.copy(careMistakes = s.careMistakes + 1, lightWhileSleepingMs = 0L)
        } else if (!night && !s.umbrellaOpen && delta >= SUN_BURN_THRESHOLD_MS && !s.isSunburned) {
            s = s.copy(isSunburned = true, medDosesNeeded = maxOf(2, s.medDosesNeeded), careMistakes = s.careMistakes + 1)
        }
        if (s.alertReason != AlertReason.NONE && s.alertStartedAt != null && now - s.alertStartedAt >= CARE_TIMEOUT_MS) {
            s = s.copy(careMistakes = s.careMistakes + 1, alertStartedAt = now)
        }
        return refreshAlert(evaluateEvolution(s, now), now)
    }

    private fun refreshAlert(s: GameState, now: Long): GameState {
        val reason = when {
            s.isFainted -> AlertReason.FAINTED
            s.isGarlicAllergic -> AlertReason.GARLIC
            s.isSunburned -> AlertReason.SUNBURN
            s.isSick -> AlertReason.SICK
            s.isTantrum -> AlertReason.TANTRUM
            s.isNightEffective(now) && s.lightsOn -> AlertReason.SLEEP_LIGHT
            s.messes.size >= 4 -> AlertReason.MESS
            s.hunger == 0 -> AlertReason.HUNGRY
            s.mood == 0 -> AlertReason.SAD
            else -> AlertReason.NONE
        }
        return s.copy(alertReason = reason, alertStartedAt = if (reason == AlertReason.NONE) null else (s.alertStartedAt ?: now))
    }

    private fun toast(msg: String) {
        val now = System.currentTimeMillis()
        _state.value = _state.value.copy(toastMessage = msg, toastUntil = now + 2400L)
    }

    private fun updateAndSave(transform: (GameState) -> GameState) {
        val now = System.currentTimeMillis()
        val next = transform(_state.value).copy(lastSavedAt = now)
        _state.value = next
        viewModelScope.launch { dataStore.save(next) }
    }
}
