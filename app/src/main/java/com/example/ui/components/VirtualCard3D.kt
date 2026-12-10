package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CardNetwork
import com.example.data.model.ExpiryStatus
import com.example.data.model.VirtualCard
import com.example.reminders.ExpiryCalculator
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.WarmAmber
import com.example.util.CurrencyFormatter
import kotlin.math.abs

enum class CardTiltGestureMode {
  ALL,
  HORIZONTAL_ONLY,
  VERTICAL_ONLY,
  NONE,
}

@Composable
fun VirtualCard3D(
  card: VirtualCard,
  isRevealed: Boolean,
  isFlipped: Boolean,
  expiryLeadDays: Int,
  onFlipToggle: () -> Unit,
  modifier: Modifier = Modifier,
  tiltGestureMode: CardTiltGestureMode = CardTiltGestureMode.ALL,
  externalScale: Float = 1f,
  externalRotationY: Float = 0f,
) {
  val density = LocalDensity.current.density

  var targetTiltX by remember { mutableFloatStateOf(0f) }
  var targetTiltY by remember { mutableFloatStateOf(0f) }

  val animatedTiltX by
    animateFloatAsState(
      targetValue = targetTiltX,
      animationSpec = spring(dampingRatio = 0.55f, stiffness = 240f),
      label = "card_tilt_x",
    )
  val animatedTiltY by
    animateFloatAsState(
      targetValue = targetTiltY,
      animationSpec = spring(dampingRatio = 0.55f, stiffness = 240f),
      label = "card_tilt_y",
    )

  val flipAngle by
    animateFloatAsState(
      targetValue = if (isFlipped) 180f else 0f,
      animationSpec =
        spring(
          dampingRatio = Spring.DampingRatioLowBouncy,
          stiffness = Spring.StiffnessLow,
        ),
      label = "card_flip_y",
    )

  val infiniteTransition = rememberInfiniteTransition(label = "card_ambient_shimmer")
  val ambientPhase by
    infiniteTransition.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 5200, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "ambient_phase",
    )

  val totalRotationY = flipAngle + animatedTiltY + externalRotationY
  val normalizedFlip = abs(flipAngle % 360f)
  val showBack = normalizedFlip > 90f && normalizedFlip < 270f

  val cardShape = RoundedCornerShape(24.dp)
  val expiryStatus = ExpiryCalculator.statusForCard(card, expiryLeadDays)

  BoxWithConstraints(
    modifier =
      modifier
        .fillMaxWidth()
        .aspectRatio(1.586f)
        .graphicsLayer {
          cameraDistance = 15f * density
          scaleX = externalScale
          scaleY = externalScale
          rotationX = animatedTiltX
          rotationY = totalRotationY
        }
        .shadow(
          elevation = 22.dp,
          shape = cardShape,
          ambientColor = card.style.accentColor.copy(alpha = 0.45f),
          spotColor = card.style.gradientColors.last().copy(alpha = 0.55f),
        )
        .clip(cardShape)
        .pointerInput(tiltGestureMode) {
          when (tiltGestureMode) {
            CardTiltGestureMode.NONE -> Unit
            CardTiltGestureMode.ALL -> {
              detectDragGestures(
                onDragEnd = {
                  targetTiltX = 0f
                  targetTiltY = 0f
                },
                onDragCancel = {
                  targetTiltX = 0f
                  targetTiltY = 0f
                },
                onDrag = { change, dragAmount ->
                  change.consume()
                  targetTiltY = (targetTiltY + dragAmount.x * 0.14f).coerceIn(-22f, 22f)
                  targetTiltX = (targetTiltX - dragAmount.y * 0.14f).coerceIn(-16f, 16f)
                },
              )
            }
            CardTiltGestureMode.HORIZONTAL_ONLY -> {
              detectHorizontalDragGestures(
                onDragEnd = { targetTiltY = 0f },
                onDragCancel = { targetTiltY = 0f },
                onHorizontalDrag = { change, dragAmount ->
                  change.consume()
                  targetTiltY = (targetTiltY + dragAmount * 0.16f).coerceIn(-22f, 22f)
                },
              )
            }
            CardTiltGestureMode.VERTICAL_ONLY -> {
              detectVerticalDragGestures(
                onDragEnd = { targetTiltX = 0f },
                onDragCancel = { targetTiltX = 0f },
                onVerticalDrag = { change, dragAmount ->
                  change.consume()
                  targetTiltX = (targetTiltX - dragAmount * 0.16f).coerceIn(-16f, 16f)
                },
              )
            }
          }
        }
        .pointerInput(Unit) { detectTapGestures(onTap = { onFlipToggle() }) }
  ) {
    if (!showBack) {
      CardFrontFace(
        card = card,
        isRevealed = isRevealed,
        expiryStatus = expiryStatus,
        tiltX = animatedTiltX,
        tiltY = animatedTiltY,
        ambientPhase = ambientPhase,
      )
    } else {
      Box(
        modifier =
          Modifier.fillMaxSize().graphicsLayer {
            rotationY = 180f
          }
      ) {
        CardBackFace(
          card = card,
          isRevealed = isRevealed,
          tiltX = animatedTiltX,
          tiltY = animatedTiltY,
          ambientPhase = ambientPhase,
        )
      }
    }
  }
}

