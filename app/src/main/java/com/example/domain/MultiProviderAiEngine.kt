package com.example.domain

import android.content.Context
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.GenerationConfig
import com.google.firebase.ai.type.content
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

enum class AiRoutingMode(
  val id: String,
  val displayName: String,
  val shortBadge: String,
  val subtitle: String
) {
  AUTO_FALLBACK(
    id = "AUTO_FALLBACK",
    displayName = "Auto-Fallback",
    shortBadge = "Gemini → Custom",
    subtitle = "Google Gemini Primary → Custom API Fallback on error/timeout"
  ),
  ALWAYS_CUSTOM(
    id = "ALWAYS_CUSTOM",
    displayName = "Always Custom",
    shortBadge = "Custom Primary",
    subtitle = "Always route AI Advisor & Optimizer through Custom Provider"
  );

  companion object {
    fun fromId(id: String?): AiRoutingMode =
      entries.firstOrNull { it.id == id } ?: AUTO_FALLBACK
  }
}

enum class AiProviderPreset(
  val id: String,
  val displayName: String,
  val shortName: String,
  val defaultEndpointUrl: String,
  val defaultModelId: String,
  val quickModels: List<String>,
  val keyPlaceholder: String
) {
  OPENROUTER(
    id = "OPENROUTER",
    displayName = "OpenRouter",
    shortName = "OpenRouter",
    defaultEndpointUrl = "https://openrouter.ai/api/v1/chat/completions",
    defaultModelId = "deepseek/deepseek-chat",
    quickModels = listOf(
      "deepseek/deepseek-chat",
      "google/gemini-2.5-flash",
      "deepseek/deepseek-r1",
      "anthropic/claude-3.5-haiku",
      "openai/gpt-4o-mini"
    ),
    keyPlaceholder = "sk-or-v1-..."
  ),
  DEEPSEEK(
    id = "DEEPSEEK",
    displayName = "DeepSeek",
    shortName = "DeepSeek",
    defaultEndpointUrl = "https://api.deepseek.com/chat/completions",
    defaultModelId = "deepseek-chat",
    quickModels = listOf(
      "deepseek-chat",
      "deepseek-reasoner"
    ),
    keyPlaceholder = "sk-..."
  ),
  OPENAI_COMPATIBLE(
    id = "OPENAI_COMPATIBLE",
    displayName = "OpenAI-Compatible (Groq / Together / Custom)",
    shortName = "OpenAI-Compat",
    defaultEndpointUrl = "https://api.groq.com/openai/v1/chat/completions",
    defaultModelId = "llama-3.3-70b-versatile",
    quickModels = listOf(
      "llama-3.3-70b-versatile",
      "deepseek-r1-distill-llama-70b",
      "gpt-4o-mini",
      "Qwen/Qwen2.5-72B-Instruct-Turbo"
    ),
    keyPlaceholder = "gsk_... or sk-..."
  ),
  CUSTOM_GEMINI_KEY(
    id = "CUSTOM_GEMINI_KEY",
    displayName = "Custom Gemini API Key",
    shortName = "Custom Gemini",
    defaultEndpointUrl = "https://generativelanguage.googleapis.com/v1beta/openai/chat/completions",
    defaultModelId = "gemini-2.5-flash",
    quickModels = listOf(
      "gemini-2.5-flash",
      "gemini-2.5-pro",
      "gemini-2.0-flash"
    ),
    keyPlaceholder = "AIzaSy..."
  );

  companion object {
    fun fromId(id: String?): AiProviderPreset =
      entries.firstOrNull { it.id == id } ?: OPENROUTER
  }
}

data class CustomProviderProfile(
  val preset: AiProviderPreset,
  val apiKey: String,
  val baseUrl: String,
  val modelId: String
) {
  val hasValidKey: Boolean
    get() = apiKey.trim().length >= 8

  val shortModelDisplay: String
    get() = modelId.substringAfterLast('/').ifBlank { preset.defaultModelId }
}

