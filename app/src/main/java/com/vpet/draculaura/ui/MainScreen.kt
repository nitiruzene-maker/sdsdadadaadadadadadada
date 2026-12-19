package com.vpet.draculaura.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vpet.draculaura.data.ActiveScreen
import com.vpet.draculaura.data.AlertReason
import com.vpet.draculaura.data.GameState
import com.vpet.draculaura.data.MealType
import com.vpet.draculaura.data.MenuIcon
import com.vpet.draculaura.data.PetAnim
import com.vpet.draculaura.data.SweetType

@Composable
fun MainScreen(viewModel: VPetViewModel) {
    val state by viewModel.state.collectAsState()
    val screen by viewModel.screen.collectAsState()
    val selectedIcon by viewModel.selectedIcon.collectAsState()
    val frame by viewModel.frameIndex.collectAsState()
    val showDebug by viewModel.showDebug.collectAsState()
    val clockMs by viewModel.clockMs.collectAsState()

    val isNight = state.isNightEffective(clockMs)
    val isDark = isNight && !state.lightsOn

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF1D1120))
            .padding(14.dp),
        contentAlignment = Alignment.Center
    ) {
        // Carcaça quadrada estilo Digimon V-Pet (rosa choque e preto, sem texto iCoffin nem letras nos botões)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFFFF6EB6), Color(0xFFFF248E), Color(0xFFC00A64))
                    )
                )
                .border(6.dp, Color(0xFF180515), RoundedCornerShape(22.dp))
                .padding(horizontal = 14.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 4 ícones superiores (sem texto)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MenuIcon.entries.take(4).forEach { icon ->
                    MenuIconButton(
                        icon = icon,
                        selected = selectedIcon == icon,
                        alertActive = icon == MenuIcon.ALERT && state.alertReason != AlertReason.NONE,
                        onTap = { viewModel.selectAndActivate(icon) },
                        onLongPress = if (icon == MenuIcon.STATUS) ({ viewModel.openDebug() }) else null,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Moldura preta quadrada do visor LCD
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF21071D))
                    .border(5.dp, Color(0xFF130410), RoundedCornerShape(10.dp))
                    .padding(4.dp)
            ) {
                when (screen) {
                    ActiveScreen.STATUS -> StatusLcdScreen(viewModel)
                    ActiveScreen.FOOD_MENU -> FoodMenuLcdScreen(viewModel)
                    ActiveScreen.MEAL_MENU -> MealMenuLcdScreen(viewModel)
                    ActiveScreen.SWEET_MENU -> SweetMenuLcdScreen(viewModel)
                    ActiveScreen.GARLIC_CONFIRM -> GarlicConfirmLcdScreen(viewModel)
                    ActiveScreen.TRAIN_MENU -> TrainMenuLcdScreen(viewModel)
                    ActiveScreen.MINIGAME_GUESS -> GuessBatMinigame(
                        frame = frame,
                        onFinish = { viewModel.finishGuessGame(it) },
                        onCancel = { viewModel.openSubScreen(ActiveScreen.TRAIN_MENU) }
                    )
                    ActiveScreen.MINIGAME_TIMING -> TimingMinigame(
                        onFinish = { viewModel.finishTimingGame(it) },
                        onCancel = { viewModel.openSubScreen(ActiveScreen.TRAIN_MENU) }
                    )
                    ActiveScreen.CHALLENGE_MENU -> ChallengeMenuLcdScreen(viewModel)
                    ActiveScreen.CHALLENGE_MEMORY -> MemoryChallengeMinigame(
                        onFinish = { won, errors, bonus -> viewModel.finishMemoryChallenge(won, errors, bonus) },
                        onCancel = { viewModel.openSubScreen(ActiveScreen.CHALLENGE_MENU) }
                    )
                    ActiveScreen.CHALLENGE_RUNNER -> RunnerChallengeMinigame(
                        onFinish = { won, holes, coins -> viewModel.finishRunnerChallenge(won, holes, coins) },
                        onCancel = { viewModel.openSubScreen(ActiveScreen.CHALLENGE_MENU) }
                    )
                    ActiveScreen.ALERT_TANTRUM -> TantrumLcdScreen(viewModel)
                    ActiveScreen.HOME -> Box(modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(6.dp))) {
                        PetSprite(
                            name = "bg_room_day",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                        if (isNight) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color(0xFF0E1842).copy(alpha = if (isDark) 0.65f else 0.25f))
                            )
                        }
                        if (state.isBirthdayFeb14(clockMs)) {
                            Text(
                                text = "Feliz Aniversário! ♥ 14/02",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(top = 6.dp)
                                    .background(Color(0xFFFF2A8E), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                        if (state.countBatVisible) {
                            PetSprite(
                                name = "bat_$frame",
                                modifier = Modifier
                                    .size(44.dp)
                                    .align(Alignment.TopStart)
                                    .offset(x = (state.countBatX * 220).dp, y = 26.dp)
                                    .clickable { viewModel.tapCountFabulous() }
                            )
                        }
                        // Bagunças no chão
                        state.messes.forEach { mess ->
                            PetSprite(
                                name = "prop_mess",
                                modifier = Modifier
                                    .size(28.dp)
                                    .align(Alignment.TopStart)
                                    .offset(x = (mess.xFraction * 240).dp, y = (mess.yFraction * 165).dp)
                            )
                        }
                        // Draculaura
                        PetSprite(
                            name = viewModel.currentSpriteName(),
                            flipX = state.facingLeft,
                            modifier = Modifier
                                .size(116.dp)
                                .align(Alignment.BottomCenter)
                                .offset(x = (state.posX * 68).dp, y = (-12).dp)
                                .clickable { viewModel.petDraculaura() }
                        )
                        if (state.tempProp != null) {
                            PetSprite(
                                name = state.tempProp!!,
                                modifier = Modifier
                                    .size(34.dp)
                                    .align(Alignment.BottomCenter)
                                    .offset(x = (state.posX * 68 + 42).dp, y = (-26).dp)
                            )
                        }
                        if (state.isSleeping) {
                            Text(
                                text = "Zzz",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFE9D5FF),
                                modifier = Modifier.align(Alignment.TopEnd).padding(12.dp)
                            )
                        }
                        state.toastMessage?.let { msg ->
                            Text(
                                text = msg,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF2A0A24),
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(6.dp)
                                    .background(Color(0xFFFFF0F7).copy(alpha = 0.95f), RoundedCornerShape(6.dp))
                                    .border(1.dp, Color(0xFF2A0A24), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 4 ícones inferiores (sem texto)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MenuIcon.entries.drop(4).forEach { icon ->
                    MenuIconButton(
                        icon = icon,
                        selected = selectedIcon == icon,
                        alertActive = icon == MenuIcon.ALERT && state.alertReason != AlertReason.NONE,
                        onTap = { viewModel.selectAndActivate(icon) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 3 Botões físicos sem letras (esquerda=navegar, centro=confirmar, direita=voltar)
            Row(
                horizontalArrangement = Arrangement.spacedBy(26.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PhysicalButton(desc = "Selecionar", sizeDp = 50, onClick = { viewModel.pressA() })
                PhysicalButton(desc = "Confirmar", sizeDp = 62, onClick = { viewModel.pressB() })
                PhysicalButton(desc = "Voltar", sizeDp = 50, onClick = { viewModel.pressC() })
            }
        }
    }

    if (showDebug) {
        AlertDialog(
            onDismissRequest = { viewModel.closeDebug() },
            title = { Text("Debug · ${viewModel.currentSpriteName()}", fontSize = 15.sp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Erros: ${state.careMistakes} | Esforço: ${state.effort} | Moedas: ${state.coins}", fontSize = 12.sp)
                    Text("Relógio do celular: ${state.formatDeviceClock(clockMs)}", fontSize = 12.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        PetAnim.entries.take(4).forEach { a ->
                            TextButton(onClick = { viewModel.debugForceAnim(a) }) { Text(a.key, fontSize = 10.sp) }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = { viewModel.debugAdvanceMs(3_600_000L) }) { Text("+1h") }
                        TextButton(onClick = { viewModel.debugAdvanceMs(86_400_000L) }) { Text("+1d") }
                        TextButton(onClick = { viewModel.debugAddCoins() }) { Text("+50$", color = Color(0xFFB45309)) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = { viewModel.debugSpawnMess() }) { Text("Bagunça") }
                        TextButton(onClick = { viewModel.debugSpawnBat() }) { Text("Bat") }
                        TextButton(onClick = { viewModel.debugToggleNight() }) { Text("Dia/Noite") }
                        TextButton(onClick = { viewModel.debugToggleSick() }) { Text("Doença") }
                    }
                    TextButton(onClick = { viewModel.debugReset() }) { Text("Resetar Pet", color = Color(0xFFDC2626)) }
                }
            },
            confirmButton = {
                TextButton(onClick = { viewModel.closeDebug() }) { Text("Fechar") }
            }
        )
    }
}

@Composable
private fun MenuIconButton(
    icon: MenuIcon,
    selected: Boolean,
    alertActive: Boolean,
    onTap: () -> Unit,
    onLongPress: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val bg = when {
        alertActive -> Color(0xFFFFE4EC)
        selected -> Color(0xFFFFD4EB)
        else -> Color(0xFFFF8AC6).copy(alpha = 0.45f)
    }
    Box(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .border(
                width = 2.dp,
                color = if (selected || alertActive) Color(0xFF1F061A) else Color(0xFF4F1643),
                shape = RoundedCornerShape(8.dp)
            )
            .semantics { contentDescription = icon.labelPt }
            .pointerInput(icon) {
                detectTapGestures(
                    onTap = { onTap() },
                    onLongPress = { onLongPress?.invoke() }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        PetSprite(name = icon.spriteName, modifier = Modifier.size(26.dp))
    }
}

@Composable
private fun PhysicalButton(desc: String, sizeDp: Int = 50, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(Color(0xFF1A0E1B))
            .border(3.dp, Color(0xFFFF8EC6), CircleShape)
            .semantics { contentDescription = desc }
            .clickable { onClick() }
    )
}

@Composable
internal fun CoinChip(amount: Int) {
    Row(
        modifier = Modifier
            .background(Color(0xFFFEF3C7), RoundedCornerShape(10.dp))
            .border(1.dp, Color(0xFFB45309), RoundedCornerShape(10.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        PetSprite(name = "prop_coin", modifier = Modifier.size(12.dp))
        Text("$amount", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF78350F))
    }
}

@Composable
private fun StatusLcdScreen(vm: VPetViewModel) {
    val s by vm.state.collectAsState()
    val clockMs by vm.clockMs.collectAsState()
    Column(
        modifier = Modifier.fillMaxSize().background(Color(0xFFFFF0F7)).padding(8.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "${s.stage.labelPt} · ${s.ageDays}d · ${s.weight}g · ${s.formatDeviceClock(clockMs)}",
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp,
                color = Color(0xFFC40A66)
            )
            TextButton(
                onClick = { vm.toggleSound() },
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                modifier = Modifier.height(22.dp)
            ) {
                Text(if (s.soundEnabled) "ON" else "OFF", fontSize = 9.sp, fontWeight = FontWeight.Bold)
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Fome (${s.hunger}/${GameState.MAX_HUNGER}): ${"♥".repeat(s.hunger)}${"♡".repeat(GameState.MAX_HUNGER - s.hunger)}", fontSize = 10.sp)
            CoinChip(s.coins)
        }
        Text("Humor: ${"♥".repeat(s.mood)}${"♡".repeat(GameState.MAX_MOOD - s.mood)}", fontSize = 10.sp)
        Text("Força: ${"♥".repeat(s.energy)}${"♡".repeat(GameState.MAX_ENERGY - s.energy)}", fontSize = 10.sp)
        Text("Esforço: ${s.effort}/100 · Vitórias: ${s.challengeWins}", fontSize = 10.sp)
        Button(
            onClick = { vm.pressC() },
            modifier = Modifier.fillMaxWidth().height(28.dp),
            contentPadding = PaddingValues(0.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF2A8E))
        ) {
            Text("Voltar", fontSize = 10.sp)
        }
    }
}

@Composable
private fun FoodMenuLcdScreen(vm: VPetViewModel) {
    val s by vm.state.collectAsState()
    Column(
        modifier = Modifier.fillMaxSize().background(Color(0xFFFFF0F7)).padding(8.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Comidas & Loja", fontWeight = FontWeight.Bold, color = Color(0xFFC40A66), fontSize = 11.sp)
            CoinChip(s.coins)
        }
        Button(
            onClick = { vm.feedMeal(MealType.FREE_SNACK) },
            modifier = Modifier.fillMaxWidth().height(28.dp),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981))
        ) {
            Text("Lanche Simples (+1) · GRÁTIS", fontSize = 10.sp)
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Button(
                onClick = { vm.openSubScreen(ActiveScreen.MEAL_MENU) },
                modifier = Modifier.weight(1f).height(34.dp),
                contentPadding = PaddingValues(2.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF2A8E))
            ) {
                Text("Loja Refeições", fontSize = 9.sp, textAlign = TextAlign.Center)
            }
            Button(
                onClick = { vm.openSubScreen(ActiveScreen.SWEET_MENU) },
                modifier = Modifier.weight(1f).height(34.dp),
                contentPadding = PaddingValues(2.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDB2777))
            ) {
                Text("Loja Doces", fontSize = 9.sp, textAlign = TextAlign.Center)
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Button(
                onClick = { vm.openSubScreen(ActiveScreen.GARLIC_CONFIRM) },
                modifier = Modifier.weight(1f).height(28.dp),
                contentPadding = PaddingValues(0.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
            ) {
                Text("Alho (Alergia)", fontSize = 9.sp)
            }
            Button(
                onClick = { vm.pressC() },
                modifier = Modifier.weight(1f).height(28.dp),
                contentPadding = PaddingValues(0.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4A1841))
            ) {
                Text("Voltar", fontSize = 9.sp)
            }
        }
    }
}

@Composable
private fun MealMenuLcdScreen(vm: VPetViewModel) {
    val s by vm.state.collectAsState()
    val paidMeals = MealType.entries.filter { it.price > 0 }
    Column(
        modifier = Modifier.fillMaxSize().background(Color(0xFFFFF0F7)).padding(6.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Loja: Refeições", fontWeight = FontWeight.Bold, color = Color(0xFFC40A66), fontSize = 10.sp)
            CoinChip(s.coins)
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            paidMeals.chunked(2).forEach { pair ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    pair.forEach { meal ->
                        val canBuy = s.coins >= meal.price
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (canBuy) Color.White else Color(0xFFF3E4EC))
                                .border(1.dp, if (canBuy) Color(0xFFFF2A8E) else Color(0xFFD4B5C6), RoundedCornerShape(8.dp))
                                .clickable { vm.feedMeal(meal) }
                                .padding(4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            PetSprite(name = meal.spriteKey, modifier = Modifier.size(22.dp))
                            Text(meal.labelPt, fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Color(0xFF280820), maxLines = 1)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                PetSprite(name = "prop_coin", modifier = Modifier.size(10.dp))
                                Text("${meal.price} · +${meal.hungerGain}F", fontSize = 8.sp, color = if (canBuy) Color(0xFFB45309) else Color.Gray)
                            }
                        }
                    }
                }
            }
        }
        Button(
            onClick = { vm.pressC() },
            modifier = Modifier.fillMaxWidth().height(26.dp),
            contentPadding = PaddingValues(0.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4A1841))
        ) {
            Text("Voltar", fontSize = 9.sp)
        }
    }
}

