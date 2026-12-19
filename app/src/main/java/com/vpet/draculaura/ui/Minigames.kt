package com.vpet.draculaura.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vpet.draculaura.audio.RetroBeep
import kotlinx.coroutines.delay
import kotlin.random.Random

@Composable
fun GuessBatMinigame(frame: Int, onFinish: (Int) -> Unit, onCancel: () -> Unit) {
    var round by remember { mutableIntStateOf(1) }
    var hits by remember { mutableIntStateOf(0) }
    var msg by remember { mutableStateOf("Para onde o Count Fabulous vai?") }

    fun pick(isLeft: Boolean) {
        val ok = isLeft == Random.nextBoolean()
        if (ok) {
            hits++
            RetroBeep.play(RetroBeep.Kind.WIN)
            msg = "Acertou!"
        } else {
            RetroBeep.play(RetroBeep.Kind.LOSE)
            msg = "Errou! Tente novamente."
        }
        if (round >= 5) onFinish(hits) else round++
    }

    Column(
        modifier = Modifier.fillMaxSize().background(Color(0xFFFFF0F7)).padding(8.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Esq / Dir · $round/5", fontWeight = FontWeight.Bold, color = Color(0xFFC40A66), fontSize = 11.sp)
        PetSprite(name = "bat_$frame", modifier = Modifier.size(56.dp))
        Text(msg, fontSize = 10.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { pick(true) }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF5CAD))) { Text("← Esq", fontSize = 10.sp) }
            Button(onClick = { pick(false) }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF2A8E))) { Text("Dir →", fontSize = 10.sp) }
        }
        Button(onClick = onCancel, modifier = Modifier.height(24.dp), contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4A1841))) { Text("Voltar", fontSize = 9.sp) }
    }
}

@Composable
fun TimingMinigame(onFinish: (Int) -> Unit, onCancel: () -> Unit) {
    var attempt by remember { mutableIntStateOf(1) }
    var hits by remember { mutableIntStateOf(0) }
    var pos by remember { mutableFloatStateOf(0f) }
    var dir by remember { mutableIntStateOf(1) }

    LaunchedEffect(attempt) {
        while (true) {
            pos += dir * (0.032f + attempt * 0.008f)
            if (pos >= 1f) { pos = 1f; dir = -1 }
            if (pos <= 0f) { pos = 0f; dir = 1 }
            delay(24L)
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().background(Color(0xFFFFF0F7)).padding(8.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Treino de Timing · $attempt/3", fontWeight = FontWeight.Bold, color = Color(0xFFC40A66), fontSize = 11.sp)
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(30.dp)
                .background(Color(0xFF2B102A), RoundedCornerShape(8.dp))
                .border(2.dp, Color(0xFF1F071A), RoundedCornerShape(8.dp))
        ) {
            val maxW = maxWidth
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.24f)
                    .height(30.dp)
                    .align(Alignment.Center)
                    .background(Color(0xFFFF4DA6))
            )
            Box(
                modifier = Modifier
                    .offset(x = (maxW - 8.dp) * pos)
                    .width(8.dp)
                    .height(30.dp)
                    .background(Color(0xFFFDE047))
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    val ok = pos in 0.38f..0.62f
                    if (ok) { hits++; RetroBeep.play(RetroBeep.Kind.WIN) } else RetroBeep.play(RetroBeep.Kind.LOSE)
                    if (attempt >= 3) onFinish(hits) else attempt++
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF2A8E))
            ) { Text("Parar!", fontSize = 10.sp) }
            Button(onClick = onCancel, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4A1841))) { Text("Voltar", fontSize = 10.sp) }
        }
    }
}

private data class MemoryCard(
    val id: Int,
    val spriteKey: String,
    val isBonus: Boolean = false
)