data class MultiProviderAiConfig(
  val routingMode: AiRoutingMode = AiRoutingMode.AUTO_FALLBACK,
  val selectedPreset: AiProviderPreset = AiProviderPreset.OPENROUTER,
  val profiles: Map<AiProviderPreset, CustomProviderProfile> = AiProviderPreset.entries.associateWith { preset ->
    CustomProviderProfile(
      preset = preset,
      apiKey = "",
      baseUrl = preset.defaultEndpointUrl,
      modelId = preset.defaultModelId
    )
  },
  val lastTestStatus: String = "",
  val lastTestSuccess: Boolean? = null,
  val lastTestLatencyMs: Long? = null
) {
  val activeProfile: CustomProviderProfile
    get() = profiles[selectedPreset] ?: CustomProviderProfile(
      preset = selectedPreset,
      apiKey = "",
      baseUrl = selectedPreset.defaultEndpointUrl,
      modelId = selectedPreset.defaultModelId
    )

  val isFallbackReady: Boolean
    get() = activeProfile.hasValidKey && activeProfile.baseUrl.isNotBlank() && activeProfile.modelId.isNotBlank()

  fun headerStatusBadge(lastAnsweredBadge: String?): String {
    if (!lastAnsweredBadge.isNullOrBlank()) return lastAnsweredBadge
    return if (routingMode == AiRoutingMode.ALWAYS_CUSTOM && isFallbackReady) {
      "${selectedPreset.shortName} • ${activeProfile.shortModelDisplay}"
    } else if (isFallbackReady) {
      "Gemini Cloud • ${selectedPreset.shortName} Ready"
    } else {
      "Gemini Cloud"
    }
  }
}

data class AiConnectionTestResult(
  val success: Boolean,
  val latencyMs: Long,
  val badgeLabel: String,
  val detailMessage: String
)

data class AiCompletionOutcome(
  val text: String,
  val engineBadge: String,
  val modelBubbleLabel: String,
  val usedCustomProvider: Boolean,
  val wasFailover: Boolean
)

data class AiChatHistoryTurn(
  val isUser: Boolean,
  val text: String
)

object MultiProviderAiConfigStore {
  private const val PREFS_NAME = "multi_provider_ai_engine_vault_prefs"
  private const val KEY_ROUTING_MODE = "routing_mode"
  private const val KEY_SELECTED_PRESET = "selected_preset"
  private const val KEY_LAST_TEST_STATUS = "last_test_status"
  private const val KEY_LAST_TEST_SUCCESS = "last_test_success"
  private const val KEY_LAST_TEST_LATENCY = "last_test_latency"

  private fun keyForApiKey(preset: AiProviderPreset) = "api_key_${preset.id}"
  private fun keyForBaseUrl(preset: AiProviderPreset) = "base_url_${preset.id}"
  private fun keyForModelId(preset: AiProviderPreset) = "model_id_${preset.id}"

  private val _configFlow = MutableStateFlow(MultiProviderAiConfig())
  val configFlow: StateFlow<MultiProviderAiConfig> = _configFlow.asStateFlow()

  private val _lastAnsweredEngineBadge = MutableStateFlow<String?>(null)
  val lastAnsweredEngineBadge: StateFlow<String?> = _lastAnsweredEngineBadge.asStateFlow()

  @Volatile
  private var isHydrated = false

  fun ensureHydrated(context: Context): MultiProviderAiConfig {
    if (!isHydrated) {
      val loaded = loadFromPrefs(context.applicationContext)
      _configFlow.value = loaded
      isHydrated = true
    }
    return _configFlow.value
  }

  fun currentConfig(context: Context? = null): MultiProviderAiConfig {
    if (context != null && !isHydrated) {
      return ensureHydrated(context)
    }
    return _configFlow.value
  }

  fun recordEngineAnswered(badge: String) {
    _lastAnsweredEngineBadge.value = badge
  }

