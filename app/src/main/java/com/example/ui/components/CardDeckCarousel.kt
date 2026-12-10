package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.VirtualCard
import kotlin.math.absoluteValue
import kotlinx.coroutines.launch

@Composable
fun CardDeckCarousel(
  cards: List<VirtualCard>,
  pagerState: PagerState,
  revealedCardIds: Set<Long>,
  flippedCardIds: Set<Long>,
  expiryLeadDays: Int,
  onFlipCard: (Long) -> Unit,
  modifier: Modifier = Modifier,
) {
  val scope = rememberCoroutineScope()

  Column(
    modifier = modifier.fillMaxWidth(),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    HorizontalPager(
      state = pagerState,
      userScrollEnabled = true,
      contentPadding = PaddingValues(horizontal = 26.dp),
      pageSpacing = 14.dp,
      modifier = Modifier.fillMaxWidth().testTag("card_deck_pager"),
    ) { page ->
      val card = cards[page]
      val pageOffset =
        ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction)
      val absOffset = pageOffset.absoluteValue.coerceIn(0f, 1f)
      val scale = 1f - (absOffset * 0.10f)
      val coverflowTiltY = pageOffset * -16f

      VirtualCard3D(
        card = card,
        isRevealed = revealedCardIds.contains(card.id),
        isFlipped = flippedCardIds.contains(card.id),
        expiryLeadDays = expiryLeadDays,
        onFlipToggle = { onFlipCard(card.id) },
        tiltGestureMode =
          if (page == pagerState.currentPage) CardTiltGestureMode.VERTICAL_ONLY
          else CardTiltGestureMode.NONE,
        externalScale = scale,
        externalRotationY = coverflowTiltY,
        modifier = Modifier.graphicsLayer { alpha = 1f - (absOffset * 0.25f) },
      )
    }

    Spacer(modifier = Modifier.height(10.dp))

    if (cards.size > 1) {
      Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(
          onClick = {
            val prev = (pagerState.currentPage - 1).coerceAtLeast(0)
            scope.launch { pagerState.animateScrollToPage(prev) }
          },
          enabled = pagerState.currentPage > 0,
          modifier = Modifier.size(36.dp).testTag("carousel_prev_button"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
            contentDescription = "Previous card",
          )
        }

        cards.forEachIndexed { index, card ->
          val selected = index == pagerState.currentPage
          Box(
            modifier =
              Modifier.height(8.dp)
                .width(if (selected) 24.dp else 8.dp)
                .clip(CircleShape)
                .clickable { scope.launch { pagerState.animateScrollToPage(index) } }
                .background(
                  if (selected) card.style.accentColor
                  else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                )
          )
        }

        IconButton(
          onClick = {
            val next = (pagerState.currentPage + 1).coerceAtMost(cards.lastIndex)
            scope.launch { pagerState.animateScrollToPage(next) }
          },
          enabled = pagerState.currentPage < cards.lastIndex,
          modifier = Modifier.size(36.dp).testTag("carousel_next_button"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = "Next card",
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(4.dp))
    Text(
      text = "Swipe left/right to switch • Drag up/down to tilt • Tap to flip",
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.padding(horizontal = 16.dp),
    )
  }
}