@Composable
fun MemoryChallengeMinigame(
    onFinish: (won: Boolean, errorsUsed: Int, coinBonusFound: Boolean) -> Unit,
    onCancel: () -> Unit
) {
    val maxErrors = 6
    val pool = remember {
        val foods = listOf(
            "food_free_snack", "food_salad", "food_fruits",
            "food_boba", "food_iron", "food_lollipop", "food_cherry_juice"
        ).shuffled().take(4)
        val raw = buildList {
            foods.forEachIndexed { idx, key ->
                add(MemoryCard(idx * 2, key))
                add(MemoryCard(idx * 2 + 1, key))
            }
            add(MemoryCard(99, "prop_coin", isBonus = true))
        }.shuffled()
        raw
    }

    var peeking by remember { mutableStateOf(true) }
    var errors by remember { mutableIntStateOf(0) }
    var bonusFound by remember { mutableStateOf(false) }
    var locked by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Memorize os pares!") }
    val matched = remember { mutableStateListOf<Int>() }
    val openIds = remember { mutableStateListOf<Int>() }

    LaunchedEffect(Unit) {
        delay(1050L)
        peeking = false
        status = "Encontre os 4 pares!"
    }

    LaunchedEffect(openIds.size) {
        if (openIds.size == 2) {
            locked = true
            val first = pool.first { it.id == openIds[0] }
            val second = pool.first { it.id == openIds[1] }
            delay(480L)
            if (first.spriteKey == second.spriteKey) {
                matched.add(first.id)
                matched.add(second.id)
                RetroBeep.play(RetroBeep.Kind.WIN)
                status = "Par encontrado!"
                if (matched.count { id -> pool.first { it.id == id }.let { !it.isBonus } } >= 8) {
                    delay(350L)
                    onFinish(true, errors, bonusFound)
                }
            } else {
                errors++
                RetroBeep.play(RetroBeep.Kind.LOSE)
                status = "Errou! ($errors/$maxErrors)"
                if (errors >= maxErrors) {
                    delay(350L)
                    onFinish(false, errors, bonusFound)
                }
            }
            openIds.clear()
            locked = false
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().background(Color(0xFF220D26)).padding(6.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Memória 3x3", fontWeight = FontWeight.Bold, color = Color(0xFFFF87C6), fontSize = 10.sp)
            Text("Erros: $errors/$maxErrors", color = Color(0xFFFDE047), fontSize = 9.sp, fontWeight = FontWeight.Bold)
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            pool.chunked(3).forEach { row ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    row.forEach { card ->
                        val isOpen = peeking || card.id in matched || card.id in openIds
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (isOpen) Color.White else Color(0xFF3E1645))
                                .border(
                                    1.dp,
                                    if (card.id in matched) Color(0xFF4ADE80) else Color(0xFFFF4DA6),
                                    RoundedCornerShape(6.dp)
                                )
                                .clickable {
                                    if (peeking || locked || card.id in matched || card.id in openIds) return@clickable
                                    if (card.isBonus) {
                                        matched.add(card.id)
                                        bonusFound = true
                                        RetroBeep.play(RetroBeep.Kind.COUNT_BAT)
                                        status = "Moeda bônus! +5"
                                    } else {
                                        RetroBeep.play(RetroBeep.Kind.NAV)
                                        openIds.add(card.id)
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            PetSprite(
                                name = if (isOpen) card.spriteKey else "game_card_back",
                                modifier = Modifier.size(if (isOpen) 24.dp else 30.dp)
                            )
                        }
                    }
                }
            }
        }
        Text(status, fontSize = 9.sp, color = Color(0xFFFFD4EB))
        Button(
            onClick = onCancel,
            modifier = Modifier.fillMaxWidth().height(24.dp),
            contentPadding = PaddingValues(0.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF531D5B))
        ) { Text("Voltar", fontSize = 9.sp, color = Color.White) }
    }
}

private data class RunnerHole(val id: Int, var x: Float, val w: Float, var cleared: Boolean = false)
private data class RunnerCoin(val id: Int, var x: Float, val y: Float, var taken: Boolean = false)