  private fun loadFromPrefs(context: Context): MultiProviderAiConfig {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val routing = AiRoutingMode.fromId(prefs.getString(KEY_ROUTING_MODE, AiRoutingMode.AUTO_FALLBACK.id))
    val selected = AiProviderPreset.fromId(prefs.getString(KEY_SELECTED_PRESET, AiProviderPreset.OPENROUTER.id))

    val profiles = AiProviderPreset.entries.associateWith { preset ->
      val storedKey = prefs.getString(keyForApiKey(preset), "") ?: ""
      val storedUrl = prefs.getString(keyForBaseUrl(preset), preset.defaultEndpointUrl)
        ?.takeIf { it.isNotBlank() } ?: preset.defaultEndpointUrl
      val storedModel = prefs.getString(keyForModelId(preset), preset.defaultModelId)
        ?.takeIf { it.isNotBlank() } ?: preset.defaultModelId
      CustomProviderProfile(
        preset = preset,
        apiKey = storedKey,
        baseUrl = storedUrl,
        modelId = storedModel
      )
    }

    val lastStatus = prefs.getString(KEY_LAST_TEST_STATUS, "") ?: ""
    val hasSuccessFlag = prefs.contains(KEY_LAST_TEST_SUCCESS)
    val lastSuccess = if (hasSuccessFlag) prefs.getBoolean(KEY_LAST_TEST_SUCCESS, false) else null
    val lastLatency = prefs.getLong(KEY_LAST_TEST_LATENCY, -1L).takeIf { it >= 0L }

    return MultiProviderAiConfig(
      routingMode = routing,
      selectedPreset = selected,
      profiles = profiles,
      lastTestStatus = lastStatus,
      lastTestSuccess = lastSuccess,
      lastTestLatencyMs = lastLatency
    )
  }

  fun setRoutingMode(context: Context, mode: AiRoutingMode) {
    ensureHydrated(context)
    context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .putString(KEY_ROUTING_MODE, mode.id)
      .apply()
    _configFlow.value = _configFlow.value.copy(routingMode = mode)
  }

  fun selectPreset(context: Context, preset: AiProviderPreset) {
    ensureHydrated(context)
    context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .putString(KEY_SELECTED_PRESET, preset.id)
      .apply()
    _configFlow.value = _configFlow.value.copy(selectedPreset = preset)
  }

  fun savePresetProfile(
    context: Context,
    preset: AiProviderPreset,
    apiKey: String,
    baseUrl: String,
    modelId: String
  ) {
    ensureHydrated(context)
    val cleanKey = apiKey.trim()
    val cleanUrl = baseUrl.trim().ifBlank { preset.defaultEndpointUrl }
    val cleanModel = modelId.trim().ifBlank { preset.defaultModelId }

    context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .putString(KEY_SELECTED_PRESET, preset.id)
      .putString(keyForApiKey(preset), cleanKey)
      .putString(keyForBaseUrl(preset), cleanUrl)
      .putString(keyForModelId(preset), cleanModel)
      .apply()

    val updatedProfile = CustomProviderProfile(
      preset = preset,
      apiKey = cleanKey,
      baseUrl = cleanUrl,
      modelId = cleanModel
    )
    val updatedMap = _configFlow.value.profiles.toMutableMap().apply {
      put(preset, updatedProfile)
    }
    _configFlow.value = _configFlow.value.copy(
      selectedPreset = preset,
      profiles = updatedMap
    )
  }

  fun clearPresetApiKey(context: Context, preset: AiProviderPreset) {
    ensureHydrated(context)
    context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .remove(keyForApiKey(preset))
      .remove(KEY_LAST_TEST_STATUS)
      .remove(KEY_LAST_TEST_SUCCESS)
      .remove(KEY_LAST_TEST_LATENCY)
      .apply()

    val existing = _configFlow.value.profiles[preset] ?: CustomProviderProfile(
      preset = preset,
      apiKey = "",
      baseUrl = preset.defaultEndpointUrl,
      modelId = preset.defaultModelId
    )
    val updatedMap = _configFlow.value.profiles.toMutableMap().apply {
      put(preset, existing.copy(apiKey = ""))
    }
    _configFlow.value = _configFlow.value.copy(
      profiles = updatedMap,
      lastTestStatus = "",
      lastTestSuccess = null,
      lastTestLatencyMs = null
    )
  }

  fun recordTestResult(context: Context, result: AiConnectionTestResult) {
    ensureHydrated(context)
    context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .putString(KEY_LAST_TEST_STATUS, "${result.badgeLabel} — ${result.detailMessage}")
      .putBoolean(KEY_LAST_TEST_SUCCESS, result.success)
      .putLong(KEY_LAST_TEST_LATENCY, result.latencyMs)
      .apply()

    _configFlow.value = _configFlow.value.copy(
      lastTestStatus = "${result.badgeLabel} — ${result.detailMessage}",
      lastTestSuccess = result.success,
      lastTestLatencyMs = result.latencyMs
    )
  }
}

object MultiProviderAiClient {
  private const val TAG = "MultiProviderAiClient"

