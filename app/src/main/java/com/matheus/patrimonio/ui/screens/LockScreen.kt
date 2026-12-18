package com.matheus.patrimonio.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.matheus.patrimonio.ui.components.BubbleIcon
import com.matheus.patrimonio.ui.components.HeaderDoodles
import com.matheus.patrimonio.ui.components.ScribbleUnderline
import com.matheus.patrimonio.ui.theme.InterOrange
import com.matheus.patrimonio.ui.theme.InterOrangeDeep

/** Tela mostrada enquanto o app está travado: nenhum valor aparece aqui. */
@Composable
fun LockScreen(onUnlock: () -> Unit) {
    val t = rememberInfiniteTransition(label = "lock")
    val pulse by t.animateFloat(1f, 1.08f, infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "p")
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(InterOrange, InterOrangeDeep)))) {
        HeaderDoodles(Modifier.fillMaxSize())
        Column(
            Modifier.fillMaxSize().padding(32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.scale(pulse)) {
                BubbleIcon(Icons.Filled.Lock, seed = 5, size = 96.dp, tint = Color.White, bg = Color.White.copy(alpha = 0.14f))
            }
            Spacer(Modifier.height(24.dp))
            Text("Patrimônio Real", style = MaterialTheme.typography.headlineMedium, color = Color.White)
            ScribbleUnderline(Color.White.copy(alpha = 0.6f), width = 110.dp)
            Spacer(Modifier.height(10.dp))
            Text(
                "Desbloqueie com a digital ou a senha do celular",
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                color = Color.White.copy(alpha = 0.85f),
            )
            Spacer(Modifier.height(36.dp))
            Button(
                onClick = onUnlock,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = InterOrange),
                modifier = Modifier.height(54.dp),
            ) {
                Icon(Icons.Filled.Fingerprint, contentDescription = null)
                Spacer(Modifier.width(10.dp))
                Text("Desbloquear", style = MaterialTheme.typography.titleSmall)
            }
        }
    }
}