@Composable
fun RunnerChallengeMinigame(
    onFinish: (won: Boolean, holesCleared: Int, coinsCollected: Int) -> Unit,
    onCancel: () -> Unit
) {
    val targetHoles = 10
    var playerY by remember { mutableFloatStateOf(0f) }
    var velY by remember { mutableFloatStateOf(0f) }
    var walkFrame by remember { mutableIntStateOf(1) }
    var holesCleared by remember { mutableIntStateOf(0) }
    var coinsCollected by remember { mutableIntStateOf(0) }
    var ended by remember { mutableStateOf(false) }

    val holes = remember {
        mutableStateListOf<RunnerHole>().apply {
            var nextX = 0.85f
            for (i in 0 until targetHoles) {
                add(RunnerHole(i, nextX, 0.11f))
                nextX += 0.56f + Random.nextFloat() * 0.18f
            }
        }
    }
    val coins = remember {
        mutableStateListOf<RunnerCoin>().apply {
            holes.forEachIndexed { idx, h ->
                if (idx % 2 == 0) {
                    add(RunnerCoin(idx, h.x + h.w * 0.5f, 0.34f))
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        var animAcc = 0L
        while (!ended) {
            delay(16L)
            animAcc += 16L
            if (animAcc >= 135L) {
                animAcc = 0L
                walkFrame = if (walkFrame == 1) 2 else 1
            }

            // Física do pulo
            if (playerY > 0f || velY > 0f) {
                playerY += velY
                velY -= 0.0055f
                if (playerY <= 0f) {
                    playerY = 0f
                    velY = 0f
                }
            }

            val speed = 0.0115f
            val playerX = 0.18f
            for (i in holes.indices) {
                val h = holes[i]
                val nx = h.x - speed
                val cleared = h.cleared || (nx + h.w < playerX)
                if (cleared && !h.cleared) holesCleared++
                holes[i] = h.copy(x = nx, cleared = cleared)

                val insideHole = playerX in (nx + 0.01f)..(nx + h.w - 0.01f)
                if (insideHole && playerY <= 0.03f) {
                    ended = true
                    RetroBeep.play(RetroBeep.Kind.LOSE)
                    onFinish(false, holesCleared, coinsCollected)
                    return@LaunchedEffect
                }
            }

            for (i in coins.indices) {
                val c = coins[i]
                val nx = c.x - speed
                var taken = c.taken
                if (!taken && kotlin.math.abs(nx - playerX) < 0.07f && kotlin.math.abs(playerY - c.y) < 0.22f) {
                    taken = true
                    coinsCollected += 2
                    RetroBeep.play(RetroBeep.Kind.COUNT_BAT)
                }
                coins[i] = c.copy(x = nx, taken = taken)
            }

            if (holesCleared >= targetHoles) {
                ended = true
                RetroBeep.play(RetroBeep.Kind.WIN)
                onFinish(true, holesCleared, coinsCollected)
                return@LaunchedEffect
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(6.dp))
            .clickable {
                if (!ended && playerY <= 0.01f) {
                    velY = 0.068f
                    RetroBeep.play(RetroBeep.Kind.NAV)
                }
            }
    ) {
        val w = maxWidth
        val h = maxHeight
        PetSprite(name = "game_runner_bg", modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        // Piso
        PetSprite(
            name = "game_runner_ground",
            modifier = Modifier.fillMaxWidth().height(h * 0.24f).align(Alignment.BottomCenter),
            contentScale = ContentScale.Crop
        )
        // Buracos
        holes.filter { it.x in -0.2f..1.1f }.forEach { hole ->
            PetSprite(
                name = "game_hole",
                modifier = Modifier
                    .width(w * hole.w)
                    .height(h * 0.14f)
                    .align(Alignment.BottomStart)
                    .offset(x = w * hole.x, y = (-h * 0.07f))
            )
        }
        // Moedas flutuantes
        coins.filter { !it.taken && it.x in -0.1f..1.1f }.forEach { coin ->
            PetSprite(
                name = "prop_coin",
                modifier = Modifier
                    .size(20.dp)
                    .align(Alignment.BottomStart)
                    .offset(x = w * coin.x, y = -h * (0.24f + coin.y))
            )
        }
        // Draculaura correndo (sprite de caminhada)
        PetSprite(
            name = "drac_walk_$walkFrame",
            modifier = Modifier
                .size(54.dp)
                .align(Alignment.BottomStart)
                .offset(x = w * 0.12f, y = -h * (0.19f + playerY * 0.85f))
        )
        // HUD
        Row(
            modifier = Modifier.fillMaxWidth().padding(6.dp).align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Buracos: $holesCleared/$targetHoles",
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier.background(Color(0xAA1F071A), RoundedCornerShape(6.dp)).padding(horizontal = 6.dp, vertical = 2.dp)
            )
            CoinChip(coinsCollected)
        }
        Button(
            onClick = onCancel,
            modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp).height(24.dp),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xCC4A1841))
        ) { Text("Sair", fontSize = 9.sp) }
    }
}
