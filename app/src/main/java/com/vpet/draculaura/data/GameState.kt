package com.vpet.draculaura.data

import java.util.Calendar
import java.util.Locale

enum class PetStage(val prefix: String, val labelPt: String) {
    EGG("egg", "Caixãozinho"),
    BAT("bat", "Morceguinho"),
    BASE("drac", "Draculaura"),
    WITCH("witch", "Bruxinha Glam"),
    HEART("heart", "Rainha Corações"),
    DOTS("dots", "Bolinhas Rosa"),
    SECRET("secret", "Vampira Suprema");

    companion object {
        fun fromName(name: String): PetStage =
            entries.firstOrNull { it.name == name } ?: BASE
    }
}

enum class PetAnim(val key: String, val labelPt: String) {
    IDLE("idle", "Parada"),
    WALK("walk", "Andando"),
    HAPPY("happy", "Feliz"),
    EAT("eat", "Comendo"),
    ANGRY("angry", "Brava"),
    SLEEP("sleep", "Dormindo"),
    SICK("sick", "Doente");

    companion object {
        fun fromName(name: String): PetAnim =
            entries.firstOrNull { it.name == name } ?: IDLE
    }
}

enum class MenuIcon(val spriteName: String, val labelPt: String) {
    STATUS("icon_status", "Status"),
    FOOD("icon_food", "Comida"),
    TRAIN("icon_train", "Treino"),
    BATTLE("icon_battle", "Desafio"),
    CLEAN("icon_clean", "Limpeza"),
    LIGHT("icon_light", "Luz/Sol"),
    MED("icon_med", "FPS 500"),
    ALERT("icon_alert", "Atenção")
}

enum class AlertReason {
    NONE, HUNGRY, SAD, SLEEP_LIGHT, SUN, SICK, SUNBURN, GARLIC, FAINTED, MESS, TANTRUM
}

enum class MealType(
    val labelPt: String,
    val descPt: String,
    val price: Int,
    val hungerGain: Int,
    val moodGain: Int,
    val energyGain: Int,
    val weightGain: Int,
    val spriteKey: String
) {
    FREE_SNACK("Lanche Simples", "+1 Fome · +1g", 0, 1, 0, 0, 1, "food_free_snack"),
    SALAD("Salada Gótica", "+2 Fome · +1g", 15, 2, 0, 0, 1, "food_salad"),
    FRUITS("Frutas Vermelhas", "+3 Fome · +1g", 25, 3, 0, 0, 1, "food_fruits"),
    BOBA("Boba Smoothie", "+4 Fome · +2g", 40, 4, 1, 0, 2, "food_boba"),
    IRON("Supl. de Ferro", "+3 Fome · +2 Força", 50, 3, 0, 2, 1, "food_iron")
}

enum class SweetType(
    val labelPt: String,
    val descPt: String,
    val price: Int,
    val moodGain: Int,
    val weightGain: Int,
    val spriteKey: String
) {
    LOLLIPOP("Pirulito Coração", "+1 Humor · +2g", 15, 1, 2, "food_lollipop"),
    CHERRY_JUICE("Suco de Cereja", "+2 Humor · +2g", 30, 2, 2, "food_cherry_juice")
}

enum class ActiveScreen {
    HOME, STATUS, FOOD_MENU, MEAL_MENU, SWEET_MENU, GARLIC_CONFIRM,
    TRAIN_MENU, MINIGAME_GUESS, MINIGAME_TIMING,
    CHALLENGE_MENU, CHALLENGE_MEMORY, CHALLENGE_RUNNER, ALERT_TANTRUM
}

data class MessItem(
    val id: Long,
    val xFraction: Float,
    val yFraction: Float
)