  /**
   * Sends a lightweight ping to the currently configured custom provider endpoint to verify
   * connectivity, API key validity, and model availability.
   */
  suspend fun testProviderConnection(
    context: Context,
    preset: AiProviderPreset,
    apiKey: String,
    baseUrl: String,
    modelId: String
  ): AiConnectionTestResult = withContext(Dispatchers.IO) {
    val cleanKey = apiKey.trim()
    val cleanUrl = baseUrl.trim().ifBlank { preset.defaultEndpointUrl }
    val cleanModel = modelId.trim().ifBlank { preset.defaultModelId }

    if (cleanKey.isBlank()) {
      return@withContext AiConnectionTestResult(
        success = false,
        latencyMs = 0L,
        badgeLabel = "Missing API Key",
        detailMessage = "Enter a valid ${preset.displayName} API key first."
      )
    }

    val startNs = System.nanoTime()
    try {
      val profile = CustomProviderProfile(
        preset = preset,
        apiKey = cleanKey,
        baseUrl = cleanUrl,
        modelId = cleanModel
      )
      val reply = executeCustomRestCall(
        profile = profile,
        systemInstruction = "You are a health check responder. Reply with the single word OK.",
        history = emptyList(),
        userPrompt = "Ping check: reply OK.",
        maxTokens = 24,
        expectJson = false,
        timeoutMs = 18_000
      )
      val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
      val result = AiConnectionTestResult(
        success = true,
        latencyMs = elapsedMs,
        badgeLabel = "Verified • ${elapsedMs} ms",
        detailMessage = "${preset.shortName} (${profile.shortModelDisplay}) responded: \"${reply.take(40).replace("\n", " ")}\""
      )
      MultiProviderAiConfigStore.recordTestResult(context, result)
      result
    } catch (e: Exception) {
      val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
      val errDetail = e.localizedMessage?.takeIf { it.isNotBlank() } ?: e.javaClass.simpleName
      val result = AiConnectionTestResult(
        success = false,
        latencyMs = elapsedMs,
        badgeLabel = "Failed • ${elapsedMs} ms",
        detailMessage = errDetail
      )
      MultiProviderAiConfigStore.recordTestResult(context, result)
      result
    }
  }

  /**
   * Executes a multi-turn chat query with automatic failover between Google Gemini Cloud (`Firebase.ai`)
   * and the user's configured custom provider (OpenRouter, DeepSeek, OpenAI-Compatible, or Custom Gemini Key).
   */
  suspend fun executeChatWithFailover(
    primaryModelName: String,
    primaryDisplayName: String,
    systemInstruction: String,
    history: List<AiChatHistoryTurn>,
    userPrompt: String
  ): AiCompletionOutcome {
    val config = MultiProviderAiConfigStore.currentConfig()
    val profile = config.activeProfile
    val canUseCustom = config.isFallbackReady

    // Case 1: User selected "Always Use Custom Provider" and has a valid API key configured
    if (config.routingMode == AiRoutingMode.ALWAYS_CUSTOM && canUseCustom) {
      return try {
        val text = withContext(Dispatchers.IO) {
          executeCustomRestCall(
            profile = profile,
            systemInstruction = systemInstruction,
            history = history,
            userPrompt = userPrompt,
            maxTokens = 2048,
            expectJson = false,
            timeoutMs = 45_000
          )
        }
        val badge = "${profile.preset.shortName} • ${profile.shortModelDisplay}"
        MultiProviderAiConfigStore.recordEngineAnswered(badge)
        AiCompletionOutcome(
          text = text,
          engineBadge = badge,
          modelBubbleLabel = "${profile.preset.shortName} • ${profile.shortModelDisplay}",
          usedCustomProvider = true,
          wasFailover = false
        )
      } catch (customErr: CancellationException) {
        throw customErr
      } catch (customErr: Exception) {
        Log.w(TAG, "Always-Custom provider failed (${customErr.localizedMessage}); attempting Gemini Cloud backup", customErr)
        // Graceful safety net: if Always-Custom fails, try Gemini Cloud before surfacing error
        val geminiText = runGeminiCloudChat(
          modelName = primaryModelName,
          systemInstruction = systemInstruction,
          history = history,
          userPrompt = userPrompt
        )
        val badge = "Gemini Cloud (Backup)"
        MultiProviderAiConfigStore.recordEngineAnswered(badge)
        AiCompletionOutcome(
          text = geminiText,
          engineBadge = badge,
          modelBubbleLabel = "$primaryDisplayName • Backup",
          usedCustomProvider = false,
          wasFailover = true
        )
      }
    }

    // Case 2: Default "Auto-Fallback (Google Gemini Primary -> Custom Fallback)"
    return try {
      val geminiText = runGeminiCloudChat(
        modelName = primaryModelName,
        systemInstruction = systemInstruction,
        history = history,
        userPrompt = userPrompt
      )
      val badge = "Gemini Cloud"
      MultiProviderAiConfigStore.recordEngineAnswered(badge)
      AiCompletionOutcome(
        text = geminiText,
        engineBadge = badge,
        modelBubbleLabel = "Gemini Cloud • $primaryDisplayName",
        usedCustomProvider = false,
        wasFailover = false
      )
    } catch (e: CancellationException) {
      if (e !is TimeoutCancellationException) throw e
      if (!canUseCustom) throw e
      Log.w(TAG, "Gemini Cloud timed out; failing over to ${profile.preset.displayName} (${profile.modelId})", e)
      runCustomFailoverChat(profile, systemInstruction, history, userPrompt)
    } catch (primaryErr: Exception) {
      if (!canUseCustom) throw primaryErr
      Log.w(TAG, "Gemini Cloud failed (${primaryErr.localizedMessage}); failing over to ${profile.preset.displayName}", primaryErr)
      runCustomFailoverChat(profile, systemInstruction, history, userPrompt)
    }
  }

