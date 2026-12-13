package com.itangcent.easyapi.core.ai.credentials

import com.google.gson.reflect.TypeToken
import com.itangcent.easyapi.core.ai.AiProvider
import com.itangcent.easyapi.core.ai.credentials.DetectionResult.Hit
import com.itangcent.easyapi.core.logging.IdeaLog
import com.itangcent.easyapi.core.util.json.GsonUtils
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withTimeout
import java.io.File
import kotlin.time.Duration.Companion.milliseconds

/**
 * Result of a credential auto-detect scan.
 *
 * Sealed so callers (the settings UI + tests) must handle every case
 * explicitly — no silent fallthrough.
 */
sealed class DetectionResult {

    /** No credentials found on the local device. */
    object Miss : DetectionResult()

    /**
     * One credential found.
     *
     * @param provider Which provider to configure.
     * @param sourceLabel Human-readable source for the summary notification
     * (e.g. `"env var OPENAI_API_KEY"`, `"~/.claude/credentials.json"`).
     * Never contains the key itself.
     * @param apiKey The discovered key, or `null` for providers that don't
     * need one (Ollama, local LiteLLM proxy).
     * @param baseUrl Optional non-default base URL (e.g. Codex CLI's proxy).
     * @param model Optional model hint from the discovered config.
     */
    data class Hit(
        val provider: AiProvider,
        val sourceLabel: String,
        val apiKey: String?,
        val baseUrl: String? = null,
        val model: String? = null
    ) : DetectionResult()

    /**
     * Multiple credentials found; [primary] is pre-filled and [others] are
     * listed in the summary notification so the user can switch manually.
     */
    data class MultipleFound(
        val primary: Hit,
        val others: List<Hit>
    ) : DetectionResult()
}

/**
 * Scans the local device for AI provider credentials.
 *
 * Implementations MUST be side-effect-free: no writes, no env-var mutation,
 * no remote probes (localhost only). The scan returns a [DetectionResult];
 * the caller decides whether to persist.
 */
interface CredentialScanner {
    suspend fun scan(): DetectionResult
}

/**
 * Production scanner. Composes three injected probes (env / fs / http) so
 * unit tests can swap each independently.
 *
 * @param env Environment-variable map (default: `System.getenv()`).
 * @param fs Filesystem abstraction (default: [DefaultCredentialFileSystem]).
 * @param httpProbe HEAD probe (default: [DefaultLocalhostHttpProbe]).
 * @param userHome User's home directory path — file probes are resolved
 * relative to this and checked with `startsWith` after canonicalisation
 * (path-traversal guard).
 */
