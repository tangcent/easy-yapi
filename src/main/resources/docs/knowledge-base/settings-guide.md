# EasyYapi Settings Guide

This guide documents every setting in **Settings → EasyYapi**. Settings are organized into tabs: General, Postman, YApi, HTTP, Intelligent, Extensions, Remote, Rules, AI, gRPC, and Environments. Each section below covers one tab, listing every field with its label, default value, effect, and the underlying `Settings` property name.

> **Tip:** Project-level settings override application-level settings. Use the gear icon in the settings dialog to switch scope.

---

## Table of Contents

1. [General](#general)
2. [Postman](#postman)
3. [YApi](#yapi)
4. [HTTP](#http)
5. [Intelligent](#intelligent)
6. [Extensions](#extensions)
7. [Rules](#rules)
8. [AI](#ai)
9. [gRPC](#grpc)
10. [Environments](#environments)
11. [Markdown Template Reference](#markdown-template-reference)

---

## General

Framework recognition and output formatting.

| Field | Default | Effect | Property |
|-------|---------|--------|----------|
| Enable Feign | `false` | Recognize Spring Cloud Feign clients as API endpoints | `feignEnable` |
| Enable JAX-RS | `true` | Recognize JAX-RS `@Path` / `@GET` / `@POST` annotations | `jaxrsEnable` |
| Enable Actuator | `false` | Recognize Spring Boot Actuator endpoints | `actuatorEnable` |
| Path Multi | `ALL` | Controls multi-path handling mode (`ALL`, `FIRST`, `LAST`) | `pathMulti` |
| Infer Return Main | `true` | Extract the inner type of wrapper types (e.g., `Mono<T>` → `T`) | `inferReturnMain` |
| Query Expanded | `true` | Expand query parameters in the exported tree | `queryExpanded` |
| Form Expanded | `true` | Expand form parameters in the exported tree | `formExpanded` |
| Remove API Name in Description | `true` | When the exported description's first non-blank line equals the API name, drop that line (the name and description come from the same comment) | `removeDuplicateTitleFromDescription` |
| Output Charset | `UTF-8` | Character encoding for exported files | `outputCharset` |
| Log Level | `100` (SILENT) | Console verbosity. Lower = more verbose. `100`=SILENT, `50`=WARN, `20`=INFO, `10`=DEBUG, `0`=TRACE | `logLevel` |
| API Scanning | `true` | Master toggle for API scanning. When `false`, auto-scan, concurrent scan, and the gutter icon (which navigates via the API index) are all forced off. | `apiScanEnabled` |
| Gutter Icon | `true` | Show gutter icons for API endpoints in the editor (only effective when API scanning is enabled) | `gutterIconEnabled` |
| Copy API URL | `true` | Show the **Copy API URL** context-menu action, which copies the address (`METHOD /path`) of every selected endpoint | `copyApiUrlEnabled` |
| Search Everywhere | `true` | List API endpoints in IntelliJ's Search Everywhere under their own **APIs** tab. Reads the retained API index, which an API Explorer refresh refills even while API scanning is off, so it is independent of the API Scanning toggle. | `searchEverywhereEnabled` |
| Switch Notice | `true` | Show a notification when switching settings scope | `switchNotice` |

---

## Postman

Postman collection export configuration.

| Field | Default | Effect | Property |
|-------|---------|--------|----------|
| Postman Token | *(empty)* | Postman API token for collection upload | `postmanToken` |
| Postman Workspace | *(empty)* | Target workspace ID for Postman uploads | `postmanWorkspace` |
| Postman Export Mode | `CREATE_NEW` | Export mode: `CREATE_NEW`, `UPDATE`, or `OVERWRITE` | `postmanExportMode` |
| Postman Collections | *(empty)* | Comma-separated collection IDs for update mode | `postmanCollections` |
| Build Example | `true` | Include example responses in the collection | `postmanBuildExample` |
| Wrap Collection | `false` | Wrap endpoints in a top-level folder | `wrapCollection` |
| Auto Merge Script | `false` | Automatically merge pre/post scripts | `autoMergeScript` |
| JSON5 Format Type | `EXAMPLE_ONLY` | JSON5 body format: `EXAMPLE_ONLY` or `SCHEMA_AND_EXAMPLE` | `postmanJson5FormatType` |

---

## YApi

YApi server export configuration.

| Field | Default | Effect | Property |
|-------|---------|--------|----------|
| YApi Server | *(empty)* | YApi server URL (e.g., `http://yapi.example.com`) | `yapiServer` |
| YApi Tokens | *(empty)* | Project tokens for YApi upload (newline-separated) | `yapiTokens` |
| Enable URL Templating | `true` | Enable URL variable templating | `enableUrlTemplating` |
| YApi Export Mode | `ALWAYS_UPDATE` | Export mode: `ALWAYS_UPDATE`, `NEW_ONLY`, or `UPDATE_ONLY` | `yapiExportMode` |
| Request Body JSON5 | `false` | Use JSON5 format for request bodies | `yapiReqBodyJson5` |
| Response Body JSON5 | `false` | Use JSON5 format for response bodies | `yapiResBodyJson5` |

---

## HTTP

HTTP client behavior for API calls (YApi upload, remote config fetch, AI provider calls).

| Field | Default | Effect | Property |
|-------|---------|--------|----------|
| HTTP Timeout | `30` (seconds) | Timeout for HTTP requests | `httpTimeOut` |
| Unsafe SSL | `false` | Skip SSL certificate verification | `unsafeSsl` |
| HTTP Client | `APACHE` | HTTP client implementation: `APACHE` or `OKHTTP` | `httpClient` |

---

## Intelligent

Smart inference and auto-detection.

| Field | Default | Effect | Property |
|-------|---------|--------|----------|
| Auto Scan Enabled | `true` | Automatically scan the project for API endpoints (only effective when API scanning is enabled) | `autoScanEnabled` |
| Concurrent Scan | `false` | Use parallel scanning for faster discovery (only effective when API scanning is enabled) | `concurrentScanEnabled` |
| Enum Field Auto Infer | `false` | Automatically infer enum field values | `enumFieldAutoInferEnabled` |

---

## Extensions

Plugin extension codes for custom behavior.

| Field | Default | Effect | Property |
|-------|---------|--------|----------|
| Extension Configs | *(default codes)* | Extension configuration codes (comma-separated) | `extensionConfigs` |

Codes are comma-separated. An extension that is enabled by default stays
enabled unless it is written as `-<code>` — for example `spring,-swagger` keeps
every default extension except `swagger`. Unchecking an extension in the
**Extensions** tab persists an explicit `-<code>` entry, so a deselected
default extension stays deselected after save + reopen instead of falling back
to its default.

---

## Rules

Rule file management. EasyYapi 3.0 discovers rule files by **folder**, not by
an explicit list. The tab has three sub-tabs — **Project**,
**Global**, **Remote**. The tab itself carries no action bar; the AI assistant
lives in the Rule File Editor dialog opened from a rule file row (see
[Rule File Editor dialog](#rule-file-editor-dialog)).

### Project sub-tab

Lists every regular file in `<project>/.easyapi/` (editable: add / edit /
rename / remove). Below it, a read-only list shows **legacy**
`.easy.api.config*` files discovered by walking up from the project root
(toggle Enabled only — no add / remove). The Enabled checkbox round-trips
through `Settings.disabledAutoRuleFiles`.

| Field | Default | Effect | Property |
|-------|---------|--------|----------|
| `.easyapi/` files | *(empty)* | Discovered automatically from the folder. Add creates a new file; Remove deletes it from disk. | *(folder-based — no property)* |
| Disabled Auto Rule Files | *(empty)* | Array of auto-detected / `.easyapi/` file paths the user has unchecked. | `disabledAutoRuleFiles` |

### Global sub-tab

Lists every regular file in `~/.easyapi/` (editable: add / edit / rename /
remove). The Enabled checkbox round-trips through
`Settings.disabledGlobalRuleFiles`.

| Field | Default | Effect | Property |
|-------|---------|--------|----------|
| `~/.easyapi/` files | *(empty)* | Discovered automatically from the folder. | *(folder-based — no property)* |
| Disabled Global Rule Files | *(empty)* | Array of global file paths the user has unchecked. | `disabledGlobalRuleFiles` |

### Remote sub-tab

Remote configuration sources (URLs that return rule/config content).

| Field | Default | Effect | Property |
|-------|---------|--------|----------|
| Remote Config | *(empty)* | Array of remote config URLs | `remoteConfig` |

### Rule File Editor dialog

Add / edit on a rule file row opens the Rule File Editor dialog, whose bottom
bar hosts the AI assistant:

- **Chat** — reveals the inline AI chat panel. Type a request in natural
  language; the assistant reads your rules, reasons, and proposes content.
- **Magic** — runs a built-in "review and improve" instruction that also asks
  the assistant to detect custom framework patterns that lack a rule.

---

## AI

Dedicated tab for AI provider configuration (rule-authoring assistant).
Formerly the **Other (AI Assistant)** tab; promoted to a top-level tab in the
3.0 rework.

| Field | Default | Effect | Property |
|-------|---------|--------|----------|
| AI Provider | `OPENAI` | Any provider in `AiProvider`: OpenAI, Anthropic, Google Gemini, Azure OpenAI, Ollama, OpenRouter, DeepSeek, Groq, Mistral, xAI, Moonshot/Kimi, Zhipu GLM, Alibaba DashScope (Qwen), Volcengine Ark (Doubao), SiliconFlow, and more OpenAI-compatible hosts. Use `Custom (OpenAI-compatible)` for a LiteLLM proxy or any other compatible server. | `aiProvider` |
| Base URL | *(provider default)* | API base URL. Auto-filled when the provider changes. Anthropic and Gemini leave it blank because their SDK owns the endpoint; Azure OpenAI requires the per-resource endpoint. | `aiBaseUrl` |
| API Key | *(stored in PasswordSafe)* | API key for the provider. Stored securely in IntelliJ's `PasswordSafe`. Not required for `Ollama`, `LM Studio`, or a keyless `Custom` server. | *(not in Settings — stored in PasswordSafe)* |
| Model | *(provider default)* | Model name (e.g., `gpt-5.4-mini`, `claude-haiku-5-5`, `gemini-3.8-flash`, `qwen3`). Azure OpenAI expects the deployment name. | `aiModel` |
| Request Timeout | `60` (seconds) | Per-request timeout for AI API calls | `aiRequestTimeoutSec` |
| Max Requests | `100` | The maximum number of requests to allow per-turn when using an agent. When the limit is reached, will ask to confirm to continue. | `aiMaxRequests` |
| Context Window | *(provider default)* | Model context window in tokens; used to derive how much conversation history the agent keeps. Auto-filled from the provider and editable. | `aiContextWindow` |

### Test Connection button

Validates the current configuration by sending a minimal test request to the provider. The button is disabled while the test is running and shows "Testing…". Results are surfaced as a notification balloon (success or failure). The test uses the **on-screen** field values, not persisted settings — so you can verify before clicking Apply/OK.

### Auto-detect button

Scans the local device for credentials, in this order:

1. **Environment variables** — in priority order: `OPENAI_API_KEY`, `ANTHROPIC_API_KEY`, `GEMINI_API_KEY` / `GOOGLE_API_KEY`, `DEEPSEEK_API_KEY`, `MOONSHOT_API_KEY` / `KIMI_API_KEY`, `ZHIPU_API_KEY` / `ZHIPUAI_API_KEY`, `GROQ_API_KEY`, `MISTRAL_API_KEY`, `XAI_API_KEY`, `OPENROUTER_API_KEY`, `TOGETHER_API_KEY`, `FIREWORKS_API_KEY`, `DEEPINFRA_API_KEY`, `PERPLEXITY_API_KEY`, `CEREBRAS_API_KEY`, `NEBIUS_API_KEY`, `SAMBANOVA_API_KEY`, `DASHSCOPE_API_KEY`, `ARK_API_KEY`, `SILICONFLOW_API_KEY`, `AZURE_AI_API_KEY`, `GITHUB_MODELS_TOKEN`, `AZURE_OPENAI_API_KEY` (+ `AZURE_OPENAI_ENDPOINT`), and `OLLAMA_HOST`. `GITHUB_TOKEN` is deliberately ignored — it is the gh CLI's token and would hijack the result on most developer machines.
2. **CLI tool configs** — Codex CLI (`~/.codex/auth.json`), Claude Code (`~/.claude/.credentials.json`, API keys only — its OAuth token is not usable as an API key), plain OpenAI/Gemini key files, and the legacy Cursor JSON on macOS/Windows/Linux.
3. **Local servers** — Ollama (`:11434`), LM Studio (`:1234`), LiteLLM (`:4000`), and vLLM (`:8000`, also requires its `/version` endpoint so a dev server on the same port is not mistaken for vLLM).

When several credentials are found, the highest-priority one is pre-filled and the others are listed in the status line so you can switch manually. Local servers have no default model, so fill in the model name before clicking Apply.

---

## gRPC

gRPC support configuration.

| Field | Default | Effect | Property |
|-------|---------|--------|----------|
| Enable gRPC | `true` | Recognize gRPC service definitions | `grpcEnable` |
| gRPC Call Enabled | `false` | Enable gRPC call execution from the API Explorer | `grpcCallEnabled` |
| Artifact Configs | *(empty)* | Array of protobuf artifact configuration strings | `grpcArtifactConfigs` |
| Additional Jars | *(empty)* | Array of additional JAR paths for gRPC stub resolution | `grpcAdditionalJars` |
| Repositories | *(empty)* | Array of repository URLs for artifact resolution | `grpcRepositories` |

---

## Environments

Environment variable management for export and script execution.

| Field | Default | Effect | Property |
|-------|---------|--------|----------|
| Project Environments | *(empty)* | Project-scoped environment definitions (JSON) | `projectEnvironments` |
| Global Environments | *(empty)* | Application-scoped environment definitions (JSON) | `globalEnvironments` |

---

## Markdown Template Reference

Custom Markdown export templates (`.md.tpl` files in `src/main/resources/markdown/templates/`) use a Handlebars-like syntax. This section documents the body-view API introduced in the BodyView refactor.

### BodyView API

Each HTTP/gRPC body or response is exposed as a `BodyView` object with:

| Property | Type | Description |
|----------|------|-------------|
| `model` | `ObjectModel` | The structured body model (Object, Array, Single, or MapModel). |
| `fields` | `List<FieldView>` | Pre-flattened field list for table/list rendering. |

**Method calls** (evaluated lazily at render time):

| Method | Returns | Description |
|--------|---------|-------------|
| `body.asDemo()` | `String` | Plain JSON demo string (no code fence). |
| `body.asJson()` | `String` | Alias of `asDemo()` — byte-identical output. |
| `body.asJson5()` | `String` | JSON5 demo with inline comments (field descriptions). |

### FieldView fields

Each entry in `body.fields` exposes:

| Field | Type | Description |
|-------|------|-------------|
| `name` | `String` | Field name (empty for primitive bodies). |
| `type` | `String` | Type label (e.g. `"string"`, `"object[]"`, `"map"`). |
| `desc` | `String` | Description = comment + options joined with `<br>`. |
| `required` | `Boolean` | Whether the field is required. |
| `defaultValue` | `String?` | Default value (empty string if null). |
| `depth` | `Int` | Nesting depth (0 = top-level). |
| `indent` | `String` | Pre-computed indent prefix (`&ensp;&ensp;`×depth + `&#124;─`). Use raw interpolation `{{{f.indent}}}` to preserve HTML entities. |
| `hasChildren` | `Boolean` | Whether the field has nested children. |
| `childrenCount` | `Int` | Number of direct children. |
| `structuralKind` | `String` | One of `OBJECT`, `ARRAY`, `MAP`, `PRIMITIVE`. |

### Body variant behavior

| Body type | `fields` content |
|-----------|-----------------|
| Object | One `FieldView` per top-level field; nested fields at depth > 0. |
| Array<Object> | `[0]` item fields at depth 1. |
| Primitive (Single) | One synthetic field: `name=""`, `type=model.type`, `desc=""`. |
| Map | Two synthetic fields: `key` + `value`, both `structuralKind=MAP`. |
| Recursive | Finite — cycle-safe via `ObjectModelVisitTracker` (max 2 visits per object identity). |

### Recipe: table rendering

```handlebars
{{#if api.http.body}}
**Request Body:**

| name | type | desc |
| ------------ | ------------ | ------------ |
{{#each api.http.body.fields as f}}| {{{f.indent}}}{{f.name}} | {{f.type}} | {{f.desc}} |
{{/each}}

**Request Demo:**

```json
{{{api.http.body.asDemo()}}}
```
{{/if}}
```

> **Note:** Use `{{{f.indent}}}` (triple braces, raw) for the indent prefix so HTML entities like `&ensp;` survive unescaped. Use `{{f.name}}` (double braces) for the name so it gets markdown-escaped.

### Recipe: list rendering

```handlebars
{{#each api.http.body.fields as f}}
{{{f.indent}}}{{f.name}} ({{f.type}}) — {{f.desc}}
{{/each}}
```

### Recipe: JSON5 demo with comments

```handlebars
```json5
{{{api.http.body.asJson5()}}}
```
```

### Breaking change: migration from `body.rows` / `body.demo`

**Removed** (v3.0 BodyView refactor):
- `body.rows` — replaced by `body.fields`
- `body.demo` — replaced by `body.asDemo()`

**Before (old):**
```handlebars
{{#each api.http.body.rows as r}}| {{r.name}} | {{r.type}} | {{r.desc}} |
{{/each}}
{{#if api.http.body.demo}}
```json
{{{api.http.body.demo}}}
```
{{/if}}
```

**After (new):**
```handlebars
{{#each api.http.body.fields as f}}| {{{f.indent}}}{{f.name}} | {{f.type}} | {{f.desc}} |
{{/each}}
```json
{{{api.http.body.asDemo()}}}
```
```

Key differences:
1. `r.name` (which included the indent prefix) is split into `{{{f.indent}}}` (raw) + `{{f.name}}` (escaped).
2. `body.demo` (a pre-computed string) is now `body.asDemo()` (a method call, evaluated lazily).
3. The `{{#if body.demo}}` conditional is removed — the demo is always present when a body exists.

### Engine v1 limitations

- **No chained method calls:** `body.asJson5().trim()` renders empty + an info log. Only a single method call per expression is supported.
- **No template recursion:** `{{#each}}` does not support recursive partials.
- **`meta.*` is always built-in:** `meta.date(...)`, `meta.time(...)` always resolve to built-in functions, never to model fields.