  private suspend fun runCustomFailoverChat(
    profile: CustomProviderProfile,
    systemInstruction: String,
    history: List<AiChatHistoryTurn>,
    userPrompt: String
  ): AiCompletionOutcome {
    val text = withContext(Dispatchers.IO) {
      executeCustomRestCall(
        profile = profile,
        systemInstruction = systemInstruction,
        history = history,
        userPrompt = userPrompt,
        maxTokens = 2048,
        expectJson = false,
        timeoutMs = 45_000
      )
    }
    val badge = "${profile.preset.shortName} • ${profile.shortModelDisplay} Fallback"
    MultiProviderAiConfigStore.recordEngineAnswered(badge)
    return AiCompletionOutcome(
      text = text,
      engineBadge = badge,
      modelBubbleLabel = badge,
      usedCustomProvider = true,
      wasFailover = true
    )
  }

  private suspend fun runGeminiCloudChat(
    modelName: String,
    systemInstruction: String,
    history: List<AiChatHistoryTurn>,
    userPrompt: String
  ): String {
    val model = Firebase.ai.generativeModel(
      modelName = modelName,
      systemInstruction = content { text(systemInstruction) }
    )
    val historyContent: List<Content> = history.map { turn ->
      content(role = if (turn.isUser) "user" else "model") {
        text(turn.text)
      }
    }
    val chat = model.startChat(history = historyContent)
    val response = withTimeout(50_000L) {
      chat.sendMessage(userPrompt)
    }
    return response.text?.takeIf { it.isNotBlank() }
      ?: throw IllegalStateException("Empty response from Gemini Cloud ($modelName)")
  }

