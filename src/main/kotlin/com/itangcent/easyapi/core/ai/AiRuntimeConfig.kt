package com.itangcent.easyapi.core.ai

import com.intellij.openapi.project.Project
import com.itangcent.easyapi.core.ai.agent.LoopSafetyConfig
import com.itangcent.easyapi.core.settings.module.AiSettings
import com.itangcent.easyapi.core.settings.settings

/**
 * Resolved AI configuration ready for use by the agent subsystem.
 *
 * The API key is loaded from [PasswordSafe] (encrypted per-platform) and never
 * persisted in [AiSettings].
 *
 * @param provider The selected provider.
 * @param baseUrl Resolved base URL (settings override → provider default).
 * @param apiKey Decrypted API key (may be blank for providers that don't require one).
 * @param model Resolved model identifier.
 * @param requestTimeoutSec HTTP request timeout in seconds.
 * @param maxRequests Maximum requests per agent turn; asks to confirm when the limit is reached.
 * @param contextWindow Approximate context window (in tokens) of [model],
 * used to derive the agent's token budget. Defaults to [AiProvider.contextWindow]
 * of [provider]; pass an explicit value when a per-model window is known.
 * @param loopSafety Loop-safety and chat-retry tuning. Defaults to
 * [LoopSafetyConfig] MVP values; no settings-UI change is required for the
 * default.
 */
data class AiRuntimeConfig(
    val provider: AiProvider,
    val baseUrl: String,
    val apiKey: String,
    val model: String,
    val requestTimeoutSec: Int,
    val maxRequests: Int,
    val contextWindow: Int = provider.contextWindow,
    val loopSafety: LoopSafetyConfig = LoopSafetyConfig()
) {
    companion object {
        /**
         * Loads AI settings from [SettingBinder] + [AiApiKeyStore].
         *
         * @return `null` if the provider requires an API key but none is stored,
         * or if the base URL / model cannot be resolved.
         */
        fun load(project: Project): AiRuntimeConfig? {
            val s = project.settings<AiSettings>()
            return resolve(s, AiApiKeyStore.loadApiKey())
        }

        /**
         * Resolves [settings] + [apiKey] into a runtime config. Split out from
         * [load] so the field fallbacks are unit-testable without a project or
         * `PasswordSafe`.
         *
         * A blank base URL means "let the provider SDK choose": Anthropic and
         * Gemini own their endpoint, so they keep an empty base URL. Only
         * providers with [AiProvider.requiresBaseUrl] (Azure OpenAI) demand
         * one from the user.
         */
        internal fun resolve(settings: AiSettings, apiKey: String): AiRuntimeConfig? {
            val provider = runCatching { AiProvider.valueOf(settings.aiProvider) }
                .getOrDefault(AiProvider.OPENAI)
            val baseUrl = settings.aiBaseUrl.takeIf { it.isNotBlank() }
                ?: provider.defaultBaseUrl
                ?: ""
            if (provider.requiresBaseUrl && baseUrl.isBlank()) return null
            if (provider.requiresApiKey && apiKey.isBlank()) return null
            val model = settings.aiModel.takeIf { it.isNotBlank() }
                ?: provider.defaultModel ?: return null
            // A legacy persisted `0` (the old "Auto" sentinel, before the
            // default became DEFAULT_CONTEXT_WINDOW) is treated as the
            // provider's per-model default so old installs migrate cleanly.
            val contextWindow = settings.aiContextWindow.takeIf { it > 0 }
                ?: provider.contextWindow
            return AiRuntimeConfig(
                provider, baseUrl, apiKey, model,
                settings.aiRequestTimeoutSec, settings.aiMaxRequests, contextWindow
            )
        }
    }
}