@Composable
private fun CardFrontFace(
  card: VirtualCard,
  isRevealed: Boolean,
  expiryStatus: ExpiryStatus,
  tiltX: Float,
  tiltY: Float,
  ambientPhase: Float,
) {
  val cardShape = RoundedCornerShape(24.dp)
  val sheenShift = (tiltY / 22f) * 0.35f + (ambientPhase - 0.5f) * 0.35f
  val verticalShift = (tiltX / 16f) * 0.3f

  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(
          brush =
            Brush.linearGradient(
              colors = card.style.gradientColors,
              start = Offset(0f, 0f),
              end = Offset(1100f, 750f),
            )
        )
        .border(
          width = 1.2.dp,
          brush =
            Brush.linearGradient(
              colors =
                listOf(
                  Color.White.copy(alpha = 0.55f),
                  card.style.accentColor.copy(alpha = 0.35f),
                  Color.White.copy(alpha = 0.12f),
                  Color.White.copy(alpha = 0.45f),
                )
            ),
          shape = cardShape,
        )
  ) {
    // Geometric holographic waves + dynamic specular foil reflection
    Canvas(modifier = Modifier.fillMaxSize()) {
      val w = size.width
      val h = size.height

      // Dynamic diagonal specular light sweep
      val sweepStart = Offset(w * (-0.2f + sheenShift), h * (-0.1f + verticalShift))
      val sweepEnd = Offset(w * (1.1f + sheenShift), h * (1.1f + verticalShift))
      drawRect(
        brush =
          Brush.linearGradient(
            colors =
              listOf(
                Color.Transparent,
                card.style.sheenColors[0].copy(alpha = 0.24f),
                card.style.sheenColors[1].copy(alpha = 0.32f),
                card.style.sheenColors[2].copy(alpha = 0.18f),
                Color.Transparent,
              ),
            start = sweepStart,
            end = sweepEnd,
          )
      )

      // Subtle concentric security wave rings
      val ringCenter = Offset(w * 0.88f + tiltY * 2f, h * 0.22f - tiltX * 2f)
      for (i in 1..5) {
        drawCircle(
          color = Color.White.copy(alpha = 0.06f),
          radius = w * (0.14f * i),
          center = ringCenter,
          style = Stroke(width = 1.5f),
        )
      }

      // Soft bottom-left glow orb
      drawCircle(
        brush =
          Brush.radialGradient(
            colors = listOf(card.style.accentColor.copy(alpha = 0.26f), Color.Transparent),
            center = Offset(w * 0.15f, h * 0.9f),
            radius = w * 0.5f,
          ),
        radius = w * 0.5f,
        center = Offset(w * 0.15f, h * 0.9f),
      )
    }

    Column(
      modifier = Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 18.dp),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      // Top row: Nickname, status badges, and Card Network
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.weight(1f),
        ) {
          if (card.isPinned) {
            Surface(
              color = ElectricCyan.copy(alpha = 0.25f),
              shape = RoundedCornerShape(50),
            ) {
              Icon(
                imageVector = Icons.Rounded.PushPin,
                contentDescription = "Pinned card",
                tint = Color.White,
                modifier = Modifier.padding(5.dp).size(13.dp),
              )
            }
          }
          Text(
            text = card.nickname.ifBlank { "Virtual Card" },
            style =
              MaterialTheme.typography.titleMedium.copy(
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                color = Color.White,
              ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          if (expiryStatus != ExpiryStatus.HEALTHY) {
            val badgeBg =
              if (expiryStatus == ExpiryStatus.EXPIRED) CrimsonAlert.copy(alpha = 0.9f)
              else WarmAmber.copy(alpha = 0.92f)
            val badgeFg =
              if (expiryStatus == ExpiryStatus.EXPIRED) Color.White else Color(0xFF1F1600)
            Surface(
              color = badgeBg,
              shape = RoundedCornerShape(50),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
              ) {
                Icon(
                  imageVector =
                    if (expiryStatus == ExpiryStatus.EXPIRED) Icons.Rounded.WarningAmber
                    else Icons.Rounded.NotificationsActive,
                  contentDescription = null,
                  tint = badgeFg,
                  modifier = Modifier.size(11.dp),
                )
                Text(
                  text = if (expiryStatus == ExpiryStatus.EXPIRED) "EXPIRED" else "EXPIRING",
                  fontSize = 9.sp,
                  fontWeight = FontWeight.ExtraBold,
                  color = badgeFg,
                )
              }
            }
          }
        }
        NetworkBadge(network = card.network)
      }

      // Middle row: EMV Chip + Contactless NFC Waves
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        EmvChipCanvas(isGold = card.style.isGoldChip)
        ContactlessWavesCanvas()
        Spacer(modifier = Modifier.weight(1f))
        Surface(
          color = Color.White.copy(alpha = 0.16f),
          shape = RoundedCornerShape(50),
        ) {
          Text(
            text = card.category.label.uppercase(),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp,
            color = Color.White.copy(alpha = 0.92f),
          )
        }
      }

      // Embossed Monospace Card Number
      Text(
        text = if (isRevealed) card.formattedFullNumber else card.maskedNumber,
        style =
          MaterialTheme.typography.titleLarge.copy(
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 19.sp,
            letterSpacing = 1.6.sp,
            color = Color.White,
          ),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )

      // Bottom row: Cardholder & Expiry
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "CARD HOLDER",
            fontSize = 9.sp,
            letterSpacing = 1.sp,
            color = Color.White.copy(alpha = 0.68f),
          )
          Text(
            text = card.holderName.ifBlank { "CARD HOLDER" }.uppercase(),
            fontFamily = SpaceGroteskFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(horizontalAlignment = Alignment.End) {
          Text(
            text = "VALID THRU",
            fontSize = 9.sp,
            letterSpacing = 1.sp,
            color = Color.White.copy(alpha = 0.68f),
          )
          Text(
            text = card.formattedExpiry,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            color =
              when (expiryStatus) {
                ExpiryStatus.EXPIRED -> Color(0xFFFCA5A5)
                ExpiryStatus.EXPIRING_SOON -> Color(0xFFFDE68A)
                ExpiryStatus.HEALTHY -> Color.White
              },
          )
        }
      }
    }

    // Frosted Frozen Overlay
    if (card.isFrozen) {
      Box(
        modifier =
          Modifier.fillMaxSize()
            .background(
              Brush.verticalGradient(
                listOf(
                  Color(0xBB0F172A),
                  Color(0xCC0C4A6E),
                )
              )
            ),
        contentAlignment = Alignment.Center,
      ) {
        Surface(
          color = Color.White.copy(alpha = 0.16f),
          shape = RoundedCornerShape(50),
          modifier = Modifier.border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(50)),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.AcUnit,
              contentDescription = "Frozen",
              tint = Color(0xFFBAE6FD),
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = "CARD FROZEN",
              fontFamily = SpaceGroteskFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 13.sp,
              letterSpacing = 1.2.sp,
              color = Color.White,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun CardBackFace(
  card: VirtualCard,
  isRevealed: Boolean,
  tiltX: Float,
  tiltY: Float,
  ambientPhase: Float,
) {
  val cardShape = RoundedCornerShape(24.dp)

  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(
          brush =
            Brush.linearGradient(
              colors = card.style.gradientColors.reversed(),
              start = Offset(0f, 0f),
              end = Offset(1100f, 750f),
            )
        )
        .border(
          width = 1.2.dp,
          color = Color.White.copy(alpha = 0.35f),
          shape = cardShape,
        )
  ) {
    // Specular sheen on back too
    Canvas(modifier = Modifier.fillMaxSize()) {
      val w = size.width
      val h = size.height
      val shift = (tiltY / 22f) * 0.3f + (ambientPhase - 0.5f) * 0.3f
      drawRect(
        brush =
          Brush.linearGradient(
            colors =
              listOf(
                Color.Transparent,
                Color.White.copy(alpha = 0.12f),
                card.style.accentColor.copy(alpha = 0.16f),
                Color.Transparent,
              ),
            start = Offset(w * shift, 0f),
            end = Offset(w * (0.9f + shift), h),
          )
      )
    }

    Column(modifier = Modifier.fillMaxSize()) {
      Spacer(modifier = Modifier.height(18.dp))
      // Magnetic Stripe
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .height(42.dp)
            .background(
              Brush.horizontalGradient(
                listOf(Color(0xFF09090B), Color(0xFF27272A), Color(0xFF09090B))
              )
            )
      )

      Spacer(modifier = Modifier.height(14.dp))

      // Signature Strip + CVV Security Box
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Box(
          modifier =
            Modifier.weight(1f)
              .height(36.dp)
              .clip(RoundedCornerShape(6.dp))
              .background(Color(0xFFE2E8F0)),
          contentAlignment = Alignment.CenterStart,
        ) {
          Canvas(modifier = Modifier.fillMaxSize()) {
            val step = 12f
            var x = 0f
            while (x < size.width) {
              drawLine(
                color = Color(0xFFCBD5E1),
                start = Offset(x, 0f),
                end = Offset(x + 14f, size.height),
                strokeWidth = 2f,
              )
              x += step
            }
          }
          Text(
            text = card.holderName.ifBlank { "AUTHORIZED SIGNATURE" },
            modifier = Modifier.padding(horizontal = 10.dp),
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = Color(0xFF334155),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        // CVV Box
        Surface(
          color = Color.White,
          shape = RoundedCornerShape(8.dp),
        ) {
          Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Text(
              text = "CVV",
              fontSize = 8.sp,
              fontWeight = FontWeight.Bold,
              color = Color(0xFF64748B),
            )
            Text(
              text = if (isRevealed) card.cvv.ifBlank { "---" } else "•••",
              fontFamily = JetBrainsMonoFamily,
              fontWeight = FontWeight.ExtraBold,
              fontSize = 14.sp,
              color = Color(0xFF0F172A),
            )
          }
        }
      }

      Spacer(modifier = Modifier.weight(1f))

      // Holographic Seal + Limit Summary + Tap to Flip hint
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          HolographicSealCanvas(accent = card.style.accentColor, tiltX = tiltX, tiltY = tiltY)
          Column {
            Text(
              text = "VIRTUAL CARD • VCW",
              fontSize = 9.sp,
              fontWeight = FontWeight.Bold,
              letterSpacing = 0.9.sp,
              color = Color.White.copy(alpha = 0.8f),
            )
            val limitText =
              if (card.spendingLimit > 0.0) {
                "Left: ${CurrencyFormatter.formatLkr(card.remainingLimit)} / ${CurrencyFormatter.formatLkr(card.spendingLimit)}"
              } else {
                "Offline Keystore Encrypted"
              }
            Text(
              text = limitText,
              fontSize = 11.sp,
              color = Color.White.copy(alpha = 0.72f),
            )
          }
        }

        Surface(
          color = Color.White.copy(alpha = 0.16f),
          shape = RoundedCornerShape(50),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Lock,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(11.dp),
            )
            Text(
              text = if (isRevealed) "UNLOCKED" else "PROTECTED",
              fontSize = 9.sp,
              fontWeight = FontWeight.Bold,
              color = Color.White,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun EmvChipCanvas(isGold: Boolean) {
  val baseColors =
    if (isGold) listOf(Color(0xFFFDE68A), Color(0xFFF59E0B), Color(0xFFD97706))
    else listOf(Color(0xFFF8FAFC), Color(0xFFCBD5E1), Color(0xFF94A3B8))

  Canvas(modifier = Modifier.size(width = 44.dp, height = 32.dp)) {
    val w = size.width
    val h = size.height
    drawRoundRect(
      brush = Brush.linearGradient(baseColors),
      cornerRadius = CornerRadius(12f, 12f),
    )
    drawRoundRect(
      color = Color(0x66000000),
      cornerRadius = CornerRadius(12f, 12f),
      style = Stroke(width = 1.5f),
    )
    val lineColor = Color(0x88332200)
    // Chip contact lines
    drawLine(lineColor, Offset(w * 0.34f, 0f), Offset(w * 0.34f, h), strokeWidth = 1.5f)
    drawLine(lineColor, Offset(w * 0.66f, 0f), Offset(w * 0.66f, h), strokeWidth = 1.5f)
    drawLine(lineColor, Offset(0f, h * 0.36f), Offset(w * 0.34f, h * 0.36f), strokeWidth = 1.5f)
    drawLine(lineColor, Offset(0f, h * 0.68f), Offset(w * 0.34f, h * 0.68f), strokeWidth = 1.5f)
    drawLine(lineColor, Offset(w * 0.66f, h * 0.36f), Offset(w, h * 0.36f), strokeWidth = 1.5f)
    drawLine(lineColor, Offset(w * 0.66f, h * 0.68f), Offset(w, h * 0.68f), strokeWidth = 1.5f)
    drawRoundRect(
      color = lineColor,
      topLeft = Offset(w * 0.34f, h * 0.25f),
      size = Size(w * 0.32f, h * 0.5f),
      cornerRadius = CornerRadius(4f, 4f),
      style = Stroke(width = 1.5f),
    )
  }
}

@Composable
private fun ContactlessWavesCanvas() {
  Canvas(modifier = Modifier.size(22.dp)) {
    val cx = size.width * 0.2f
    val cy = size.height * 0.5f
    for (i in 1..3) {
      val radius = size.width * (0.22f * i)
      drawArc(
        color = Color.White.copy(alpha = 0.85f),
        startAngle = -45f,
        sweepAngle = 90f,
        useCenter = false,
        topLeft = Offset(cx - radius, cy - radius),
        size = Size(radius * 2, radius * 2),
        style = Stroke(width = 2.6f, cap = StrokeCap.Round),
      )
    }
  }
}

@Composable
private fun HolographicSealCanvas(accent: Color, tiltX: Float, tiltY: Float) {
  Canvas(modifier = Modifier.size(34.dp)) {
    val shiftX = tiltY * 0.4f
    val shiftY = tiltX * 0.4f
    drawCircle(
      brush =
        Brush.sweepGradient(
          colors = listOf(accent, Color(0xFF67E8F9), Color(0xFFF0ABFC), Color(0xFFFDE047), accent),
          center = Offset(size.width / 2f + shiftX, size.height / 2f + shiftY),
        ),
      radius = size.minDimension / 2f,
    )
    drawCircle(
      color = Color.White.copy(alpha = 0.65f),
      radius = size.minDimension / 2f,
      style = Stroke(width = 1.5f),
    )
    val p = Path().apply {
      moveTo(size.width * 0.5f, size.height * 0.18f)
      lineTo(size.width * 0.82f, size.height * 0.5f)
      lineTo(size.width * 0.5f, size.height * 0.82f)
      lineTo(size.width * 0.18f, size.height * 0.5f)
      close()
    }
    drawPath(p, color = Color.White.copy(alpha = 0.7f), style = Stroke(width = 1.5f))
  }
}

@Composable
fun NetworkBadge(network: CardNetwork) {
  when (network) {
    CardNetwork.MASTERCARD -> {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
          modifier =
            Modifier.size(22.dp)
              .clip(CircleShape)
              .background(Color(0xFFEB001B).copy(alpha = 0.9f))
        )
        Box(
          modifier =
            Modifier.padding(start = 0.dp)
              .graphicsLayer { translationX = -8f }
              .size(22.dp)
              .clip(CircleShape)
              .background(Color(0xFFF79E1B).copy(alpha = 0.88f))
        )
      }
    }
    else -> {
      Surface(
        color = Color.White.copy(alpha = 0.18f),
        shape = RoundedCornerShape(8.dp),
      ) {
        Text(
          text = network.badgeCode,
          modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
          fontFamily = SpaceGroteskFamily,
          fontWeight = FontWeight.ExtraBold,
          fontSize = 12.sp,
          letterSpacing = 0.8.sp,
          color = Color.White,
        )
      }
    }
  }
}