  /**
   * Executes a structured JSON prompt for the AI Leave Optimizer with automatic failover
   * to the configured custom provider if primary + lite Gemini Cloud fail or if Always-Custom is selected.
   */
  suspend fun executeStructuredJsonWithFailover(
    primaryModelName: String,
    liteFallbackModelName: String,
    generationConfig: GenerationConfig,
    systemInstructionText: String,
    prompt: String
  ): AiCompletionOutcome {
    val config = MultiProviderAiConfigStore.currentConfig()
    val profile = config.activeProfile
    val canUseCustom = config.isFallbackReady

    val jsonEnforcementSuffix = """
      
      CRITICAL OUTPUT FORMAT REQUIREMENT:
      Respond ONLY with a valid raw JSON object matching this exact structure (no markdown fences, no commentary outside JSON):
      {
        "executiveSummary": "2-3 sentence strategic summary",
        "recommendations": [
          {
            "id": "unique_slug",
            "title": "Bridge Title",
            "startDateIso": "YYYY-MM-DD",
            "endDateIso": "YYYY-MM-DD",
            "totalDaysOff": 5,
            "leaveCreditsUsed": 1.0,
            "freeDaysUnlocked": 4,
            "efficiencyMultiplier": 5.0,
            "exactDatesToApply": ["YYYY-MM-DD — Apply 1 RH (Festival)"],
            "creditMixSummary": "1 RH + 4 Free Days",
            "projectedBalanceAfter": "2026 Left: 5 CL • 1 RH",
            "whyOptimalForHod": "Clinical rationale",
            "tnRuleComplianceCheck": "Verified under TN Leave Rules 1933",
            "dailyPlan": [
              {
                "dateIso": "YYYY-MM-DD",
                "dayLabel": "Thu, Dec 24",
                "creditType": "RH",
                "description": "Christmas Eve RL"
              }
            ]
          }
        ]
      }
    """.trimIndent()

    if (config.routingMode == AiRoutingMode.ALWAYS_CUSTOM && canUseCustom) {
      try {
        val customJson = withContext(Dispatchers.IO) {
          executeCustomRestCall(
            profile = profile,
            systemInstruction = systemInstructionText,
            history = emptyList(),
            userPrompt = prompt + jsonEnforcementSuffix,
            maxTokens = 4096,
            expectJson = true,
            timeoutMs = 50_000
          )
        }
        val badge = "${profile.preset.shortName} • ${profile.shortModelDisplay}"
        MultiProviderAiConfigStore.recordEngineAnswered(badge)
        return AiCompletionOutcome(
          text = customJson,
          engineBadge = badge,
          modelBubbleLabel = badge,
          usedCustomProvider = true,
          wasFailover = false
        )
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.w(TAG, "Always-Custom structured JSON failed; falling back to Gemini Cloud", e)
      }
    }

    // Try Gemini Primary -> Gemini Lite -> Custom Provider Fallback
    return try {
      val primaryModel = Firebase.ai.generativeModel(
        modelName = primaryModelName,
        generationConfig = generationConfig,
        systemInstruction = content { text(systemInstructionText) }
      )
      val text = withTimeout(45_000L) {
        primaryModel.generateContent(prompt).text?.takeIf { it.isNotBlank() }
          ?: throw IllegalStateException("Empty structured response from $primaryModelName")
      }
      val badge = "Gemini Cloud"
      MultiProviderAiConfigStore.recordEngineAnswered(badge)
      AiCompletionOutcome(
        text = text,
        engineBadge = badge,
        modelBubbleLabel = "Gemini Cloud • $primaryModelName",
        usedCustomProvider = false,
        wasFailover = false
      )
    } catch (primaryErr: Exception) {
      if (primaryErr is CancellationException && primaryErr !is TimeoutCancellationException) {
        throw primaryErr
      }
      Log.w(TAG, "Primary $primaryModelName failed (${primaryErr.localizedMessage}); trying $liteFallbackModelName", primaryErr)
      try {
        val liteModel = Firebase.ai.generativeModel(
          modelName = liteFallbackModelName,
          generationConfig = generationConfig,
          systemInstruction = content { text(systemInstructionText) }
        )
        val liteText = withTimeout(28_000L) {
          liteModel.generateContent(prompt).text?.takeIf { it.isNotBlank() }
            ?: throw primaryErr
        }
        val badge = "Gemini Cloud"
        MultiProviderAiConfigStore.recordEngineAnswered(badge)
        AiCompletionOutcome(
          text = liteText,
          engineBadge = badge,
          modelBubbleLabel = "Gemini Cloud • $liteFallbackModelName",
          usedCustomProvider = false,
          wasFailover = false
        )
      } catch (liteErr: Exception) {
        if (liteErr is CancellationException && liteErr !is TimeoutCancellationException) {
          throw liteErr
        }
        if (!canUseCustom) throw liteErr
        Log.w(TAG, "Gemini Cloud primary & lite failed; failing over to custom provider ${profile.preset.displayName}", liteErr)
        val customJson = withContext(Dispatchers.IO) {
          executeCustomRestCall(
            profile = profile,
            systemInstruction = systemInstructionText,
            history = emptyList(),
            userPrompt = prompt + jsonEnforcementSuffix,
            maxTokens = 4096,
            expectJson = true,
            timeoutMs = 50_000
          )
        }
        val badge = "${profile.preset.shortName} • ${profile.shortModelDisplay} Fallback"
        MultiProviderAiConfigStore.recordEngineAnswered(badge)
        AiCompletionOutcome(
          text = customJson,
          engineBadge = badge,
          modelBubbleLabel = badge,
          usedCustomProvider = true,
          wasFailover = true
        )
      }
    }
  }