@Composable
private fun SweetMenuLcdScreen(vm: VPetViewModel) {
    val s by vm.state.collectAsState()
    Column(
        modifier = Modifier.fillMaxSize().background(Color(0xFFFFF0F7)).padding(8.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Loja: Doces", fontWeight = FontWeight.Bold, color = Color(0xFFC40A66), fontSize = 10.sp)
            CoinChip(s.coins)
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            SweetType.entries.forEach { sweet ->
                val canBuy = s.coins >= sweet.price
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (canBuy) Color.White else Color(0xFFF3E4EC))
                        .border(1.dp, if (canBuy) Color(0xFFDB2777) else Color(0xFFD4B5C6), RoundedCornerShape(8.dp))
                        .clickable { vm.feedSweet(sweet) }
                        .padding(6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    PetSprite(name = sweet.spriteKey, modifier = Modifier.size(28.dp))
                    Text(sweet.labelPt, fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Color(0xFF280820))
                    Text(sweet.descPt, fontSize = 8.sp, color = Color(0xFF6B214E))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        PetSprite(name = "prop_coin", modifier = Modifier.size(10.dp))
                        Text("${sweet.price}", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = if (canBuy) Color(0xFFB45309) else Color.Gray)
                    }
                }
            }
        }
        Text("Doces seguidos: ${s.consecutiveSweets}/3 (3 causa dor!)", fontSize = 8.sp, color = Color(0xFF9D174D), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        Button(
            onClick = { vm.pressC() },
            modifier = Modifier.fillMaxWidth().height(26.dp),
            contentPadding = PaddingValues(0.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4A1841))
        ) {
            Text("Voltar", fontSize = 9.sp)
        }
    }
}

