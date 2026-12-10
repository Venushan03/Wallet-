package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CardCategory
import com.example.data.model.CardNetwork
import com.example.data.model.CardStyle
import com.example.data.model.VirtualCard
import com.example.data.repository.CardRepository
import com.example.ui.components.VirtualCard3D
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SpaceGroteskFamily
import java.util.Calendar
import kotlin.random.Random

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditCardScreen(
  existingCard: VirtualCard?,
  expiryLeadDays: Int,
  onBack: () -> Unit,
  onSave: (
    nickname: String,
    holderName: String,
    cardNumber: String,
    expiryMonth: Int,
    expiryYear: Int,
    cvv: String,
    network: CardNetwork,
    style: CardStyle,
    category: CardCategory,
    spendingLimit: Double,
    reminderEnabled: Boolean,
    notes: String,
  ) -> Unit,
) {
  var nickname by remember(existingCard) { mutableStateOf(existingCard?.nickname ?: "") }
  var holderName by remember(existingCard) { mutableStateOf(existingCard?.holderName ?: "") }
  var rawDigits by remember(existingCard) { mutableStateOf(existingCard?.digitsOnly ?: "") }
  var expiryText by remember(existingCard) {
    mutableStateOf(
      if (existingCard != null) {
        "${existingCard.expiryMonth.toString().padStart(2, '0')}${(existingCard.expiryYear % 100).toString().padStart(2, '0')}"
      } else {
        ""
      }
    )
  }
  var cvv by remember(existingCard) { mutableStateOf(existingCard?.cvv ?: "") }
  var selectedStyle by remember(existingCard) {
    mutableStateOf(existingCard?.style ?: CardStyle.AURORA_PRISM)
  }
  var selectedCategory by remember(existingCard) {
    mutableStateOf(existingCard?.category ?: CardCategory.PERSONAL)
  }
  var selectedNetworkOverride by remember(existingCard) {
    mutableStateOf(existingCard?.network)
  }
  var limitText by remember(existingCard) {
    mutableStateOf(
      if (existingCard != null && existingCard.spendingLimit > 0.0) {
        existingCard.spendingLimit.toInt().toString()
      } else {
        "25000"
      }
    )
  }
  var reminderEnabled by remember(existingCard) {
    mutableStateOf(existingCard?.reminderEnabled ?: true)
  }
  var notes by remember(existingCard) { mutableStateOf(existingCard?.notes ?: "") }
  var isFlipped by remember { mutableStateOf(false) }
  var errorText by remember { mutableStateOf<String?>(null) }

  val detectedNetwork = selectedNetworkOverride ?: CardNetwork.detect(rawDigits)
  val parsedMonth = expiryText.take(2).toIntOrNull() ?: 12
  val parsedYear = (expiryText.drop(2).toIntOrNull() ?: 29) + 2000

  val previewCard =
    VirtualCard(
      id = existingCard?.id ?: 0L,
      nickname = nickname.ifBlank { selectedStyle.label },
      holderName = holderName.ifBlank { "YOUR NAME" },
      cardNumber = rawDigits.ifBlank { "4859123456789012" },
      expiryMonth = parsedMonth.coerceIn(1, 12),
      expiryYear = parsedYear,
      cvv = cvv.ifBlank { "842" },
      network = detectedNetwork,
      style = selectedStyle,
      category = selectedCategory,
      spendingLimit = limitText.toDoubleOrNull() ?: 0.0,
      spentAmount = existingCard?.spentAmount ?: 0.0,
      isFrozen = existingCard?.isFrozen ?: false,
      reminderEnabled = reminderEnabled,
      notes = notes,
    )

  Scaffold(
    topBar = {
      TopAppBar(
        title = {
          Text(
            text = if (existingCard == null) "Add Virtual Card" else "Edit Virtual Card",
            style = MaterialTheme.typography.titleLarge.copy(fontFamily = SpaceGroteskFamily),
          )
        },
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.testTag("add_card_back_button")) {
            Icon(imageVector = Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
          }
        },
        actions = {
          if (existingCard == null) {
            TextButton(
              onClick = {
                val randomNetwork = listOf(CardNetwork.VISA, CardNetwork.MASTERCARD, CardNetwork.AMEX, CardNetwork.RUPAY).random()
                val randomStyle = CardStyle.entries.random()
                val yearNow = Calendar.getInstance().get(Calendar.YEAR) % 100
                val randMonth = (1..12).random().toString().padStart(2, '0')
                val randYear = (yearNow + (1..4).random()).toString().padStart(2, '0')
                rawDigits = CardRepository.generateVirtualCardNumber(randomNetwork)
                selectedNetworkOverride = randomNetwork
                selectedStyle = randomStyle
                expiryText = "$randMonth$randYear"
                cvv =
                  if (randomNetwork == CardNetwork.AMEX) Random.nextInt(1000, 9999).toString()
                  else Random.nextInt(100, 999).toString()
                if (nickname.isBlank()) nickname = "${randomStyle.label} Card"
                if (holderName.isBlank()) holderName = "VCW MEMBER"
                errorText = null
              },
              modifier = Modifier.testTag("autofill_virtual_card_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text("Auto-Fill")
            }
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
      )
    }
  ) { innerPadding ->
    Column(
      modifier =
        Modifier.fillMaxSize()
          .padding(innerPadding)
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp),
    ) {
      // Live Interactive 3D Card Preview
      Box(modifier = Modifier.fillMaxWidth()) {
        VirtualCard3D(
          card = previewCard,
          isRevealed = true,
          isFlipped = isFlipped,
          expiryLeadDays = expiryLeadDays,
          onFlipToggle = { isFlipped = !isFlipped },
        )
        Surface(
          color = Color.Black.copy(alpha = 0.45f),
          shape = RoundedCornerShape(50),
          modifier =
            Modifier.align(Alignment.TopEnd)
              .padding(10.dp)
              .clip(RoundedCornerShape(50))
              .clickable { isFlipped = !isFlipped },
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Flip,
              contentDescription = "Flip 3D preview",
              tint = Color.White,
              modifier = Modifier.size(13.dp),
            )
            Text("3D Flip", fontSize = 10.sp, color = Color.White, fontWeight = FontWeight.SemiBold)
          }
        }
      }

      Spacer(modifier = Modifier.height(16.dp))

      // Colorful 3D Finish Picker
      Text(
        text = "3D Card Finish & Hologram",
        style = MaterialTheme.typography.titleSmall,
      )
      Spacer(modifier = Modifier.height(8.dp))
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        CardStyle.entries.forEach { style ->
          val selected = style == selectedStyle
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier =
              Modifier.clip(RoundedCornerShape(14.dp))
                .clickable { selectedStyle = style }
                .padding(4.dp)
                .testTag("style_option_${style.name}"),
          ) {
            Box(
              modifier =
                Modifier.size(46.dp)
                  .clip(CircleShape)
                  .background(Brush.linearGradient(style.gradientColors))
                  .border(
                    width = if (selected) 2.5.dp else 1.dp,
                    color = if (selected) MaterialTheme.colorScheme.onBackground else Color.White.copy(alpha = 0.3f),
                    shape = CircleShape,
                  ),
              contentAlignment = Alignment.Center,
            ) {
              if (selected) {
                Icon(
                  imageVector = Icons.Rounded.Check,
                  contentDescription = style.label,
                  tint = Color.White,
                  modifier = Modifier.size(22.dp),
                )
              }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = style.label.substringBefore(" "),
              style = MaterialTheme.typography.bodySmall,
              color =
                if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      if (errorText != null) {
        Surface(
          color = MaterialTheme.colorScheme.errorContainer,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
        ) {
          Text(
            text = errorText!!,
            modifier = Modifier.padding(12.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onErrorContainer,
          )
        }
      }

      OutlinedTextField(
        value = nickname,
        onValueChange = { nickname = it.take(26) },
        label = { Text("Card Nickname (e.g., Travel Sapphire)") },
        singleLine = true,
        modifier =
          Modifier.fillMaxWidth()
            .onFocusChanged { if (it.isFocused) isFlipped = false }
            .testTag("input_card_nickname"),
        shape = RoundedCornerShape(14.dp),
      )
      Spacer(modifier = Modifier.height(10.dp))

      OutlinedTextField(
        value = rawDigits,
        onValueChange = { input ->
          val cleaned = input.filter { it.isDigit() }.take(16)
          rawDigits = cleaned
          selectedNetworkOverride = null
          errorText = null
        },
        label = { Text("Card Number (${detectedNetwork.displayName})") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMonoFamily),
        modifier =
          Modifier.fillMaxWidth()
            .onFocusChanged { if (it.isFocused) isFlipped = false }
            .testTag("input_card_number"),
        shape = RoundedCornerShape(14.dp),
      )
      Spacer(modifier = Modifier.height(10.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedTextField(
          value = expiryText,
          onValueChange = { input ->
            expiryText = input.filter { it.isDigit() }.take(4)
            errorText = null
          },
          label = { Text("Expiry (MMYY)") },
          placeholder = { Text("0828") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMonoFamily),
          modifier =
            Modifier.weight(1f)
              .onFocusChanged { if (it.isFocused) isFlipped = false }
              .testTag("input_card_expiry"),
          shape = RoundedCornerShape(14.dp),
        )

        OutlinedTextField(
          value = cvv,
          onValueChange = { input ->
            cvv = input.filter { it.isDigit() }.take(4)
            errorText = null
          },
          label = { Text("CVV") },
          placeholder = { Text("842") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMonoFamily),
          modifier =
            Modifier.weight(1f)
              .onFocusChanged { state ->
                if (state.isFocused) isFlipped = true
              }
              .testTag("input_card_cvv"),
          shape = RoundedCornerShape(14.dp),
        )
      }
      Spacer(modifier = Modifier.height(10.dp))

      OutlinedTextField(
        value = holderName,
        onValueChange = { holderName = it.take(30) },
        label = { Text("Cardholder Name") },
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
        singleLine = true,
        modifier =
          Modifier.fillMaxWidth()
            .onFocusChanged { if (it.isFocused) isFlipped = false }
            .testTag("input_card_holder"),
        shape = RoundedCornerShape(14.dp),
      )
      Spacer(modifier = Modifier.height(10.dp))

      OutlinedTextField(
        value = limitText,
        onValueChange = { limitText = it.filter { ch -> ch.isDigit() }.take(7) },
        label = { Text("Monthly Virtual Spending Limit (Rs.)") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier =
          Modifier.fillMaxWidth()
            .onFocusChanged { if (it.isFocused) isFlipped = false }
            .testTag("input_card_limit"),
        shape = RoundedCornerShape(14.dp),
      )

      Spacer(modifier = Modifier.height(14.dp))
      Text("Category", style = MaterialTheme.typography.titleSmall)
      Spacer(modifier = Modifier.height(6.dp))
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        CardCategory.entries.forEach { category ->
          FilterChip(
            selected = selectedCategory == category,
            onClick = { selectedCategory = category },
            label = { Text(category.label) },
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))
      Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f),
          ) {
            Icon(
              imageVector = Icons.Rounded.NotificationsActive,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
            Column {
              Text("Expiry Date Reminder", style = MaterialTheme.typography.titleSmall)
              Text(
                text = "Alert $expiryLeadDays days before card expires",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          Switch(
            checked = reminderEnabled,
            onCheckedChange = { reminderEnabled = it },
            modifier = Modifier.testTag("switch_card_expiry_reminder"),
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))
      OutlinedTextField(
        value = notes,
        onValueChange = { notes = it.take(120) },
        label = { Text("Encrypted Private Note (Optional)") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("input_card_notes"),
        shape = RoundedCornerShape(14.dp),
      )

      Spacer(modifier = Modifier.height(20.dp))
      Button(
        onClick = {
          val digits = rawDigits.filter { it.isDigit() }
          val month = expiryText.take(2).toIntOrNull()
          val year2 = expiryText.drop(2).toIntOrNull()
          when {
            digits.length < 13 -> errorText = "Enter a valid 13–16 digit card number (or tap Auto-Fill)."
            month == null || month !in 1..12 || year2 == null ->
              errorText = "Enter a valid 4-digit expiry date as MMYY (e.g. 0928)."
            cvv.length < 3 -> errorText = "Enter a 3 or 4 digit CVV security code."
            holderName.isBlank() -> errorText = "Enter the cardholder name."
            else -> {
              onSave(
                nickname.ifBlank { "${selectedStyle.label} Card" },
                holderName,
                digits,
                month,
                2000 + year2,
                cvv,
                detectedNetwork,
                selectedStyle,
                selectedCategory,
                limitText.toDoubleOrNull() ?: 0.0,
                reminderEnabled,
                notes,
              )
            }
          }
        },
        modifier = Modifier.fillMaxWidth().height(54.dp).testTag("save_card_button"),
        shape = RoundedCornerShape(16.dp),
      ) {
        Text(
          text = if (existingCard == null) "Mint & Save to Offline Vault" else "Update Card",
          style = MaterialTheme.typography.labelLarge,
        )
      }
      Spacer(modifier = Modifier.height(28.dp))
    }
  }
}