  /**
   * Low-level HTTP client supporting both OpenAI-compatible `/chat/completions` endpoints
   * (OpenRouter, DeepSeek, Groq, Together, Custom Gemini OpenAI-compat endpoint) and native
   * Google Generative Language `generateContent` endpoints if a user enters a native URL.
   */
  internal fun executeCustomRestCall(
    profile: CustomProviderProfile,
    systemInstruction: String,
    history: List<AiChatHistoryTurn>,
    userPrompt: String,
    maxTokens: Int,
    expectJson: Boolean,
    timeoutMs: Int
  ): String {
    val cleanUrl = profile.baseUrl.trim()
    val cleanKey = profile.apiKey.trim()
    val cleanModel = profile.modelId.trim().ifBlank { profile.preset.defaultModelId }

    // Detect if user entered a native Gemini generateContent endpoint vs OpenAI-compatible chat/completions
    val isNativeGeminiRest = cleanUrl.contains("generativelanguage.googleapis.com") &&
      !cleanUrl.contains("/openai/")

    return if (isNativeGeminiRest) {
      executeNativeGeminiRestCall(
        endpointUrl = cleanUrl,
        apiKey = cleanKey,
        modelId = cleanModel,
        systemInstruction = systemInstruction,
        history = history,
        userPrompt = userPrompt,
        maxTokens = maxTokens,
        expectJson = expectJson,
        timeoutMs = timeoutMs
      )
    } else {
      executeOpenAiCompatibleRestCall(
        preset = profile.preset,
        endpointUrl = cleanUrl,
        apiKey = cleanKey,
        modelId = cleanModel,
        systemInstruction = systemInstruction,
        history = history,
        userPrompt = userPrompt,
        maxTokens = maxTokens,
        expectJson = expectJson,
        timeoutMs = timeoutMs
      )
    }
  }

  private fun executeOpenAiCompatibleRestCall(
    preset: AiProviderPreset,
    endpointUrl: String,
    apiKey: String,
    modelId: String,
    systemInstruction: String,
    history: List<AiChatHistoryTurn>,
    userPrompt: String,
    maxTokens: Int,
    expectJson: Boolean,
    timeoutMs: Int
  ): String {
    val messagesArray = JSONArray()
    if (systemInstruction.isNotBlank()) {
      messagesArray.put(
        JSONObject()
          .put("role", "system")
          .put("content", systemInstruction)
      )
    }
    history.forEach { turn ->
      messagesArray.put(
        JSONObject()
          .put("role", if (turn.isUser) "user" else "assistant")
          .put("content", turn.text)
      )
    }
    messagesArray.put(
      JSONObject()
        .put("role", "user")
        .put("content", userPrompt)
    )

    val payload = JSONObject()
      .put("model", modelId)
      .put("messages", messagesArray)
      .put("temperature", 0.2)
      .put("max_tokens", maxTokens)

    if (expectJson && preset != AiProviderPreset.OPENROUTER) {
      payload.put("response_format", JSONObject().put("type", "json_object"))
    }

    val conn = (URL(endpointUrl).openConnection() as HttpURLConnection).apply {
      requestMethod = "POST"
      connectTimeout = timeoutMs
      readTimeout = timeoutMs
      doOutput = true
      setRequestProperty("Content-Type", "application/json; charset=UTF-8")
      setRequestProperty("Accept", "application/json")
      setRequestProperty("Authorization", "Bearer $apiKey")
      if (preset == AiProviderPreset.OPENROUTER || endpointUrl.contains("openrouter.ai")) {
        setRequestProperty("HTTP-Referer", "https://tnmedleave.erode.gov.in")
        setRequestProperty("X-Title", "TN MedLeave Pro Advisor")
      }
    }

    try {
      conn.outputStream.use { os ->
        os.write(payload.toString().toByteArray(StandardCharsets.UTF_8))
      }

      val statusCode = conn.responseCode
      val stream = if (statusCode in 200..299) conn.inputStream else conn.errorStream
      val rawBody = stream?.let { s ->
        BufferedReader(InputStreamReader(s, StandardCharsets.UTF_8)).use { it.readText() }
      }.orEmpty()

      if (statusCode !in 200..299) {
        val parsedErr = runCatching {
          val errJson = JSONObject(rawBody)
          errJson.optJSONObject("error")?.optString("message")
            ?.takeIf { it.isNotBlank() }
            ?: errJson.optString("message").takeIf { it.isNotBlank() }
        }.getOrNull() ?: rawBody.take(160).ifBlank { "HTTP $statusCode" }
        throw IllegalStateException("HTTP $statusCode from ${preset.shortName}: $parsedErr")
      }

      val root = JSONObject(rawBody)
      val choices = root.optJSONArray("choices")
      if (choices == null || choices.length() == 0) {
        throw IllegalStateException("No completion choices returned by ${preset.shortName} ($modelId)")
      }
      val firstChoice = choices.optJSONObject(0)
      val messageObj = firstChoice?.optJSONObject("message")
      val contentText = messageObj?.optString("content", "")
        ?.takeIf { it.isNotBlank() }
        ?: firstChoice?.optString("text", "").orEmpty()

      if (contentText.isBlank()) {
        throw IllegalStateException("Empty message content returned by ${preset.shortName} ($modelId)")
      }
      return contentText.trim()
    } finally {
      conn.disconnect()
    }
  }

