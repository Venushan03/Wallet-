package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.CardStyle
import com.example.ui.theme.SpaceGroteskFamily
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay

@Composable
fun CardMintCelebrationOverlay(
  style: CardStyle?,
  onDismiss: () -> Unit,
) {
  AnimatedVisibility(
    visible = style != null,
    enter = fadeIn(tween(220)),
    exit = fadeOut(tween(260)),
  ) {
    val activeStyle = style ?: CardStyle.AURORA_PRISM
    val spinProgress = remember(activeStyle) { Animatable(0f) }
    val scaleAnim = remember(activeStyle) { Animatable(0.4f) }
    val burstAnim = remember(activeStyle) { Animatable(0f) }
    val density = LocalDensity.current.density

    LaunchedEffect(activeStyle) {
      spinProgress.snapTo(0f)
      scaleAnim.snapTo(0.45f)
      burstAnim.snapTo(0f)
      scaleAnim.animateTo(
        targetValue = 1f,
        animationSpec =
          spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow,
          ),
      )
    }

    LaunchedEffect(activeStyle) {
      spinProgress.animateTo(
        targetValue = 360f,
        animationSpec = tween(durationMillis = 1050, easing = FastOutSlowInEasing),
      )
    }

    LaunchedEffect(activeStyle) {
      burstAnim.animateTo(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 1350, easing = FastOutSlowInEasing),
      )
      delay(800)
      onDismiss()
    }

    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(Color(0xD8050811))
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onDismiss,
          ),
      contentAlignment = Alignment.Center,
    ) {
      // Colorful 3D confetti & holographic particle burst
      Canvas(modifier = Modifier.fillMaxSize()) {
        val cx = size.width / 2f
        val cy = size.height * 0.45f
        val progress = burstAnim.value
        val palette =
          activeStyle.gradientColors + activeStyle.sheenColors + listOf(Color.White, Color(0xFF38BDF8))

        for (i in 0 until 32) {
          val angle = (i * (360f / 32f)) * (Math.PI / 180.0)
          val radius = (80f + (i % 4) * 55f) * progress * 3.1f
          val px = cx + (cos(angle) * radius).toFloat()
          val py = cy + (sin(angle) * radius).toFloat()
          val alpha = (1f - progress).coerceIn(0f, 1f)
          val color = palette[i % palette.size].copy(alpha = alpha)
          drawCircle(
            color = color,
            radius = (6f + (i % 3) * 4f) * (1.2f - progress * 0.5f),
            center = Offset(px, py),
          )
        }
      }

      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.padding(24.dp),
      ) {
        // Spinning 3D Minted Card Prism
        Box(
          modifier =
            Modifier.size(width = 250.dp, height = 156.dp)
              .graphicsLayer {
                cameraDistance = 14f * density
                rotationY = spinProgress.value
                rotationX = 12f * (1f - burstAnim.value)
                scaleX = scaleAnim.value
                scaleY = scaleAnim.value
              }
              .background(
                brush = Brush.linearGradient(activeStyle.gradientColors),
                shape = RoundedCornerShape(22.dp),
              )
              .padding(20.dp),
        ) {
          Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
          ) {
            Icon(
              imageVector = Icons.Rounded.AutoAwesome,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(28.dp),
            )
            Column {
              Text(
                text = activeStyle.label.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.8f),
              )
              Text(
                text = "VIRTUAL CARD MINTED",
                style =
                  MaterialTheme.typography.titleMedium.copy(
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                  ),
                color = Color.White,
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Surface(
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.92f),
          shape = RoundedCornerShape(50),
        ) {
          Text(
            text = "Encrypted & Added to Offline Vault",
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
      }
    }
  }
}
