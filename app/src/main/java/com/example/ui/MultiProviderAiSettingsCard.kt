package com.example.ui

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.AiConnectionTestResult
import com.example.domain.AiProviderPreset
import com.example.domain.AiRoutingMode
import com.example.domain.MultiProviderAiClient
import com.example.domain.MultiProviderAiConfigStore
import com.example.ui.theme.BadgeColCyan
import com.example.ui.theme.BadgePlGold
import com.example.ui.theme.EmeraldOptimal
import com.example.ui.theme.IosSharpBadgeShape
import com.example.ui.theme.IosSharpButtonShape
import com.example.ui.theme.IosSharpCardShape
import com.example.ui.theme.IosSharpMicroShape
import com.example.ui.theme.IosSharpWellShape
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalFunctionalActionColors
import com.example.ui.theme.LocalNeumorphicColors
import com.example.ui.theme.StatusAlertRed
import kotlinx.coroutines.launch

@Composable
fun MultiProviderAiSettingsCard(
  onShowStatusBanner: (String) -> Unit
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val neu = LocalNeumorphicColors.current
  val actions = LocalFunctionalActionColors.current

  LaunchedEffect(Unit) {
    MultiProviderAiConfigStore.ensureHydrated(context)
  }

  val config by MultiProviderAiConfigStore.configFlow.collectAsStateWithLifecycle()
  val activePreset = config.selectedPreset
  val storedProfile = config.activeProfile

  var apiKeyInput by rememberSaveable(activePreset.id) { mutableStateOf(storedProfile.apiKey) }
  var baseUrlInput by rememberSaveable(activePreset.id) { mutableStateOf(storedProfile.baseUrl) }
  var modelIdInput by rememberSaveable(activePreset.id) { mutableStateOf(storedProfile.modelId) }
  var showPassword by rememberSaveable { mutableStateOf(false) }
  var isTestingConnection by remember { mutableStateOf(false) }
  var latestTestResult by remember { mutableStateOf<AiConnectionTestResult?>(null) }

  // Keep fields synced when switching preset tabs
  LaunchedEffect(activePreset.id, storedProfile.apiKey, storedProfile.baseUrl, storedProfile.modelId) {
    apiKeyInput = storedProfile.apiKey
    baseUrlInput = storedProfile.baseUrl.ifBlank { activePreset.defaultEndpointUrl }
    modelIdInput = storedProfile.modelId.ifBlank { activePreset.defaultModelId }
  }

  Box(
    modifier = Modifier
      .fillMaxWidth()
      .neumorphicExtruded(
        shape = IosSharpCardShape,
        elevation = 5.dp,
        blurRadius = 10.dp,
        accentTint = actions.aiOptimize,
        accentTintAlpha = 0.04f,
        borderAlpha = 0.32f,
        neu = neu
      )
      .testTag("multi_provider_ai_settings_card")
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      // Header Row
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.weight(1f)
        ) {
          Box(
            modifier = Modifier
              .size(38.dp)
              .neumorphicInset(
                shape = IosSharpButtonShape,
                depth = 2.5.dp,
                blurRadius = 5.dp,
                accentTint = actions.aiOptimize,
                accentTintAlpha = 0.14f,
                neu = neu
              ),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = Icons.Default.Psychology,
              contentDescription = "AI Engine & Custom API Fallback",
              tint = actions.aiOptimize,
              modifier = Modifier.size(20.dp)
            )
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "AI ENGINE & CUSTOM API FALLBACK",
              style = MaterialTheme.typography.labelMedium,
              color = actions.aiOptimize,
              fontWeight = FontWeight.ExtraBold
            )
            Text(
              text = "OpenRouter, DeepSeek, Groq & Custom Gemini Failover",
              style = MaterialTheme.typography.labelSmall,
              color = neu.textSecondary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        }

        val statusBadgeText = if (config.isFallbackReady) {
          "${activePreset.shortName} READY"
        } else {
          "GEMINI ONLY"
        }
        val statusBadgeColor = if (config.isFallbackReady) EmeraldOptimal else BadgeColCyan

        Box(
          modifier = Modifier.neumorphicInset(
            shape = IosSharpBadgeShape,
            depth = 2.dp,
            blurRadius = 4.dp,
            accentTint = statusBadgeColor,
            accentTintAlpha = 0.12f,
            borderColor = statusBadgeColor.copy(alpha = 0.35f),
            neu = neu
          )
        ) {
          Text(
            text = statusBadgeText,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.ExtraBold,
            color = statusBadgeColor,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
          )
        }
      }

      // 1. Routing Mode Selector: Auto-Fallback vs Always Use Custom Provider
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = "1. AI ROUTING & FAILOVER MODE",
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.ExtraBold,
          color = neu.primaryAccent
        )
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .neumorphicInset(
              shape = IosSharpWellShape,
              depth = 2.5.dp,
              blurRadius = 5.dp,
              neu = neu
            )
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .height(IntrinsicSize.Min)
              .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            AiRoutingMode.entries.forEach { mode ->
              val isSelected = config.routingMode == mode
              Box(
                modifier = Modifier
                  .weight(1f)
                  .fillMaxHeight()
                  .then(
                    if (isSelected) {
                      Modifier.neumorphicExtruded(
                        shape = IosSharpButtonShape,
                        elevation = 2.5.dp,
                        blurRadius = 5.dp,
                        surfaceColor = actions.aiOptimize,
                        neu = neu
                      )
                    } else {
                      Modifier.clip(IosSharpButtonShape)
                    }
                  )
                  .clickable {
                    MultiProviderAiConfigStore.setRoutingMode(context, mode)
                    onShowStatusBanner("AI Routing Mode switched to ${mode.displayName} (${mode.shortBadge})")
                  }
                  .padding(vertical = 9.dp, horizontal = 8.dp)
                  .testTag("ai_routing_mode_${mode.id.lowercase()}"),
                contentAlignment = Alignment.Center
              ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                  Text(
                    text = mode.displayName,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 11.sp,
                    color = if (isSelected) Color.White else neu.textPrimary,
                    maxLines = 1,
                    softWrap = false
                  )
                  Text(
                    text = mode.shortBadge,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isSelected) Color.White.copy(alpha = 0.88f) else neu.textSecondary,
                    maxLines = 1,
                    softWrap = false
                  )
                }
              }
            }
          }
        }
        Text(
          text = config.routingMode.subtitle,
          style = MaterialTheme.typography.bodySmall,
          fontSize = 11.sp,
          color = neu.textSecondary
        )
      }

      HorizontalDivider(color = neu.hairlineDivider)

      // 2. Provider Preset Selector (2x2 Grid for OpenRouter, DeepSeek, OpenAI-Compat, Custom Gemini)
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = "2. EXTERNAL AI PROVIDER PRESET",
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.ExtraBold,
          color = neu.primaryAccent
        )

        val presets = AiProviderPreset.entries
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          presets.chunked(2).forEach { rowPresets ->
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              rowPresets.forEach { preset ->
                val isSelected = activePreset == preset
                val hasKey = config.profiles[preset]?.hasValidKey == true
                Box(
                  modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .then(
                      if (isSelected) {
                        Modifier.neumorphicExtruded(
                          shape = IosSharpButtonShape,
                          elevation = 3.dp,
                          blurRadius = 6.dp,
                          surfaceColor = neu.primaryAccent,
                          neu = neu
                        )
                      } else {
                        Modifier.neumorphicInset(
                          shape = IosSharpButtonShape,
                          depth = 2.dp,
                          blurRadius = 4.dp,
                          neu = neu
                        )
                      }
                    )
                    .clickable {
                      // Auto-save current edits before switching
                      MultiProviderAiConfigStore.savePresetProfile(
                        context = context,
                        preset = activePreset,
                        apiKey = apiKeyInput,
                        baseUrl = baseUrlInput,
                        modelId = modelIdInput
                      )
                      MultiProviderAiConfigStore.selectPreset(context, preset)
                      latestTestResult = null
                      onShowStatusBanner("Selected ${preset.displayName} preset")
                    }
                    .padding(horizontal = 10.dp, vertical = 9.dp)
                    .testTag("ai_preset_${preset.id.lowercase()}"),
                  contentAlignment = Alignment.CenterStart
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = preset.shortName,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 11.5.sp,
                        color = if (isSelected) Color.White else neu.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                      )
                      Text(
                        text = if (hasKey) "Key Saved" else "No Key",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = when {
                          isSelected -> Color.White.copy(alpha = 0.9f)
                          hasKey -> EmeraldOptimal
                          else -> neu.textSecondary
                        }
                      )
                    }
                    if (hasKey) {
                      Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Configured",
                        tint = if (isSelected) Color.White else EmeraldOptimal,
                        modifier = Modifier.size(15.dp)
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }

      HorizontalDivider(color = neu.hairlineDivider)

      // 3. Configuration Fields: API Key, Base Endpoint URL, Model ID + Quick-Pick Chips
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = "3. ${activePreset.shortName.uppercase()} CREDENTIALS & ENDPOINT",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.ExtraBold,
            color = neu.primaryAccent
          )

          if (apiKeyInput.isNotBlank() || storedProfile.apiKey.isNotBlank()) {
            Box(
              modifier = Modifier
                .clip(IosSharpMicroShape)
                .clickable {
                  apiKeyInput = ""
                  latestTestResult = null
                  MultiProviderAiConfigStore.clearPresetApiKey(context, activePreset)
                  onShowStatusBanner("Cleared ${activePreset.displayName} API key from device")
                }
                .padding(horizontal = 6.dp, vertical = 3.dp)
                .testTag("clear_ai_api_key_btn")
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
              ) {
                Icon(
                  imageVector = Icons.Default.DeleteOutline,
                  contentDescription = "Clear Key",
                  tint = StatusAlertRed,
                  modifier = Modifier.size(13.dp)
                )
                Text(
                  text = "Clear Key",
                  style = MaterialTheme.typography.labelSmall,
                  color = StatusAlertRed,
                  fontWeight = FontWeight.ExtraBold,
                  fontSize = 10.sp
                )
              }
            }
          }
        }

        // Masked API Key Field with Show/Hide toggle inside a carved 3D Neumorphic Well
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .neumorphicInset(
              shape = IosSharpWellShape,
              depth = 3.2.dp,
              blurRadius = 6.5.dp,
              neu = neu
            )
        ) {
          OutlinedTextField(
            value = apiKeyInput,
            onValueChange = {
              apiKeyInput = it
              MultiProviderAiConfigStore.savePresetProfile(
                context = context,
                preset = activePreset,
                apiKey = it,
                baseUrl = baseUrlInput,
                modelId = modelIdInput
              )
            },
            label = { Text("${activePreset.shortName} API Key (${activePreset.keyPlaceholder})") },
            placeholder = { Text("Paste ${activePreset.displayName} secret key...") },
            singleLine = true,
            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
            leadingIcon = {
              Icon(
                imageVector = Icons.Default.Key,
                contentDescription = null,
                tint = actions.aiOptimize,
                modifier = Modifier.size(18.dp)
              )
            },
            trailingIcon = {
              Box(
                modifier = Modifier
                  .padding(end = 6.dp)
                  .size(32.dp)
                  .neumorphicExtruded(
                    shape = IosSharpMicroShape,
                    elevation = 2.2.dp,
                    blurRadius = 4.4.dp,
                    accentTint = actions.aiOptimize,
                    accentTintAlpha = 0.08f,
                    borderAlpha = 0.38f,
                    neu = neu
                  )
                  .clickable { showPassword = !showPassword }
                  .testTag("toggle_api_key_visibility_btn"),
                contentAlignment = Alignment.Center
              ) {
                Icon(
                  imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                  contentDescription = if (showPassword) "Hide API Key" else "Show API Key",
                  tint = neu.textSecondary,
                  modifier = Modifier.size(16.dp)
                )
              }
            },
            shape = IosSharpWellShape,
            colors = OutlinedTextFieldDefaults.colors(
              focusedBorderColor = actions.aiOptimize.copy(alpha = 0.55f),
              unfocusedBorderColor = Color.Transparent,
              focusedContainerColor = Color.Transparent,
              unfocusedContainerColor = Color.Transparent
            ),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("ai_provider_api_key_input")
          )
        }

        // Base Endpoint URL with Reset-to-Default icon inside a carved 3D Neumorphic Well
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .neumorphicInset(
              shape = IosSharpWellShape,
              depth = 3.2.dp,
              blurRadius = 6.5.dp,
              neu = neu
            )
        ) {
          OutlinedTextField(
            value = baseUrlInput,
            onValueChange = {
              baseUrlInput = it
              MultiProviderAiConfigStore.savePresetProfile(
                context = context,
                preset = activePreset,
                apiKey = apiKeyInput,
                baseUrl = it,
                modelId = modelIdInput
              )
            },
            label = { Text("Base Endpoint URL") },
            singleLine = true,
            trailingIcon = {
              if (baseUrlInput != activePreset.defaultEndpointUrl) {
                Box(
                  modifier = Modifier
                    .padding(end = 6.dp)
                    .size(32.dp)
                    .neumorphicExtruded(
                      shape = IosSharpMicroShape,
                      elevation = 2.2.dp,
                      blurRadius = 4.4.dp,
                      accentTint = neu.primaryAccent,
                      accentTintAlpha = 0.10f,
                      borderAlpha = 0.40f,
                      neu = neu
                    )
                    .clickable {
                      baseUrlInput = activePreset.defaultEndpointUrl
                      MultiProviderAiConfigStore.savePresetProfile(
                        context = context,
                        preset = activePreset,
                        apiKey = apiKeyInput,
                        baseUrl = activePreset.defaultEndpointUrl,
                        modelId = modelIdInput
                      )
                    },
                  contentAlignment = Alignment.Center
                ) {
                  Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Reset Default URL",
                    tint = neu.primaryAccent,
                    modifier = Modifier.size(16.dp)
                  )
                }
              }
            },
            shape = IosSharpWellShape,
            colors = OutlinedTextFieldDefaults.colors(
              focusedBorderColor = actions.aiOptimize.copy(alpha = 0.55f),
              unfocusedBorderColor = Color.Transparent,
              focusedContainerColor = Color.Transparent,
              unfocusedContainerColor = Color.Transparent
            ),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("ai_provider_base_url_input")
          )
        }

        // Model ID Field inside a carved 3D Neumorphic Well
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .neumorphicInset(
              shape = IosSharpWellShape,
              depth = 3.2.dp,
              blurRadius = 6.5.dp,
              neu = neu
            )
        ) {
          OutlinedTextField(
            value = modelIdInput,
            onValueChange = {
              modelIdInput = it
              MultiProviderAiConfigStore.savePresetProfile(
                context = context,
                preset = activePreset,
                apiKey = apiKeyInput,
                baseUrl = baseUrlInput,
                modelId = it
              )
            },
            label = { Text("Model ID (e.g. ${activePreset.defaultModelId})") },
            singleLine = true,
            shape = IosSharpWellShape,
            colors = OutlinedTextFieldDefaults.colors(
              focusedBorderColor = actions.aiOptimize.copy(alpha = 0.55f),
              unfocusedBorderColor = Color.Transparent,
              focusedContainerColor = Color.Transparent,
              unfocusedContainerColor = Color.Transparent
            ),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("ai_provider_model_id_input")
          )
        }

        // Quick-Pick Model Chips
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
          Text(
            text = "QUICK-PICK MODELS FOR ${activePreset.shortName.uppercase()}:",
            style = MaterialTheme.typography.labelSmall,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            color = neu.textSecondary
          )
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            activePreset.quickModels.forEach { candidateModel ->
              val isCurrentModel = modelIdInput.trim() == candidateModel
              Box(
                modifier = Modifier
                  .then(
                    if (isCurrentModel) {
                      Modifier.neumorphicExtruded(
                        shape = IosSharpMicroShape,
                        elevation = 2.5.dp,
                        blurRadius = 5.dp,
                        surfaceColor = actions.aiOptimize,
                        neu = neu
                      )
                    } else {
                      Modifier.neumorphicInset(
                        shape = IosSharpMicroShape,
                        depth = 2.dp,
                        blurRadius = 4.dp,
                        neu = neu
                      )
                    }
                  )
                  .clickable {
                    modelIdInput = candidateModel
                    MultiProviderAiConfigStore.savePresetProfile(
                      context = context,
                      preset = activePreset,
                      apiKey = apiKeyInput,
                      baseUrl = baseUrlInput,
                      modelId = candidateModel
                    )
                  }
                  .padding(horizontal = 10.dp, vertical = 6.dp)
                  .testTag("quick_model_chip_$candidateModel")
              ) {
                Text(
                  text = candidateModel,
                  fontFamily = JetBrainsMonoFontFamily,
                  fontSize = 10.sp,
                  fontWeight = FontWeight.ExtraBold,
                  color = if (isCurrentModel) Color.White else neu.textPrimary,
                  maxLines = 1,
                  softWrap = false
                )
              }
            }
          }
        }
      }

      // Live Connection Status Badge / Banner
      val displayedResult = latestTestResult
      val persistedStatus = config.lastTestStatus
      val persistedSuccess = config.lastTestSuccess
      if (displayedResult != null || persistedStatus.isNotBlank()) {
        val isOk = displayedResult?.success ?: (persistedSuccess == true)
        val badgeTitle = displayedResult?.badgeLabel ?: if (isOk) {
          "Verified • ${config.lastTestLatencyMs ?: 0} ms"
        } else {
          "Connection Check Failed"
        }
        val detailText = displayedResult?.detailMessage ?: persistedStatus
        val statusAccent = if (isOk) EmeraldOptimal else StatusAlertRed

        Box(
          modifier = Modifier
            .fillMaxWidth()
            .neumorphicInset(
              shape = IosSharpWellShape,
              depth = 2.5.dp,
              blurRadius = 5.dp,
              accentTint = statusAccent,
              accentTintAlpha = 0.08f,
              borderColor = statusAccent.copy(alpha = 0.38f),
              neu = neu
            )
            .testTag("ai_connection_test_status_box")
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Icon(
              imageVector = if (isOk) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
              contentDescription = null,
              tint = statusAccent,
              modifier = Modifier.size(18.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = badgeTitle,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                color = statusAccent
              )
              Text(
                text = detailText,
                style = MaterialTheme.typography.bodySmall,
                fontSize = 11.sp,
                color = neu.textPrimary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
              )
            }
          }
        }
      }

      // Action Buttons: Save Configuration & Test Connection inside a Recessed Neumorphic Action Dock
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .neumorphicInset(
            shape = IosSharpWellShape,
            depth = 2.4.dp,
            blurRadius = 4.8.dp,
            neu = neu
          )
          .padding(5.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Box(
            modifier = Modifier
              .weight(1f)
              .height(42.dp)
              .neumorphicExtruded(
                shape = IosSharpButtonShape,
                elevation = 3.dp,
                blurRadius = 6.dp,
                accentTint = actions.aiOptimize,
                accentTintAlpha = 0.10f,
                borderAlpha = 0.44f,
                neu = neu
              )
              .clickable(enabled = !isTestingConnection) {
                MultiProviderAiConfigStore.savePresetProfile(
                  context = context,
                  preset = activePreset,
                  apiKey = apiKeyInput,
                  baseUrl = baseUrlInput,
                  modelId = modelIdInput
                )
                isTestingConnection = true
                scope.launch {
                  val res = MultiProviderAiClient.testProviderConnection(
                    context = context,
                    preset = activePreset,
                    apiKey = apiKeyInput,
                    baseUrl = baseUrlInput,
                    modelId = modelIdInput
                  )
                  latestTestResult = res
                  isTestingConnection = false
                  onShowStatusBanner("${activePreset.shortName}: ${res.badgeLabel} — ${res.detailMessage}")
                }
              }
              .testTag("test_ai_connection_btn"),
            contentAlignment = Alignment.Center
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.Center,
              modifier = Modifier.padding(horizontal = 8.dp)
            ) {
              if (isTestingConnection) {
                CircularProgressIndicator(
                  modifier = Modifier.size(15.dp),
                  strokeWidth = 2.dp,
                  color = actions.aiOptimize
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = "Pinging...",
                  fontWeight = FontWeight.ExtraBold,
                  fontSize = 12.sp,
                  color = actions.aiOptimize
                )
              } else {
                Icon(
                  imageVector = Icons.Default.NetworkCheck,
                  contentDescription = null,
                  tint = actions.aiOptimize,
                  modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = "Test Connection",
                  fontWeight = FontWeight.ExtraBold,
                  fontSize = 12.sp,
                  color = actions.aiOptimize
                )
              }
            }
          }

          Box(
            modifier = Modifier
              .weight(1f)
              .height(42.dp)
              .neumorphicExtruded(
                shape = IosSharpButtonShape,
                elevation = 3.2.dp,
                blurRadius = 6.4.dp,
                surfaceColor = actions.createPrimary,
                borderAlpha = 0.56f,
                neu = neu
              )
              .clickable {
                MultiProviderAiConfigStore.savePresetProfile(
                  context = context,
                  preset = activePreset,
                  apiKey = apiKeyInput,
                  baseUrl = baseUrlInput,
                  modelId = modelIdInput
                )
                val msg = if (apiKeyInput.isNotBlank()) {
                  "Saved ${activePreset.displayName} (${modelIdInput.ifBlank { activePreset.defaultModelId }}) in local vault!"
                } else {
                  "Saved ${activePreset.displayName} endpoint settings"
                }
                onShowStatusBanner(msg)
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
              }
              .testTag("save_ai_provider_config_btn"),
            contentAlignment = Alignment.Center
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.Center,
              modifier = Modifier.padding(horizontal = 8.dp)
            ) {
              Icon(
                imageVector = Icons.Default.Save,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(16.dp)
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "Save Engine",
                fontWeight = FontWeight.ExtraBold,
                fontSize = 12.sp,
                color = Color.White
              )
            }
          }
        }
      }
    }
  }
}