  private fun executeNativeGeminiRestCall(
    endpointUrl: String,
    apiKey: String,
    modelId: String,
    systemInstruction: String,
    history: List<AiChatHistoryTurn>,
    userPrompt: String,
    maxTokens: Int,
    expectJson: Boolean,
    timeoutMs: Int
  ): String {
    val resolvedBase = if (endpointUrl.contains(":generateContent")) {
      endpointUrl
    } else {
      val trimmed = endpointUrl.trimEnd('/')
      "$trimmed/models/$modelId:generateContent"
    }
    val separator = if (resolvedBase.contains("?")) "&" else "?"
    val fullUrl = "$resolvedBase${separator}key=$apiKey"

    val contentsArray = JSONArray()
    history.forEach { turn ->
      contentsArray.put(
        JSONObject()
          .put("role", if (turn.isUser) "user" else "model")
          .put("parts", JSONArray().put(JSONObject().put("text", turn.text)))
      )
    }
    contentsArray.put(
      JSONObject()
        .put("role", "user")
        .put("parts", JSONArray().put(JSONObject().put("text", userPrompt)))
    )

    val genConfig = JSONObject()
      .put("temperature", 0.2)
      .put("maxOutputTokens", maxTokens)
    if (expectJson) {
      genConfig.put("responseMimeType", "application/json")
    }

    val payload = JSONObject()
      .put("contents", contentsArray)
      .put("generationConfig", genConfig)

    if (systemInstruction.isNotBlank()) {
      payload.put(
        "systemInstruction",
        JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemInstruction)))
      )
    }

    val conn = (URL(fullUrl).openConnection() as HttpURLConnection).apply {
      requestMethod = "POST"
      connectTimeout = timeoutMs
      readTimeout = timeoutMs
      doOutput = true
      setRequestProperty("Content-Type", "application/json; charset=UTF-8")
      setRequestProperty("Accept", "application/json")
    }

    try {
      conn.outputStream.use { os ->
        os.write(payload.toString().toByteArray(StandardCharsets.UTF_8))
      }
      val statusCode = conn.responseCode
      val stream = if (statusCode in 200..299) conn.inputStream else conn.errorStream
      val rawBody = stream?.let { s ->
        BufferedReader(InputStreamReader(s, StandardCharsets.UTF_8)).use { it.readText() }
      }.orEmpty()

      if (statusCode !in 200..299) {
        val parsedErr = runCatching {
          JSONObject(rawBody).optJSONObject("error")?.optString("message")
        }.getOrNull() ?: rawBody.take(160)
        throw IllegalStateException("HTTP $statusCode from Custom Gemini API: $parsedErr")
      }

      val root = JSONObject(rawBody)
      val candidates = root.optJSONArray("candidates")
      val firstParts = candidates?.optJSONObject(0)
        ?.optJSONObject("content")
        ?.optJSONArray("parts")
      val text = firstParts?.optJSONObject(0)?.optString("text", "").orEmpty()
      if (text.isBlank()) {
        throw IllegalStateException("Empty response from Custom Gemini API ($modelId)")
      }
      return text.trim()
    } finally {
      conn.disconnect()
    }
  }
}