@Composable
private fun GarlicConfirmLcdScreen(vm: VPetViewModel) {
    Column(
        modifier = Modifier.fillMaxSize().background(Color(0xFFFFF1F2)).padding(10.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Aviso: Draculaura é alérgica a alho!", fontWeight = FontWeight.Bold, color = Color(0xFF991B1B), textAlign = TextAlign.Center, fontSize = 11.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { vm.feedGarlic() }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))) { Text("Dar mesmo assim", fontSize = 9.sp) }
            Button(onClick = { vm.openSubScreen(ActiveScreen.FOOD_MENU) }) { Text("Cancelar", fontSize = 9.sp) }
        }
    }
}

@Composable
private fun TrainMenuLcdScreen(vm: VPetViewModel) {
    Column(
        modifier = Modifier.fillMaxSize().background(Color(0xFFFFF0F7)).padding(8.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text("Treino & Moedas", fontWeight = FontWeight.Bold, color = Color(0xFFC40A66), fontSize = 11.sp)
        Button(
            onClick = { vm.openSubScreen(ActiveScreen.MINIGAME_GUESS) },
            modifier = Modifier.fillMaxWidth().height(36.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF2A8E))
        ) { Text("Adivinhar Esq/Dir (2-17 moedas)", fontSize = 10.sp) }
        Button(
            onClick = { vm.openSubScreen(ActiveScreen.MINIGAME_TIMING) },
            modifier = Modifier.fillMaxWidth().height(36.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDB2777))
        ) { Text("Treino de Timing (3-18 moedas)", fontSize = 10.sp) }
        Button(
            onClick = { vm.pressC() },
            modifier = Modifier.fillMaxWidth().height(26.dp),
            contentPadding = PaddingValues(0.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4A1841))
        ) { Text("Voltar", fontSize = 9.sp) }
    }
}

