package com.example

import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.nfc.NfcAdapter
import android.os.Build
import android.os.Bundle
import android.os.PersistableBundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCard
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Payment
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.model.PaymentRecord
import com.example.data.model.VirtualCard
import com.example.data.security.BiometricAvailability
import com.example.data.security.BiometricHelper
import com.example.nfc.NfcStatusManager
import com.example.ui.components.CardMintCelebrationOverlay
import com.example.ui.components.VaultAuthSheet
import com.example.ui.screens.AddEditCardScreen
import com.example.ui.screens.CardDetailScreen
import com.example.ui.screens.ExpiryAlertsScreen
import com.example.ui.screens.NfcCenterSheet
import com.example.ui.screens.PaymentsScreen
import com.example.ui.screens.SecurePaymentSheet
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.VaultHomeScreen
import com.example.ui.screens.VaultLockScreen
import com.example.ui.theme.VcwTheme
import com.example.ui.viewmodel.VaultViewModel
import com.example.util.CurrencyFormatter
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

const val ROUTE_VAULT = "vault_home"
const val ROUTE_PAYMENTS = "payments"
const val ROUTE_EXPIRY = "expiry_alerts"
const val ROUTE_SETTINGS = "settings"
const val ROUTE_ADD_CARD = "add_card"
const val ROUTE_EDIT_CARD = "edit_card/{cardId}"
const val ROUTE_CARD_DETAIL = "card_detail/{cardId}"

private sealed class PendingAuthAction {
  data class RevealCard(val cardId: Long) : PendingAuthAction()
  data class CopySensitive(val label: String, val value: String) : PendingAuthAction()
  data class ArmNfcTap(val card: VirtualCard) : PendingAuthAction()
  data class AuthorizePayment(
    val card: VirtualCard,
    val merchant: String,
    val amount: Double,
    val category: String,
    val paymentChannel: String = "Virtual Card Pay",
    val onResult: (Result<PaymentRecord>) -> Unit,
  ) : PendingAuthAction()
}

private data class NavTabItem(
  val route: String,
  val label: String,
  val icon: ImageVector,
  val testTag: String,
)