class DefaultCredentialScanner(
    private val env: Map<String, String> = System.getenv(),
    private val fs: CredentialFileSystem = DefaultCredentialFileSystem,
    private val httpProbe: LocalhostHttpProbe = DefaultLocalhostHttpProbe,
    private val userHome: String = System.getProperty("user.home")
) : CredentialScanner, IdeaLog {

    private val mapType = object : TypeToken<Map<String, Any?>>() {}.type

    override suspend fun scan(): DetectionResult = try {
        withTimeout(SCAN_TIMEOUT_MS.milliseconds) {
            coroutineScope {
                // Run the three probe groups in priority order. Each returns a
                // List<Hit> (may be empty). We keep all hits to build
                // MultipleFound when more than one is found.
                val envHits = probeEnvVars()
                val cliHits = probeCliConfigs()
                val serverHits = probeLocalServers()

                val allHits = envHits + cliHits + serverHits
                when {
                    allHits.isEmpty() -> DetectionResult.Miss
                    allHits.size == 1 -> allHits.single()
                    else -> DetectionResult.MultipleFound(
                        primary = allHits.first(),
                        others = allHits.drop(1)
                    )
                }
            }
        }
    } catch (e: kotlinx.coroutines.TimeoutCancellationException) {
        // Fail closed: a hung probe must not crash the UI button handler.
        LOG.warn("CredentialScanner: scan timed out after ${SCAN_TIMEOUT_MS}ms", e)
        DetectionResult.Miss
    }

    // ---------------------------------------------------------------------------
    // Probe 1 — Environment variables (highest priority)
    // ---------------------------------------------------------------------------

    private fun probeEnvVars(): List<Hit> {
        val hits = mutableListOf<Hit>()

        /** Records the first non-blank value among [names] for [provider]. */
        fun addSecret(provider: AiProvider, vararg names: String) {
            val name = names.firstOrNull { !env[it].isNullOrBlank() } ?: return
            hits += Hit(
                provider = provider,
                sourceLabel = "env var $name",
                apiKey = env.getValue(name).trim()
            )
        }

        addSecret(AiProvider.OPENAI, "OPENAI_API_KEY")
        addSecret(AiProvider.ANTHROPIC, "ANTHROPIC_API_KEY")
        addSecret(AiProvider.GEMINI, "GEMINI_API_KEY", "GOOGLE_API_KEY")
        addSecret(AiProvider.DEEPSEEK, "DEEPSEEK_API_KEY")
        addSecret(AiProvider.MOONSHOT, "MOONSHOT_API_KEY", "KIMI_API_KEY")
        addSecret(AiProvider.ZHIPU, "ZHIPU_API_KEY", "ZHIPUAI_API_KEY", "GLM_API_KEY")
        addSecret(AiProvider.GROQ, "GROQ_API_KEY")
        addSecret(AiProvider.MISTRAL, "MISTRAL_API_KEY")
        addSecret(AiProvider.XAI, "XAI_API_KEY")
        addSecret(AiProvider.OPENROUTER, "OPENROUTER_API_KEY")
        addSecret(AiProvider.TOGETHER_AI, "TOGETHER_API_KEY", "TOGETHERAI_API_KEY")
        addSecret(AiProvider.FIREWORKS_AI, "FIREWORKS_API_KEY")
        addSecret(AiProvider.DEEPINFRA, "DEEPINFRA_API_KEY")
        addSecret(AiProvider.PERPLEXITY, "PERPLEXITY_API_KEY")
        addSecret(AiProvider.CEREBRAS, "CEREBRAS_API_KEY")
        addSecret(AiProvider.NEBIUS, "NEBIUS_API_KEY")
        addSecret(AiProvider.SAMBANOVA, "SAMBANOVA_API_KEY")
        addSecret(AiProvider.DASHSCOPE, "DASHSCOPE_API_KEY")
        addSecret(AiProvider.VOLCENGINE_ARK, "ARK_API_KEY")
        addSecret(AiProvider.SILICONFLOW, "SILICONFLOW_API_KEY", "SILICONFLOW_API_TOKEN")
        addSecret(AiProvider.AZURE_AI, "AZURE_AI_API_KEY", "AZURE_INFERENCE_CREDENTIAL")
        // GitHub Models only accepts a purpose-made token here. Deliberately
        // NOT `GITHUB_TOKEN`: that is the gh CLI's token, present on most
        // developer machines, and would hijack the primary detection result.
        addSecret(AiProvider.GITHUB_MODELS, "GITHUB_MODELS_TOKEN")

        // Azure OpenAI also needs its per-resource endpoint.
        env["AZURE_OPENAI_API_KEY"]?.takeIf { it.isNotBlank() }?.let {
            hits += Hit(
                provider = AiProvider.AZURE_OPENAI,
                sourceLabel = "env var AZURE_OPENAI_API_KEY",
                apiKey = it.trim(),
                baseUrl = env["AZURE_OPENAI_ENDPOINT"]?.trim()?.trimEnd('/')?.takeIf { it.isNotBlank() }
            )
        }
        env["OLLAMA_HOST"]?.takeIf { it.isNotBlank() }?.let {
            // Ollama needs no key — its mere presence (even if pointing at the
            // default port) is a strong signal. `OLLAMA_HOST` is usually a bare
            // `host:port`, so normalize it into a usable base URL.
            hits += Hit(
                provider = AiProvider.OLLAMA,
                sourceLabel = "env var OLLAMA_HOST",
                apiKey = null,
                baseUrl = normalizeOllamaBaseUrl(it)
            )
        }
        return hits
    }

    /**
     * Normalizes `OLLAMA_HOST` into the server root the Ollama SDK expects:
     * adds a scheme when missing and drops a trailing `/v1` (the
     * OpenAI-compatible path, which the native SDK must not see).
     */
    private fun normalizeOllamaBaseUrl(raw: String): String {
        val trimmed = raw.trim().trimEnd('/')
        if (trimmed.isEmpty()) return "http://localhost:11434"
        val lower = trimmed.lowercase()
        val withScheme = if (lower.startsWith("http://") || lower.startsWith("https://")) {
            trimmed
        } else {
            "http://$trimmed"
        }
        return withScheme.removeSuffix("/v1")
    }

    // ---------------------------------------------------------------------------
    // Probe 2 — CLI tool config files (medium priority)
    // ---------------------------------------------------------------------------

    private suspend fun probeCliConfigs(): List<Hit> = coroutineScope {
        val probes = listOf(
            // Codex CLI keeps the key in auth.json (config.toml is settings);
            // older builds used config.json.
            async { readCodexCli() },
            // Claude Code stores credentials in a dot-file. The OAuth token in
            // that file is not usable as an API key (see readClaudeCli).
            async { readClaudeCli("~/.claude/.credentials.json") },
            // Legacy / XDG locations kept as fallbacks.
            async { readClaudeCli("~/.claude/credentials.json") },
            async { readClaudeCli("~/.config/claude/credentials.json") },
            // Plain OpenAI / Gemini key files.
            async { readKeyFile("~/.openai/api_key", AiProvider.OPENAI, "~/.openai/api_key") },
            async { readKeyFile("~/.config/openai/api_key.txt", AiProvider.OPENAI, "~/.config/openai/api_key.txt") },
            async { readKeyFile("~/.gemini/api_key", AiProvider.GEMINI, "~/.gemini/api_key") },
            async { readKeyFile("~/.config/gemini/api_key", AiProvider.GEMINI, "~/.config/gemini/api_key") },
            // Cursor — provider detected from stored key prefix.
            async { readCursorCredentials() }
        )
        probes.awaitAll().filterNotNull()
    }

    private fun readCodexCli(): Hit? {
        // Current CLI: `auth.json` holds `OPENAI_API_KEY` (or OAuth tokens,
        // which we cannot use). `config.toml` may point at a custom provider,
        // but we deliberately do not parse TOML for a best-effort probe.
        readSafe("~/.codex/auth.json")?.let { text ->
            val parsed = parseJsonMap(text)
            val key = parsed?.get("OPENAI_API_KEY") as? String
                ?: parsed?.get("api_key") as? String
                ?: parsed?.get("apiKey") as? String
            if (!key.isNullOrBlank()) {
                return Hit(
                    provider = AiProvider.OPENAI,
                    sourceLabel = "~/.codex/auth.json",
                    apiKey = key.trim()
                )
            }
        }
        // Legacy layout.
        val text = readSafe("~/.codex/config.json") ?: return null
        val parsed = parseJsonMap(text) ?: return null

        @Suppress("UNCHECKED_CAST")
        val openai = parsed["openai"] as? Map<String, Any?> ?: parsed
        val key = openai["api_key"] as? String ?: openai["apiKey"] as? String
        val baseUrl = openai["base_url"] as? String ?: openai["baseUrl"] as? String
        if (key.isNullOrBlank()) return null
        return Hit(
            provider = AiProvider.OPENAI,
            sourceLabel = "~/.codex/config.json",
            apiKey = key,
            baseUrl = baseUrl
        )
    }

    private fun readClaudeCli(path: String): Hit? {
        val text = readSafe(path) ?: return null
        val parsed = parseJsonMap(text) ?: return null
        val key = parsed["claudeApiKey"] as? String
            ?: parsed["anthropicApiKey"] as? String
            ?: parsed["apiKey"] as? String
            ?: parsed["key"] as? String
        if (!key.isNullOrBlank()) {
            return Hit(
                provider = AiProvider.ANTHROPIC,
                sourceLabel = path,
                apiKey = key
            )
        }
        // Claude Code normally stores an OAuth session (`claudeAiOauth`), not
        // an API key. Anthropic's API only accepts x-api-key credentials, so
        // pre-filling it would just produce a 401 — report nothing instead.
        val oauth = parsed["claudeAiOauth"] as? Map<*, *>
        if (oauth?.get("accessToken") is String) {
            LOG.info(
                "CredentialScanner: ignoring the Claude Code OAuth token in $path " +
                        "(not usable as an Anthropic API key)"
            )
        }
        return null
    }

    private fun readKeyFile(path: String, provider: AiProvider, label: String): Hit? {
        val text = readSafe(path) ?: return null
        val key = text.trim()
        if (key.isBlank() || key.contains('\n')) return null // multi-line => not a key file
        return Hit(
            provider = provider,
            sourceLabel = label,
            apiKey = key
        )
    }

    private fun readCursorCredentials(): Hit? {
        // Cursor's current credential store is the SQLite `state.vscdb`, which
        // this scanner cannot read without a SQLite driver. Keep probing the
        // legacy JSON file on all three platforms as a best-effort fallback.
        val paths = listOf(
            "~/Library/Application Support/Cursor/User/globalStorage/cursor.credentials",
            "~/AppData/Roaming/Cursor/User/globalStorage/cursor.credentials",
            "~/.config/Cursor/User/globalStorage/cursor.credentials"
        )
        for (path in paths) {
            readCursorCredentialsAt(path)?.let { return it }
        }
        return null
    }

    private fun readCursorCredentialsAt(path: String): Hit? {
        val text = readSafe(path) ?: return null
        val parsed = parseJsonMap(text) ?: return null
        // Cursor stores keys under arbitrary provider names; probe known fields.
        val openai = parsed["openai"] as? String ?: parsed["openai.apiKey"] as? String
        val anthropic = parsed["anthropic"] as? String ?: parsed["anthropic.apiKey"] as? String
        return when {
            !openai.isNullOrBlank() -> Hit(
                provider = AiProvider.OPENAI,
                sourceLabel = path,
                apiKey = openai
            )

            !anthropic.isNullOrBlank() -> Hit(
                provider = AiProvider.ANTHROPIC,
                sourceLabel = path,
                apiKey = anthropic
            )

            else -> null
        }
    }

    // ---------------------------------------------------------------------------
    // Probe 3 — Running local servers (lowest priority)
    // ---------------------------------------------------------------------------

    private suspend fun probeLocalServers(): List<Hit> = coroutineScope {
        // Only run a server probe when no env-var hit already names that
        // server — otherwise the env hit is strictly more specific.
        val probes = mutableListOf<Deferred<Hit?>>()
        if (env["OLLAMA_HOST"].isNullOrBlank()) {
            probes += async {
                // Ollama's native SDK expects the server root.
                probeServer(
                    "http://localhost:11434",
                    "http://localhost:11434",
                    AiProvider.OLLAMA,
                    "Ollama on :11434"
                )
            }
        }
        // OpenAI-compatible servers expose `/v1/models`; a keyless instance
        // answers 200 (a key-protected LiteLLM answers 401 and is skipped).
        probes += async {
            probeServer(
                "http://localhost:1234/v1/models",
                "http://localhost:1234/v1",
                AiProvider.LM_STUDIO,
                "LM Studio on :1234"
            )
        }
        probes += async {
            probeServer(
                "http://localhost:4000/v1/models",
                "http://localhost:4000/v1",
                AiProvider.CUSTOM,
                "LiteLLM proxy on :4000"
            )
        }
        // :8000 is also the default port of most dev servers, so require
        // vLLM's own `/version` endpoint in addition to the model list to
        // avoid mistaking the user's running app for vLLM.
        probes += async {
            probeServer(
                "http://localhost:8000/v1/models",
                "http://localhost:8000/v1",
                AiProvider.CUSTOM,
                "vLLM on :8000",
                additionalProbes = listOf("http://localhost:8000/version")
            )
        }
        probes.awaitAll().filterNotNull()
    }

    private suspend fun probeServer(
        probeUrl: String,
        baseUrl: String,
        provider: AiProvider,
        label: String,
        additionalProbes: List<String> = emptyList()
    ): Hit? {
        val reachable = httpProbe.head(probeUrl, LOCALHOST_PROBE_TIMEOUT_MS) &&
                additionalProbes.all { httpProbe.head(it, LOCALHOST_PROBE_TIMEOUT_MS) }
        return if (reachable) {
            Hit(
                provider = provider,
                sourceLabel = label,
                apiKey = null, // local servers need no key
                baseUrl = baseUrl
            )
        } else {
            null
        }
    }

    // ---------------------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------------------

    /**
     * Reads a file under [userHome] safely. Returns `null` if the file is
     * absent, outside the user's home tree after canonicalisation, or any
     * I/O error occurs (fail closed).
     *
     * The [path] may use `~/` shorthand; we expand it.
     */
    private fun readSafe(path: String): String? {
        val expanded = expandTilde(path)
        val canonical = runCatching { File(expanded).canonicalPath }.getOrNull() ?: return null
        val homeCanonical = runCatching { File(userHome).canonicalPath }.getOrNull() ?: return null
        // Path-traversal guard: refuse anything that escapes
        // the user's home directory tree after canonicalisation.
        if (!canonical.startsWith(homeCanonical)) {
            LOG.warn("CredentialScanner: refusing to read path outside user home: $path")
            return null
        }
        // Pass the expanded (non-canonical) path to the filesystem so the
        // default impl and the fake fs in tests key on the same string.
        return fs.readFile(expanded)
    }

    /** Expands a leading `~/` to [userHome]. Leaves absolute paths untouched. */
    private fun expandTilde(path: String): String =
        if (path.startsWith("~/")) File(userHome, path.substring(2)).path else path

    /** Parses JSON to a `Map<String, Any?>`, failing closed on any error. */
    private fun parseJsonMap(text: String): Map<String, Any?>? = runCatching {
        GsonUtils.fromJson(text, mapType) as? Map<String, Any?>
    }.getOrNull()

    private companion object {
        /** Bounded scan duration so a hung localhost probe can't block the UI. */
        const val SCAN_TIMEOUT_MS = 10_000L

        /** Per-URL connect timeout for localhost HEAD probes. */
        const val LOCALHOST_PROBE_TIMEOUT_MS = 500L
    }
}