data class GameState(
    // Evolução desativada por enquanto: começa e permanece como Draculaura (BASE)
    val stage: PetStage = PetStage.BASE,
    val anim: PetAnim = PetAnim.IDLE,
    val forcedAnim: PetAnim? = null,

    val hunger: Int = 4,          // 0..6 corações (lanche simples grátis dá +1)
    val mood: Int = 3,            // 0..4 corações (Vamp-ness)
    val energy: Int = 4,          // 0..4 corações (Força / Energia)
    val effort: Int = 0,          // 0..100
    val weight: Int = 20,         // 10..99g (base 20)
    val discipline: Int = 20,     // 0..100
    val ageDays: Int = 0,
    val coins: Int = 25,          // Moedas Morcego ganhas nos treinos e desafios

    val careMistakes: Int = 0,    // Oculto (exibido apenas no menu de Debug)
    val challengeWins: Int = 0,
    val moodCarePoints: Int = 0,

    val isSick: Boolean = false,
    val isSunburned: Boolean = false,
    val isGarlicAllergic: Boolean = false,
    val isFainted: Boolean = false,
    val isTantrum: Boolean = false,
    val medDosesNeeded: Int = 0,
    val consecutiveSweets: Int = 0,

    val lightsOn: Boolean = true,
    val umbrellaOpen: Boolean = false,
    val isSleeping: Boolean = false,
    val nightOverride: Boolean? = null, // null = segue o relógio real do celular

    val messes: List<MessItem> = emptyList(),

    // Timestamps em epoch ms vinculados ao relógio real do celular
    val birthTimestamp: Long = System.currentTimeMillis(),
    val stageStartedAt: Long = System.currentTimeMillis(),
    val lastSavedAt: Long = System.currentTimeMillis(),
    val lastHungerDecayAt: Long = System.currentTimeMillis(),
    val lastMoodDecayAt: Long = System.currentTimeMillis(),
    val lastEnergyGainAt: Long = System.currentTimeMillis(),
    val lastMessAt: Long = System.currentTimeMillis(),
    val sunExposureMs: Long = 0L,
    val lightWhileSleepingMs: Long = 0L,
    val alertStartedAt: Long? = null,
    val alertReason: AlertReason = AlertReason.NONE,

    val posX: Float = 0f,         // -1f..1f
    val facingLeft: Boolean = false,
    val walkDir: Int = 1,
    val countBatVisible: Boolean = false,
    val countBatX: Float = 0.85f,
    val mothballVisible: Boolean = false,
    val mothballX: Float = 0.28f,
    val mirrorEventUntil: Long = 0L,
    val evoSparkleUntil: Long = 0L,
    val tempAnimUntil: Long = 0L,
    val tempProp: String? = null,
    val tempPropUntil: Long = 0L,
    val toastMessage: String? = null,
    val toastUntil: Long = 0L,

    val soundEnabled: Boolean = true
) {
    companion object {
        const val MAX_HUNGER = 6
        const val MAX_MOOD = 4
        const val MAX_ENERGY = 4
        const val EVOLUTION_ENABLED = false
    }

    val hasAnyAilment: Boolean
        get() = isSick || isSunburned || isGarlicAllergic || isFainted

    fun isNightEffective(nowMs: Long = System.currentTimeMillis()): Boolean {
        nightOverride?.let { return it }
        val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        return hour >= 21 || hour < 7
    }

    fun formatDeviceClock(nowMs: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
        return String.format(
            Locale.getDefault(),
            "%02d:%02d",
            cal.get(Calendar.HOUR_OF_DAY),
            cal.get(Calendar.MINUTE)
        )
    }

    fun isBirthdayFeb14(nowMs: Long = System.currentTimeMillis()): Boolean {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
        return cal.get(Calendar.MONTH) == Calendar.FEBRUARY &&
            cal.get(Calendar.DAY_OF_MONTH) == 14
    }

    fun resolveCurrentAnim(nowMs: Long = System.currentTimeMillis()): PetAnim {
        forcedAnim?.let { return it }
        if (stage == PetStage.EGG) return PetAnim.IDLE
        if (nowMs < tempAnimUntil) return anim
        if (hasAnyAilment) return PetAnim.SICK
        if (isSleeping) return PetAnim.SLEEP
        if (isTantrum) return PetAnim.ANGRY
        return if (anim == PetAnim.WALK) PetAnim.WALK else PetAnim.IDLE
    }
}
