package com.itangcent.easyapi.core.ai

import com.itangcent.easyapi.testFramework.EasyApiLightCodeInsightFixtureTestCase
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.runBlocking
import java.net.InetSocketAddress
import java.net.URI
import java.util.Collections

/**
 * Tests for the [AiProvider.AIMLAPI] preset: it targets the exact
 * `api.aimlapi.com` host, is served by the OpenAI-compatible client, and the
 * API key is sent only to the configured base URL (never to a host the
 * server redirects to).
 */
class AimlapiProviderTest : EasyApiLightCodeInsightFixtureTestCase() {

    fun testPresetTargetsExactAimlapiHost() {
        val provider = AiProvider.AIMLAPI
        assertEquals("AI/ML API", provider.displayName)
        val uri = URI(provider.defaultBaseUrl!!)
        assertEquals("https", uri.scheme)
        assertEquals("api.aimlapi.com", uri.host)
        assertEquals("/v1", uri.path)
        assertTrue(provider.openAiCompatible)
        assertTrue(provider.requiresApiKey)
        assertEquals("openai/gpt-5.4-mini", provider.defaultModel)
        assertEquals(128_000, provider.contextWindow)
    }

    fun testPresetResolvesFromPersistedName() {
        // Settings persist the provider by enum name.
        assertEquals(AiProvider.AIMLAPI, AiProvider.valueOf("AIMLAPI"))
    }

    fun testFactoryServesPresetWithOpenAiClient() {
        val service = AIServiceFactory.create(config(AiProvider.AIMLAPI.defaultBaseUrl!!))
        assertTrue(service is LangChain4jAIService)
    }

    fun testApiKeyIsSentToBaseUrlAndNotFollowedOnRedirect() = runBlocking {
        val foreignAuth = Collections.synchronizedList(mutableListOf<String?>())
        val foreign = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).apply {
            createContext("/") { ex ->
                foreignAuth += ex.requestHeaders.getFirst("Authorization")
                val body = CHAT_RESPONSE.toByteArray()
                ex.responseHeaders.add("Content-Type", "application/json")
                ex.sendResponseHeaders(200, body.size.toLong())
                ex.responseBody.use { it.write(body) }
            }
            start()
        }
        val primaryAuth = Collections.synchronizedList(mutableListOf<String?>())
        val primary = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).apply {
            createContext("/") { ex ->
                primaryAuth += ex.requestHeaders.getFirst("Authorization")
                ex.responseHeaders.add(
                    "Location",
                    "http://127.0.0.1:${foreign.address.port}${ex.requestURI.path}"
                )
                ex.sendResponseHeaders(307, -1)
                ex.close()
            }
            start()
        }
        try {
            val service = AIServiceFactory.create(
                config("http://127.0.0.1:${primary.address.port}/v1")
            )
            service.testConnection()
            // The client may retry the failed call; every attempt goes to the base URL.
            assertFalse("base URL should receive the request", primaryAuth.isEmpty())
            assertTrue(primaryAuth.all { it == "Bearer test-key" })
            assertTrue(
                "API key must not reach the redirect target",
                foreignAuth.none { it?.contains("test-key") == true }
            )
        } finally {
            primary.stop(0)
            foreign.stop(0)
        }
    }

    private fun config(baseUrl: String) = AiRuntimeConfig(
        provider = AiProvider.AIMLAPI,
        baseUrl = baseUrl,
        apiKey = "test-key",
        model = AiProvider.AIMLAPI.defaultModel!!,
        requestTimeoutSec = 10,
        maxRequests = 1
    )

    private companion object {
        const val CHAT_RESPONSE = """{"id":"x","object":"chat.completion","created":0,"model":"m",""" +
            """"choices":[{"index":0,"message":{"role":"assistant","content":"pong"},"finish_reason":"stop"}]}"""
    }
}
