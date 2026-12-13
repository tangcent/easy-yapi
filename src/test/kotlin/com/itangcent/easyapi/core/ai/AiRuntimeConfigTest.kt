package com.itangcent.easyapi.core.ai

import com.itangcent.easyapi.core.settings.module.AiSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Tests for [AiRuntimeConfig.resolve] — the field fallbacks behind
 * [AiRuntimeConfig.load].
 *
 * Pure unit tests: no project, no `PasswordSafe`.
 */
class AiRuntimeConfigTest {

    @Test
    fun testAnthropicBlankBaseUrlIsAllowed() {
        val config = AiRuntimeConfig.resolve(
            AiSettings(aiProvider = AiProvider.ANTHROPIC.name, aiBaseUrl = "", aiModel = ""),
            apiKey = "sk-ant-test"
        )
        assertNotNull("Anthropic owns its endpoint; a blank base URL is valid", config)
        assertEquals("", config!!.baseUrl)
        assertEquals("claude-haiku-5-5", config.model)
    }

    @Test
    fun testGeminiBlankBaseUrlIsAllowed() {
        val config = AiRuntimeConfig.resolve(
            AiSettings(aiProvider = AiProvider.GEMINI.name, aiBaseUrl = "", aiModel = ""),
            apiKey = "gemini-test"
        )
        assertNotNull("Gemini owns its endpoint; a blank base URL is valid", config)
        assertEquals("", config!!.baseUrl)
        assertEquals("gemini-3.8-flash", config.model)
    }

    @Test
    fun testAzureOpenAIRequiresBaseUrl() {
        val blank = AiRuntimeConfig.resolve(
            AiSettings(aiProvider = AiProvider.AZURE_OPENAI.name, aiBaseUrl = "", aiModel = "deployment"),
            apiKey = "azure-key"
        )
        assertNull("Azure OpenAI cannot work without an endpoint", blank)

        val configured = AiRuntimeConfig.resolve(
            AiSettings(
                aiProvider = AiProvider.AZURE_OPENAI.name,
                aiBaseUrl = "https://my-resource.openai.azure.com",
                aiModel = "deployment"
            ),
            apiKey = "azure-key"
        )
        assertNotNull(configured)
    }

    @Test
    fun testOpenAIBlankBaseUrlFallsBackToProviderDefault() {
        val config = AiRuntimeConfig.resolve(
            AiSettings(aiProvider = AiProvider.OPENAI.name, aiBaseUrl = "", aiModel = ""),
            apiKey = "sk-test"
        )
        assertNotNull(config)
        assertEquals(AiProvider.OPENAI.defaultBaseUrl, config!!.baseUrl)
        assertEquals(AiProvider.OPENAI.defaultModel, config.model)
    }

    @Test
    fun testOllamaNeedsNoApiKey() {
        val config = AiRuntimeConfig.resolve(
            AiSettings(aiProvider = AiProvider.OLLAMA.name, aiBaseUrl = "", aiModel = ""),
            apiKey = ""
        )
        assertNotNull(config)
        assertEquals(AiProvider.OLLAMA.defaultBaseUrl, config!!.baseUrl)
    }

    @Test
    fun testMissingApiKeyReturnsNull() {
        val config = AiRuntimeConfig.resolve(
            AiSettings(aiProvider = AiProvider.OPENAI.name),
            apiKey = ""
        )
        assertNull(config)
    }

    @Test
    fun testLegacyZeroContextWindowFallsBackToProviderDefault() {
        val config = AiRuntimeConfig.resolve(
            AiSettings(
                aiProvider = AiProvider.DEEPSEEK.name,
                aiContextWindow = 0
            ),
            apiKey = "sk-deepseek"
        )
        assertNotNull(config)
        assertEquals(AiProvider.DEEPSEEK.contextWindow, config!!.contextWindow)
    }

    @Test
    fun testUnknownProviderNameFallsBackToOpenAI() {
        val config = AiRuntimeConfig.resolve(
            AiSettings(aiProvider = "NOT_A_PROVIDER"),
            apiKey = "sk-test"
        )
        assertNotNull(config)
        assertEquals(AiProvider.OPENAI, config!!.provider)
    }

    @Test
    fun testCustomProviderWithoutModelIsUnconfigured() {
        val config = AiRuntimeConfig.resolve(
            AiSettings(aiProvider = AiProvider.CUSTOM.name, aiBaseUrl = "", aiModel = ""),
            apiKey = ""
        )
        assertNull("Custom has no default model, so it cannot resolve without one", config)
    }
}