class MainActivity : FragmentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    // Prevent screenshots, screen recording, and card previews in Recent Apps
    window.setFlags(
      WindowManager.LayoutParams.FLAG_SECURE,
      WindowManager.LayoutParams.FLAG_SECURE,
    )
    enableEdgeToEdge()
    val startTab = intent?.getStringExtra("open_tab")
    setContent {
      val vaultViewModel: VaultViewModel = viewModel()
      val settings by vaultViewModel.settings.collectAsStateWithLifecycle()
      val isUnlocked by vaultViewModel.isUnlocked.collectAsStateWithLifecycle()
      val authError by vaultViewModel.authError.collectAsStateWithLifecycle()

      val lifecycleOwner = LocalLifecycleOwner.current
      DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
          if (event == Lifecycle.Event.ON_STOP) {
            vaultViewModel.onAppBackgrounded()
          }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
      }

      VcwTheme(themeMode = settings.themeMode) {
        Box(
          modifier =
            Modifier.fillMaxSize().pointerInput(Unit) {
              awaitPointerEventScope {
                while (true) {
                  awaitPointerEvent()
                  vaultViewModel.onUserInteraction()
                }
              }
            }
        ) {
          if (!isUnlocked) {
            VaultLockScreen(
              settings = settings,
              authError = authError,
              onBiometricSuccess = { vaultViewModel.unlockVault() },
              onVerifyPin = { pin -> vaultViewModel.verifyPinAndUnlock(pin) },
              onCreatePinAndUnlock = { pin ->
                vaultViewModel.setVaultPin(pin)
                vaultViewModel.unlockVault()
              },
              onAuthError = { vaultViewModel.setAuthError(it) },
            )
          } else {
            VcwMainShell(
              viewModel = vaultViewModel,
              initialTab = startTab,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun VcwMainShell(
  viewModel: VaultViewModel,
  initialTab: String?,
) {
  val context = LocalContext.current
  val navController = rememberNavController()
  val scope = rememberCoroutineScope()
  val snackbarHostState = remember { SnackbarHostState() }

  val cards by viewModel.cards.collectAsStateWithLifecycle()
  val payments by viewModel.payments.collectAsStateWithLifecycle()
  val settings by viewModel.settings.collectAsStateWithLifecycle()
  val expirySummary by viewModel.expirySummary.collectAsStateWithLifecycle()
  val revealedIds by viewModel.revealedCardIds.collectAsStateWithLifecycle()
  val selectedCardIndex by viewModel.selectedCardIndex.collectAsStateWithLifecycle()
  val pendingScrollCardId by viewModel.pendingScrollCardId.collectAsStateWithLifecycle()
  val mintStyle by viewModel.mintCelebrationStyle.collectAsStateWithLifecycle()
  val nfcArmedSession by viewModel.nfcArmedSession.collectAsStateWithLifecycle()

  var nfcState by remember { mutableStateOf(NfcStatusManager.getState(context)) }
  var showNfcSheet by remember { mutableStateOf(false) }
  var nfcInitialCardId by remember { mutableStateOf<Long?>(null) }

  var paymentSheetInitialCardId by remember { mutableStateOf<Long?>(null) }
  var showPaymentSheet by remember { mutableStateOf(false) }
  var pendingAuth by remember { mutableStateOf<PendingAuthAction?>(null) }

  // Live listener for Android NFC ON/OFF state changes + ON_RESUME refresh
  val lifecycleOwner = LocalLifecycleOwner.current
  DisposableEffect(context, lifecycleOwner) {
    val receiver =
      object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
          if (intent?.action == NfcAdapter.ACTION_ADAPTER_STATE_CHANGED) {
            nfcState = NfcStatusManager.getState(context)
          }
        }
      }
    val filter = IntentFilter(NfcAdapter.ACTION_ADAPTER_STATE_CHANGED)
    ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)

    val lifecycleObserver = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        nfcState = NfcStatusManager.getState(context)
      }
    }
    lifecycleOwner.lifecycle.addObserver(lifecycleObserver)

    onDispose {
      try {
        context.unregisterReceiver(receiver)
      } catch (_: Throwable) {
      }
      lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
    }
  }

  LaunchedEffect(initialTab) {
    if (initialTab == "expiry") {
      navController.navigate(ROUTE_EXPIRY) {
        popUpTo(ROUTE_VAULT) { saveState = true }
        launchSingleTop = true
      }
    }
  }

  fun showMessage(msg: String) {
    scope.launch {
      snackbarHostState.currentSnackbarData?.dismiss()
      snackbarHostState.showSnackbar(msg)
    }
  }

  fun copyWithAutoClear(label: String, secret: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val clip =
      ClipData.newPlainText(label, secret).apply {
        description.extras =
          PersistableBundle().apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
              putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
            } else {
              putBoolean("android.content.extra.IS_SENSITIVE", true)
            }
          }
      }
    clipboard.setPrimaryClip(clip)
    val clearSeconds = settings.clipboardClearSeconds
    showMessage("$label copied (hidden) • Auto-clears in ${clearSeconds}s")
    scope.launch {
      delay(clearSeconds * 1000L)
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        clipboard.clearPrimaryClip()
      } else {
        clipboard.setPrimaryClip(ClipData.newPlainText("", ""))
      }
    }
  }

  fun needsExplicitAuth(): Boolean {
    val bioReady =
      settings.biometricEnabled &&
        BiometricHelper.checkAvailability(context) == BiometricAvailability.AVAILABLE
    return settings.requireAuthOnReveal && (bioReady || settings.hasPin)
  }

  val tabs =
    listOf(
      NavTabItem(ROUTE_VAULT, stringResource(R.string.nav_vault), Icons.Rounded.CreditCard, "nav_vault"),
      NavTabItem(ROUTE_PAYMENTS, stringResource(R.string.nav_payments), Icons.Rounded.Payment, "nav_payments"),
      NavTabItem(ROUTE_EXPIRY, stringResource(R.string.nav_expiry), Icons.Rounded.NotificationsActive, "nav_expiry"),
      NavTabItem(ROUTE_SETTINGS, stringResource(R.string.nav_settings), Icons.Rounded.Security, "nav_settings"),
    )

  val backStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = backStackEntry?.destination?.route ?: ROUTE_VAULT
  val showTopLevelNav = currentRoute in tabs.map { it.route }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useRail = maxWidth >= 600.dp

    Scaffold(
      snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
      contentWindowInsets = WindowInsets.statusBars,
      floatingActionButton = {
        if (currentRoute == ROUTE_VAULT) {
          FloatingActionButton(
            onClick = { navController.navigate(ROUTE_ADD_CARD) },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.testTag("fab_add_card"),
          ) {
            Icon(imageVector = Icons.Rounded.AddCard, contentDescription = "Add Virtual Card")
          }
        }
      },
      bottomBar = {
        if (showTopLevelNav && !useRail) {
          NavigationBar(windowInsets = WindowInsets.navigationBars) {
            tabs.forEach { tab ->
              val selected = currentRoute == tab.route
              NavigationBarItem(
                selected = selected,
                onClick = {
                  navController.navigate(tab.route) {
                    popUpTo(ROUTE_VAULT) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                  }
                },
                icon = {
                  if (tab.route == ROUTE_EXPIRY && expirySummary.alertCount > 0) {
                    BadgedBox(
                      badge = { Badge { Text(expirySummary.alertCount.toString()) } }
                    ) {
                      Icon(imageVector = tab.icon, contentDescription = tab.label)
                    }
                  } else {
                    Icon(imageVector = tab.icon, contentDescription = tab.label)
                  }
                },
                label = { Text(tab.label, maxLines = 1) },
                modifier = Modifier.testTag(tab.testTag),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        if (showTopLevelNav && useRail) {
          NavigationRail {
            tabs.forEach { tab ->
              val selected = currentRoute == tab.route
              NavigationRailItem(
                selected = selected,
                onClick = {
                  navController.navigate(tab.route) {
                    popUpTo(ROUTE_VAULT) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                  }
                },
                icon = {
                  if (tab.route == ROUTE_EXPIRY && expirySummary.alertCount > 0) {
                    BadgedBox(
                      badge = { Badge { Text(expirySummary.alertCount.toString()) } }
                    ) {
                      Icon(imageVector = tab.icon, contentDescription = tab.label)
                    }
                  } else {
                    Icon(imageVector = tab.icon, contentDescription = tab.label)
                  }
                },
                label = { Text(tab.label) },
              )
            }
          }
        }

        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
          NavHost(
            navController = navController,
            startDestination = ROUTE_VAULT,
          ) {
            composable(ROUTE_VAULT) {
              VaultHomeScreen(
                cards = cards,
                revealedCardIds = revealedIds,
                expirySummary = expirySummary,
                expiryLeadDays = settings.expiryLeadDays,
                nfcState = nfcState,
                selectedCardIndex = selectedCardIndex,
                pendingScrollCardId = pendingScrollCardId,
                onClearPendingScroll = { viewModel.clearPendingScrollCardId() },
                onSelectCardIndex = { viewModel.setSelectedCardIndex(it) },
                onAddCard = { navController.navigate(ROUTE_ADD_CARD) },
                onOpenCardDetail = { id -> navController.navigate("card_detail/$id") },
                onOpenExpiryAlerts = {
                  navController.navigate(ROUTE_EXPIRY) {
                    popUpTo(ROUTE_VAULT) { saveState = true }
                    launchSingleTop = true
                  }
                },
                onOpenNfcCenter = { cardId ->
                  nfcInitialCardId = cardId
                  showNfcSheet = true
                },
                onRequestRevealCard = { card ->
                  if (needsExplicitAuth()) {
                    pendingAuth = PendingAuthAction.RevealCard(card.id)
                  } else {
                    viewModel.revealCardTemporarily(card.id)
                    showMessage("Card details revealed for 15s")
                  }
                },
                onHideCard = { viewModel.hideCard(it) },
                onCopyCardNumber = { card ->
                  if (needsExplicitAuth() && !revealedIds.contains(card.id)) {
                    pendingAuth = PendingAuthAction.CopySensitive("Card number", card.formattedFullNumber)
                  } else {
                    copyWithAutoClear("Card number", card.formattedFullNumber)
                  }
                },
                onToggleFreeze = { card ->
                  viewModel.toggleCardFrozen(card)
                  showMessage(if (card.isFrozen) "${card.nickname} unfrozen" else "${card.nickname} frozen")
                },
                onTogglePin = { card ->
                  val willPin = !card.isPinned
                  viewModel.toggleCardPin(card)
                  showMessage(
                    if (willPin) "${card.nickname} pinned to first position"
                    else "${card.nickname} unpinned"
                  )
                },
                onStartSecurePayment = { card ->
                  paymentSheetInitialCardId = card.id
                  showPaymentSheet = true
                },
                onLockVault = { viewModel.lockVault() },
              )
            }

            composable(ROUTE_PAYMENTS) {
              PaymentsScreen(
                cards = cards,
                payments = payments,
                onStartPayment = {
                  paymentSheetInitialCardId = cards.firstOrNull()?.id
                  showPaymentSheet = true
                },
              )
            }

            composable(ROUTE_EXPIRY) {
              ExpiryAlertsScreen(
                expirySummary = expirySummary,
                settings = settings,
                onToggleGlobalReminders = { viewModel.setExpiryRemindersEnabled(it) },
                onSelectLeadDays = { viewModel.setExpiryLeadDays(it) },
                onToggleCardReminder = { card -> viewModel.toggleCardReminder(card) },
                onOpenCardDetail = { id -> navController.navigate("card_detail/$id") },
                onSendTestNotification = { viewModel.triggerImmediateExpiryNotification() },
                onShowFeedback = { showMessage(it) },
              )
            }

            composable(ROUTE_SETTINGS) {
              SettingsScreen(
                settings = settings,
                onSetBiometricEnabled = { viewModel.setBiometricEnabled(it) },
                onSetPin = { viewModel.setVaultPin(it) },
                onClearPin = { viewModel.clearVaultPin() },
                onSetRequireAuthOnReveal = { viewModel.setRequireAuthOnReveal(it) },
                onSetAutoLockOnBackground = { viewModel.setAutoLockOnBackground(it) },
                onSetThemeMode = { viewModel.setThemeMode(it) },
                onLockNow = { viewModel.lockVault() },
                onShowFeedback = { showMessage(it) },
              )
            }

            composable(ROUTE_ADD_CARD) {
              AddEditCardScreen(
                existingCard = null,
                expiryLeadDays = settings.expiryLeadDays,
                onBack = { navController.popBackStack() },
                onSave = { nickname, holder, number, month, year, cvv, network, style, category, limit, reminder, notes ->
                  viewModel.saveCard(
                    existingId = null,
                    nickname = nickname,
                    holderName = holder,
                    cardNumber = number,
                    expiryMonth = month,
                    expiryYear = year,
                    cvv = cvv,
                    network = network,
                    style = style,
                    category = category,
                    spendingLimit = limit,
                    reminderEnabled = reminder,
                    notes = notes,
                  ) {
                    navController.popBackStack()
                  }
                },
              )
            }

            composable(
              route = ROUTE_EDIT_CARD,
              arguments = listOf(navArgument("cardId") { type = NavType.LongType }),
            ) { entry ->
              val cardId = entry.arguments?.getLong("cardId") ?: 0L
              val card by viewModel.observeCard(cardId).collectAsStateWithLifecycle(initialValue = null)
              if (card != null) {
                AddEditCardScreen(
                  existingCard = card,
                  expiryLeadDays = settings.expiryLeadDays,
                  onBack = { navController.popBackStack() },
                  onSave = { nickname, holder, number, month, year, cvv, network, style, category, limit, reminder, notes ->
                    viewModel.saveCard(
                      existingId = card!!.id,
                      nickname = nickname,
                      holderName = holder,
                      cardNumber = number,
                      expiryMonth = month,
                      expiryYear = year,
                      cvv = cvv,
                      network = network,
                      style = style,
                      category = category,
                      spendingLimit = limit,
                      reminderEnabled = reminder,
                      notes = notes,
                      existingSpent = card!!.spentAmount,
                      existingFrozen = card!!.isFrozen,
                      existingPinnedAt = card!!.pinnedAt,
                      existingCreatedAt = card!!.createdAt,
                    ) {
                      showMessage("Card updated")
                      navController.popBackStack()
                    }
                  },
                )
              }
            }

            composable(
              route = ROUTE_CARD_DETAIL,
              arguments = listOf(navArgument("cardId") { type = NavType.LongType }),
            ) { entry ->
              val cardId = entry.arguments?.getLong("cardId") ?: 0L
              val card by viewModel.observeCard(cardId).collectAsStateWithLifecycle(initialValue = null)
              val cardPayments by
                viewModel.observePaymentsForCard(cardId).collectAsStateWithLifecycle(initialValue = emptyList())
              val isRevealed = revealedIds.contains(cardId)

              CardDetailScreen(
                card = card,
                payments = cardPayments,
                isRevealed = isRevealed,
                expiryLeadDays = settings.expiryLeadDays,
                onBack = { navController.popBackStack() },
                onEdit = { navController.navigate("edit_card/$cardId") },
                onDeleteConfirmed = {
                  viewModel.deleteCard(cardId) {
                    showMessage("Card removed from offline vault")
                    navController.popBackStack()
                  }
                },
                onToggleReveal = {
                  if (isRevealed) {
                    viewModel.hideCard(cardId)
                  } else if (needsExplicitAuth()) {
                    pendingAuth = PendingAuthAction.RevealCard(cardId)
                  } else {
                    viewModel.revealCardTemporarily(cardId)
                  }
                },
                onCopyNumber = { target ->
                  if (needsExplicitAuth() && !isRevealed) {
                    pendingAuth = PendingAuthAction.CopySensitive("Card number", target.formattedFullNumber)
                  } else {
                    copyWithAutoClear("Card number", target.formattedFullNumber)
                  }
                },
                onCopyCvv = { target ->
                  if (needsExplicitAuth() && !isRevealed) {
                    pendingAuth = PendingAuthAction.CopySensitive("CVV", target.cvv)
                  } else {
                    copyWithAutoClear("CVV", target.cvv)
                  }
                },
                onToggleFreeze = { viewModel.toggleCardFrozen(it) },
                onTogglePin = { target ->
                  val willPin = !target.isPinned
                  viewModel.toggleCardPin(target)
                  showMessage(if (willPin) "${target.nickname} pinned to top" else "${target.nickname} unpinned")
                },
                onToggleReminder = { viewModel.toggleCardReminder(it) },
                onPayWithCard = { target ->
                  paymentSheetInitialCardId = target.id
                  showPaymentSheet = true
                },
              )
            }
          }
        }
      }
    }

    // Celebratory 3D Card Minting Animation Overlay
    CardMintCelebrationOverlay(
      style = mintStyle,
      onDismiss = { viewModel.dismissMintCelebration() },
    )
  }

  if (showNfcSheet) {
    NfcCenterSheet(
      nfcState = nfcState,
      cards = cards,
      initialCardId = nfcInitialCardId,
      armedSession = nfcArmedSession,
      onRequestArmCard = { card ->
        if (needsExplicitAuth()) {
          pendingAuth = PendingAuthAction.ArmNfcTap(card)
        } else {
          viewModel.armCardForNfcTap(card)
        }
      },
      onCompleteNfcPayment = { card, merchant, amount, onResult ->
        viewModel.authorizePayment(
          card = card,
          merchantName = merchant,
          amount = amount,
          category = "Contactless NFC",
          authMethod = if (settings.biometricEnabled) "Biometric NFC" else "Vault NFC",
          paymentChannel = "NFC Tap-to-Pay",
          onResult = { res ->
            res.onSuccess { viewModel.disarmNfcTap() }
            onResult(res)
          },
        )
      },
      onDisarm = { viewModel.disarmNfcTap() },
      onDismiss = { showNfcSheet = false },
    )
  }

  if (showPaymentSheet) {
    SecurePaymentSheet(
      cards = cards,
      initialCardId = paymentSheetInitialCardId,
      onDismiss = { showPaymentSheet = false },
      onRequestAuthorize = { card, merchant, amount, category, onResult ->
        if (needsExplicitAuth()) {
          pendingAuth =
            PendingAuthAction.AuthorizePayment(
              card = card,
              merchant = merchant,
              amount = amount,
              category = category,
              onResult = onResult,
            )
        } else {
          viewModel.authorizePayment(
            card = card,
            merchantName = merchant,
            amount = amount,
            category = category,
            authMethod = "Vault Session",
            onResult = onResult,
          )
        }
      },
    )
  }

  val authAction = pendingAuth
  if (authAction != null) {
    val (title, subtitle) =
      when (authAction) {
        is PendingAuthAction.RevealCard ->
          "Reveal Card Credentials" to "Verify identity to unmask card number & CVV for 15 seconds"
        is PendingAuthAction.CopySensitive ->
          "Copy ${authAction.label}" to "Verify identity before copying sensitive card data"
        is PendingAuthAction.ArmNfcTap ->
          "Arm NFC Tap-to-Pay" to "Verify identity to enable 30s contactless HCE token for ${authAction.card.nickname}"
        is PendingAuthAction.AuthorizePayment ->
          "Authorize Secure Payment" to
            "Confirm payment of ${CurrencyFormatter.formatLkr(authAction.amount)} to ${authAction.merchant}"
      }
    VaultAuthSheet(
      title = title,
      subtitle = subtitle,
      settings = settings,
      onVerifyPin = { pin -> viewModel.verifyPin(pin) },
      onDismiss = { pendingAuth = null },
      onAuthenticated = { method ->
        val action = pendingAuth
        pendingAuth = null
        when (action) {
          is PendingAuthAction.RevealCard -> {
            viewModel.revealCardTemporarily(action.cardId)
            showMessage("Card details revealed for 15s")
          }
          is PendingAuthAction.CopySensitive -> {
            copyWithAutoClear(action.label, action.value)
          }
          is PendingAuthAction.ArmNfcTap -> {
            viewModel.armCardForNfcTap(action.card)
            showMessage("NFC Tap-to-Pay armed for 30s")
          }
          is PendingAuthAction.AuthorizePayment -> {
            viewModel.authorizePayment(
              card = action.card,
              merchantName = action.merchant,
              amount = action.amount,
              category = action.category,
              authMethod = method,
              paymentChannel = action.paymentChannel,
              onResult = action.onResult,
            )
          }
          null -> Unit
        }
      },
    )
  }
}
