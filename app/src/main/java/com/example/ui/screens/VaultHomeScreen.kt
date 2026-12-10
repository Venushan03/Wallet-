package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.AddCard
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Nfc
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Payment
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.ExpiryStatus
import com.example.data.model.VirtualCard
import com.example.nfc.NfcHardwareState
import com.example.reminders.ExpiryCalculator
import com.example.ui.components.CardDeckCarousel
import com.example.ui.components.CardTiltGestureMode
import com.example.ui.components.VirtualCard3D
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.VaultEmerald
import com.example.ui.theme.WarmAmber
import com.example.ui.viewmodel.ExpirySummary
import com.example.util.CurrencyFormatter

@Composable
fun VaultHomeScreen(
  cards: List<VirtualCard>,
  revealedCardIds: Set<Long>,
  expirySummary: ExpirySummary,
  expiryLeadDays: Int,
  nfcState: NfcHardwareState,
  selectedCardIndex: Int,
  pendingScrollCardId: Long?,
  onClearPendingScroll: () -> Unit,
  onSelectCardIndex: (Int) -> Unit,
  onAddCard: () -> Unit,
  onOpenCardDetail: (Long) -> Unit,
  onOpenExpiryAlerts: () -> Unit,
  onOpenNfcCenter: (Long?) -> Unit,
  onRequestRevealCard: (VirtualCard) -> Unit,
  onHideCard: (Long) -> Unit,
  onCopyCardNumber: (VirtualCard) -> Unit,
  onToggleFreeze: (VirtualCard) -> Unit,
  onTogglePin: (VirtualCard) -> Unit,
  onStartSecurePayment: (VirtualCard) -> Unit,
  onLockVault: () -> Unit,
  modifier: Modifier = Modifier,
) {
  // Default to vertical 3D stack so all added cards appear one below another starting from first card
  var isVerticalFeed by remember { mutableStateOf(true) }
  var flippedCardIds by remember { mutableStateOf(emptySet<Long>()) }
  val listState = rememberLazyListState()

  LaunchedEffect(pendingScrollCardId, cards, isVerticalFeed) {
    if (isVerticalFeed && pendingScrollCardId != null && cards.isNotEmpty()) {
      val targetIdx = cards.indexOfFirst { it.id == pendingScrollCardId }
      if (targetIdx >= 0) {
        listState.animateScrollToItem(targetIdx)
        onSelectCardIndex(targetIdx)
      }
      onClearPendingScroll()
    }
  }

  Column(modifier = modifier.fillMaxSize()) {
    // Top Brand Header: App Logo + "Virtual Card" + Offline & NFC Status
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.weight(1f),
      ) {
        Image(
          painter = painterResource(R.drawable.vcw_launcher_foreground_1796829484588),
          contentDescription = "VCW App Logo",
          contentScale = ContentScale.Crop,
          modifier =
            Modifier.size(42.dp)
              .clip(RoundedCornerShape(12.dp))
              .border(1.2.dp, ElectricCyan.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
              .testTag("header_app_logo"),
        )
        Column {
          Text(
            text = stringResource(R.string.app_full_name),
            style =
              MaterialTheme.typography.titleLarge.copy(
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
              ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.WifiOff,
              contentDescription = null,
              tint = VaultEmerald,
              modifier = Modifier.size(12.dp),
            )
            Text(
              text = "VCW Offline Vault • ${cards.size} cards",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        val nfcIsOn = nfcState == NfcHardwareState.ON
        val nfcColor = if (nfcIsOn) VaultEmerald else CrimsonAlert
        Surface(
          color = nfcColor.copy(alpha = 0.16f),
          shape = RoundedCornerShape(50),
          modifier =
            Modifier.border(1.dp, nfcColor.copy(alpha = 0.55f), RoundedCornerShape(50))
              .clip(RoundedCornerShape(50))
              .clickable { onOpenNfcCenter(null) }
              .testTag("header_nfc_status_badge"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Nfc,
              contentDescription = if (nfcIsOn) "NFC On" else "NFC Off",
              tint = nfcColor,
              modifier = Modifier.size(15.dp),
            )
            Text(
              text = "NFC",
              fontFamily = SpaceGroteskFamily,
              fontWeight = FontWeight.ExtraBold,
              fontSize = 11.sp,
              color = nfcColor,
            )
          }
        }

        if (cards.isNotEmpty()) {
          IconButton(
            onClick = { isVerticalFeed = !isVerticalFeed },
            modifier = Modifier.testTag("toggle_view_mode_button"),
          ) {
            Icon(
              imageVector =
                if (isVerticalFeed) Icons.Rounded.ViewCarousel else Icons.Rounded.ViewAgenda,
              contentDescription =
                if (isVerticalFeed) "Switch to 3D carousel" else "Switch to vertical 3D cards",
              tint = MaterialTheme.colorScheme.onSurface,
            )
          }
        }
        IconButton(
          onClick = onLockVault,
          modifier = Modifier.testTag("lock_vault_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Lock,
            contentDescription = "Lock Vault",
            tint = MaterialTheme.colorScheme.primary,
          )
        }
      }
    }

    // Expiry Alert Strip when any card is expired or expiring soon
    if (expirySummary.alertCount > 0) {
      val hasExpired = expirySummary.expiredCards.isNotEmpty()
      Surface(
        color =
          if (hasExpired) CrimsonAlert.copy(alpha = 0.16f)
          else WarmAmber.copy(alpha = 0.16f),
        shape = RoundedCornerShape(16.dp),
        modifier =
          Modifier.fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp)
            .border(
              1.dp,
              if (hasExpired) CrimsonAlert.copy(alpha = 0.45f) else WarmAmber.copy(alpha = 0.45f),
              RoundedCornerShape(16.dp),
            )
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onOpenExpiryAlerts)
            .testTag("expiry_alert_banner"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.NotificationsActive,
            contentDescription = null,
            tint = if (hasExpired) CrimsonAlert else WarmAmber,
            modifier = Modifier.size(20.dp),
          )
          Text(
            text =
              buildString {
                if (expirySummary.expiredCards.isNotEmpty()) {
                  append("${expirySummary.expiredCards.size} expired")
                }
                if (expirySummary.expiringSoonCards.isNotEmpty()) {
                  if (isNotEmpty()) append(" • ")
                  append("${expirySummary.expiringSoonCards.size} expiring soon")
                }
                append(" — Tap to review reminders")
              },
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
          )
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp),
          )
        }
      }
    }

    if (cards.isEmpty()) {
      EmptyVaultView(
        onAddCard = onAddCard,
        modifier = Modifier.weight(1f),
      )
    } else {
      AnimatedContent(
        targetState = isVerticalFeed,
        modifier = Modifier.weight(1f),
        label = "vertical_carousel_transition",
      ) { verticalFeed ->
        if (verticalFeed) {
          // Vertical 3D Card Wallet: all added cards shown in 3D one below another
          LazyColumn(
            state = listState,
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 98.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier.fillMaxSize().testTag("vertical_cards_list"),
          ) {
            itemsIndexed(cards, key = { _, card -> card.id }) { index, card ->
              val isRevealed = revealedCardIds.contains(card.id)
              val isFlipped = flippedCardIds.contains(card.id)
              val expiryStatus = ExpiryCalculator.statusForCard(card, expiryLeadDays)
              val expiryLabel =
                ExpiryCalculator.formatRemainingLabel(card.expiryMonth, card.expiryYear)

              Column(
                modifier =
                  Modifier.fillMaxWidth()
                    .animateItem()
                    .testTag("front_card_item_${card.id}"),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f),
                  ) {
                    if (card.isPinned) {
                      Surface(
                        color = ElectricCyan.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(50),
                      ) {
                        Row(
                          modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                          verticalAlignment = Alignment.CenterVertically,
                          horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                          Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = "Pinned",
                            tint = ElectricCyan,
                            modifier = Modifier.size(11.dp),
                          )
                          Text(
                            text = "PINNED",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = ElectricCyan,
                          )
                        }
                      }
                    }
                    Text(
                      text = "Card ${index + 1} • ${card.nickname}",
                      style = MaterialTheme.typography.labelLarge,
                      color = MaterialTheme.colorScheme.onBackground,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                  Spacer(modifier = Modifier.width(8.dp))
                  Surface(
                    color =
                      when (expiryStatus) {
                        ExpiryStatus.EXPIRED -> CrimsonAlert.copy(alpha = 0.18f)
                        ExpiryStatus.EXPIRING_SOON -> WarmAmber.copy(alpha = 0.18f)
                        ExpiryStatus.HEALTHY -> VaultEmerald.copy(alpha = 0.16f)
                      },
                    shape = RoundedCornerShape(50),
                  ) {
                    Text(
                      text = expiryLabel,
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                      style = MaterialTheme.typography.labelSmall,
                      color =
                        when (expiryStatus) {
                          ExpiryStatus.EXPIRED -> CrimsonAlert
                          ExpiryStatus.EXPIRING_SOON -> WarmAmber
                          ExpiryStatus.HEALTHY -> VaultEmerald
                        },
                    )
                  }
                }

                VirtualCard3D(
                  card = card,
                  isRevealed = isRevealed,
                  isFlipped = isFlipped,
                  expiryLeadDays = expiryLeadDays,
                  onFlipToggle = {
                    flippedCardIds =
                      if (flippedCardIds.contains(card.id)) flippedCardIds - card.id
                      else flippedCardIds + card.id
                  },
                  tiltGestureMode = CardTiltGestureMode.HORIZONTAL_ONLY,
                )

                // Horizontally scrollable quick actions row so every option is easily reachable
                Surface(
                  color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
                  shape = RoundedCornerShape(16.dp),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Row(
                    modifier =
                      Modifier.fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .testTag("card_actions_row_${card.id}"),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    InlineCardAction(
                      icon = if (isRevealed) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                      label = if (isRevealed) "Hide" else "Reveal",
                      tint = MaterialTheme.colorScheme.primary,
                      onClick = {
                        if (isRevealed) onHideCard(card.id) else onRequestRevealCard(card)
                      },
                    )
                    InlineCardAction(
                      icon = Icons.Rounded.Flip,
                      label = "Flip",
                      tint = card.style.accentColor,
                      onClick = {
                        flippedCardIds =
                          if (flippedCardIds.contains(card.id)) flippedCardIds - card.id
                          else flippedCardIds + card.id
                      },
                    )
                    InlineCardAction(
                      icon = Icons.Rounded.Nfc,
                      label = "NFC Pay",
                      tint = if (nfcState == NfcHardwareState.ON) VaultEmerald else CrimsonAlert,
                      onClick = { onOpenNfcCenter(card.id) },
                    )
                    InlineCardAction(
                      icon = Icons.Rounded.Payment,
                      label = "Pay",
                      tint = VaultEmerald,
                      onClick = { onStartSecurePayment(card) },
                    )
                    InlineCardAction(
                      icon = Icons.Rounded.PushPin,
                      label = if (card.isPinned) "Unpin" else "Pin",
                      tint = if (card.isPinned) ElectricCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                      onClick = { onTogglePin(card) },
                    )
                    InlineCardAction(
                      icon = Icons.Rounded.AcUnit,
                      label = if (card.isFrozen) "Unfreeze" else "Freeze",
                      tint = if (card.isFrozen) WarmAmber else MaterialTheme.colorScheme.tertiary,
                      onClick = { onToggleFreeze(card) },
                    )
                    InlineCardAction(
                      icon = Icons.Rounded.Settings,
                      label = "Manage",
                      tint = MaterialTheme.colorScheme.onSurfaceVariant,
                      onClick = { onOpenCardDetail(card.id) },
                    )
                  }
                }
              }
            }
          }
        } else {
          // Horizontal 3D Carousel View
          val safeInitial = selectedCardIndex.coerceIn(0, (cards.size - 1).coerceAtLeast(0))
          val pagerState = rememberPagerState(initialPage = safeInitial, pageCount = { cards.size })

          LaunchedEffect(pagerState.currentPage, cards.size) {
            if (cards.isNotEmpty()) {
              onSelectCardIndex(pagerState.currentPage.coerceIn(0, cards.lastIndex))
            }
          }

          LaunchedEffect(pendingScrollCardId, cards) {
            if (pendingScrollCardId != null && cards.isNotEmpty()) {
              val targetIdx = cards.indexOfFirst { it.id == pendingScrollCardId }
              if (targetIdx >= 0) {
                pagerState.animateScrollToPage(targetIdx)
              }
              onClearPendingScroll()
            }
          }

          val activeCard = cards[pagerState.currentPage.coerceIn(0, cards.lastIndex)]
          val isRevealed = revealedCardIds.contains(activeCard.id)
          val isFlipped = flippedCardIds.contains(activeCard.id)
          val expiryLabel =
            ExpiryCalculator.formatRemainingLabel(activeCard.expiryMonth, activeCard.expiryYear)
          val expiryStatus = ExpiryCalculator.statusForCard(activeCard, expiryLeadDays)

          Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
          ) {
            Spacer(modifier = Modifier.height(8.dp))
            CardDeckCarousel(
              cards = cards,
              pagerState = pagerState,
              revealedCardIds = revealedCardIds,
              flippedCardIds = flippedCardIds,
              expiryLeadDays = expiryLeadDays,
              onFlipCard = { id ->
                flippedCardIds =
                  if (flippedCardIds.contains(id)) flippedCardIds - id else flippedCardIds + id
              },
            )

            Spacer(modifier = Modifier.height(14.dp))

            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .horizontalScroll(rememberScrollState())
                  .padding(horizontal = 20.dp),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              QuickActionTile(
                icon = if (isRevealed) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                label = if (isRevealed) "Hide" else "Reveal",
                accent = MaterialTheme.colorScheme.primary,
                onClick = {
                  if (isRevealed) onHideCard(activeCard.id) else onRequestRevealCard(activeCard)
                },
                modifier = Modifier.width(82.dp).testTag("action_reveal_button"),
              )
              QuickActionTile(
                icon = Icons.Rounded.Flip,
                label = if (isFlipped) "Front" else "Flip 3D",
                accent = activeCard.style.accentColor,
                onClick = {
                  flippedCardIds =
                    if (flippedCardIds.contains(activeCard.id)) flippedCardIds - activeCard.id
                    else flippedCardIds + activeCard.id
                },
                modifier = Modifier.width(82.dp).testTag("action_flip_button"),
              )
              QuickActionTile(
                icon = Icons.Rounded.Nfc,
                label = "NFC Pay",
                accent = if (nfcState == NfcHardwareState.ON) VaultEmerald else CrimsonAlert,
                onClick = { onOpenNfcCenter(activeCard.id) },
                modifier = Modifier.width(82.dp).testTag("action_nfc_button"),
              )
              QuickActionTile(
                icon = Icons.Rounded.Payment,
                label = "Pay",
                accent = VaultEmerald,
                onClick = { onStartSecurePayment(activeCard) },
                modifier = Modifier.width(82.dp).testTag("action_pay_button"),
              )
              QuickActionTile(
                icon = Icons.Rounded.PushPin,
                label = if (activeCard.isPinned) "Unpin" else "Pin",
                accent = if (activeCard.isPinned) ElectricCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                onClick = { onTogglePin(activeCard) },
                modifier = Modifier.width(82.dp).testTag("action_pin_button"),
              )
              QuickActionTile(
                icon = Icons.Rounded.AcUnit,
                label = if (activeCard.isFrozen) "Unfreeze" else "Freeze",
                accent = if (activeCard.isFrozen) WarmAmber else MaterialTheme.colorScheme.tertiary,
                onClick = { onToggleFreeze(activeCard) },
                modifier = Modifier.width(82.dp).testTag("action_freeze_button"),
              )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Card(
              colors =
                CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
              shape = RoundedCornerShape(22.dp),
              modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            ) {
              Column(modifier = Modifier.padding(18.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = activeCard.nickname,
                      style = MaterialTheme.typography.titleMedium,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text = "${activeCard.network.displayName} • ${activeCard.category.label}",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  Surface(
                    color =
                      when (expiryStatus) {
                        ExpiryStatus.EXPIRED -> CrimsonAlert.copy(alpha = 0.18f)
                        ExpiryStatus.EXPIRING_SOON -> WarmAmber.copy(alpha = 0.18f)
                        ExpiryStatus.HEALTHY -> VaultEmerald.copy(alpha = 0.18f)
                      },
                    shape = RoundedCornerShape(50),
                  ) {
                    Text(
                      text = expiryLabel,
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                      style = MaterialTheme.typography.labelMedium,
                      color =
                        when (expiryStatus) {
                          ExpiryStatus.EXPIRED -> CrimsonAlert
                          ExpiryStatus.EXPIRING_SOON -> WarmAmber
                          ExpiryStatus.HEALTHY -> VaultEmerald
                        },
                    )
                  }
                }

                if (activeCard.spendingLimit > 0.0) {
                  Spacer(modifier = Modifier.height(14.dp))
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Text(
                      text = "Monthly Virtual Limit",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                      text =
                        "${CurrencyFormatter.formatLkr(activeCard.spentAmount)} / ${CurrencyFormatter.formatLkr(activeCard.spendingLimit)}",
                      style =
                        MaterialTheme.typography.labelMedium.copy(
                          fontFamily = JetBrainsMonoFamily,
                        ),
                    )
                  }
                  Spacer(modifier = Modifier.height(6.dp))
                  LinearProgressIndicator(
                    progress = { activeCard.spendProgress },
                    modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape),
                    color = activeCard.style.accentColor,
                    trackColor = MaterialTheme.colorScheme.surface,
                  )
                }

                Spacer(modifier = Modifier.height(14.dp))
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  OutlinedButton(
                    onClick = { onCopyCardNumber(activeCard) },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("copy_card_number_button"),
                    shape = RoundedCornerShape(14.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.ContentCopy,
                      contentDescription = null,
                      modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Copy Number", maxLines = 1)
                  }
                  Button(
                    onClick = { onOpenCardDetail(activeCard.id) },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("manage_card_button"),
                    shape = RoundedCornerShape(14.dp),
                  ) {
                    Text("Manage Card", maxLines = 1)
                  }
                }
              }
            }

            Spacer(modifier = Modifier.height(92.dp))
          }
        }
      }
    }
  }
}

