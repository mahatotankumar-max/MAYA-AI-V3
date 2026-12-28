# MAYA AI V3

## Assistant foundation

- The existing Compose dashboard and abstract avatar placeholder are preserved. No permanent character art is bundled.
- Offline mode uses deterministic local Hindi/English replies; it is not a generative model.
- Gemini, OpenAI ChatGPT, DeepSeek, and Groq can be selected and configured in Settings with a model, API key, and optional custom HTTPS endpoint. Gemini uses `x-goog-api-key`; the other providers use Bearer authentication and their OpenAI-compatible chat-completions format.
- API keys are encrypted with AES-GCM using an Android Keystore key. Keys are not included in source, logs, request URLs, or repository configuration. Custom endpoints must use HTTPS and cannot include URL credentials, query strings, or fragments; redirects are blocked.
- Provider requests run asynchronously, have connection/read and payload limits, and display sanitized errors. A provider is only reported as responding after a successful HTTP response with parsed response text. Configure credentials only for endpoints you trust; remote chat content is sent to the selected provider.
- Conversation history is stored locally, encrypted with a separate Android Keystore key, and limited to the latest 100 messages. Clear saved history from Settings. Android backup and cleartext network traffic are disabled.
- Hindi speech output, camera capture, web search, and phone actions remain integration contracts only; they are not connected or active. Phone actions must require explicit user confirmation before any implementation executes.

The existing Android Gradle Plugin, Kotlin, Compose, SDK, and Java 17 configuration is unchanged. Build with Gradle 8.13 and JDK 17. Use `:app:compileDebugKotlin` for a source check without assembling an APK.