@Composable
private fun ChallengeMenuLcdScreen(vm: VPetViewModel) {
    val s by vm.state.collectAsState()
    Column(
        modifier = Modifier.fillMaxSize().background(Color(0xFF220D26)).padding(8.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Desafios (-1 Energia)", fontWeight = FontWeight.Bold, color = Color(0xFFFF87C6), fontSize = 10.sp)
            CoinChip(s.coins)
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF39163F))
                .border(1.dp, Color(0xFFFF4DA6), RoundedCornerShape(8.dp))
                .clickable { vm.openSubScreen(ActiveScreen.CHALLENGE_MEMORY) }
                .padding(horizontal = 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("Memória 3x3", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 11.sp)
                Text("Ache os 4 pares de comidas", color = Color(0xFFFFB8DC), fontSize = 8.sp)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                PetSprite(name = "prop_coin", modifier = Modifier.size(12.dp))
                Text("24-41", color = Color(0xFFFDE047), fontWeight = FontWeight.Bold, fontSize = 9.sp)
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF39163F))
                .border(1.dp, Color(0xFFFF4DA6), RoundedCornerShape(8.dp))
                .clickable { vm.openSubScreen(ActiveScreen.CHALLENGE_RUNNER) }
                .padding(horizontal = 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("Corrida dos Buracos", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 11.sp)
                Text("Pule os buracos e pegue moedas", color = Color(0xFFFFB8DC), fontSize = 8.sp)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                PetSprite(name = "prop_coin", modifier = Modifier.size(12.dp))
                Text("32-42", color = Color(0xFFFDE047), fontWeight = FontWeight.Bold, fontSize = 9.sp)
            }
        }
        Button(
            onClick = { vm.pressC() },
            modifier = Modifier.fillMaxWidth().height(26.dp),
            contentPadding = PaddingValues(0.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF531D5B))
        ) { Text("Voltar", fontSize = 9.sp, color = Color.White) }
    }
}

@Composable
private fun TantrumLcdScreen(vm: VPetViewModel) {
    val s by vm.state.collectAsState()
    Column(
        modifier = Modifier.fillMaxSize().background(Color(0xFFFFF0F7)).padding(10.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(if (s.isTantrum) "Ela está de birra!" else "Tudo certo por aqui!", fontWeight = FontWeight.Bold)
        if (s.isTantrum) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { vm.resolveTantrum(true) }) { Text("Acolher", fontSize = 10.sp) }
                Button(onClick = { vm.resolveTantrum(false) }) { Text("Bronca Fofa", fontSize = 10.sp) }
            }
        } else {
            Button(onClick = { vm.pressC() }) { Text("Voltar") }
        }
    }
}