@Composable
private fun InlineCardAction(
  icon: ImageVector,
  label: String,
  tint: Color,
  onClick: () -> Unit,
) {
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier =
      Modifier.clip(RoundedCornerShape(12.dp))
        .clickable(onClick = onClick)
        .padding(horizontal = 10.dp, vertical = 8.dp),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = label,
      tint = tint,
      modifier = Modifier.size(19.dp),
    )
    Spacer(modifier = Modifier.height(2.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurface,
      maxLines = 1,
    )
  }
}

@Composable
private fun QuickActionTile(
  icon: ImageVector,
  label: String,
  accent: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = MaterialTheme.colorScheme.surfaceVariant,
    shape = RoundedCornerShape(16.dp),
    modifier = modifier.height(74.dp).clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick),
  ) {
    Column(
      modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = 10.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = accent,
        modifier = Modifier.size(22.dp),
      )
      Spacer(modifier = Modifier.height(5.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun EmptyVaultView(
  onAddCard: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier.fillMaxWidth().padding(horizontal = 28.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .height(178.dp)
          .background(
            Brush.linearGradient(
              listOf(
                ElectricCyan.copy(alpha = 0.16f),
                MaterialTheme.colorScheme.surfaceVariant,
                VaultEmerald.copy(alpha = 0.16f),
              )
            ),
            shape = RoundedCornerShape(24.dp),
          )
          .border(
            width = 1.5.dp,
            brush = Brush.linearGradient(listOf(ElectricCyan.copy(alpha = 0.5f), VaultEmerald.copy(alpha = 0.5f))),
            shape = RoundedCornerShape(24.dp),
          )
          .padding(22.dp),
    ) {
      Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Rounded.CreditCard,
            contentDescription = null,
            tint = ElectricCyan,
            modifier = Modifier.size(30.dp),
          )
          Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = RoundedCornerShape(50),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Shield,
                contentDescription = null,
                tint = VaultEmerald,
                modifier = Modifier.size(13.dp),
              )
              Text("VCW READY", style = MaterialTheme.typography.labelSmall)
            }
          }
        }
        Column {
          Text(
            text = "Your Offline 3D Vault is Empty",
            style = MaterialTheme.typography.titleLarge.copy(fontFamily = SpaceGroteskFamily),
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = "Add a virtual card with colorful 3D finishes, biometric reveal protection, and automatic expiry reminders.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(22.dp))
    Button(
      onClick = onAddCard,
      modifier = Modifier.fillMaxWidth().height(54.dp).testTag("empty_add_card_button"),
      shape = RoundedCornerShape(16.dp),
    ) {
      Icon(imageVector = Icons.Rounded.AddCard, contentDescription = null)
      Spacer(modifier = Modifier.width(8.dp))
      Text("Add Your First Virtual Card", style = MaterialTheme.typography.labelLarge)
    }
  }
}
