# MAYA AI V3

## Current foundation

- The existing Compose dashboard and abstract avatar placeholder are preserved. No permanent character art is bundled.
- Chat currently uses a deterministic, on-device Hindi/English offline fallback; it is not a generative AI model.
- Conversation history is stored locally, encrypted with AES-GCM using an Android Keystore key, and limited to the latest 100 messages. Clear saved conversation from Settings. If encrypted memory cannot be read or written, the UI reports that state rather than treating it as saved.
- Android backup is disabled so encrypted conversation data cannot be restored without its device-bound key. Cleartext network traffic is disabled.
- Gemini, ChatGPT, DeepSeek, Groq, Hindi speech output, camera capture, web search, and phone actions have integration contracts only. They are not connected or active.
- API credentials must remain on a trusted HTTPS backend; do not put provider keys in the Android app or repository. Phone actions must be presented for explicit user confirmation before any implementation executes them.

The app remains on its existing Android Gradle Plugin, Kotlin, Compose, SDK, and Java 17 configuration. Build with Gradle 8.13 and JDK 17; use `:app:compileDebugKotlin` for a source check without assembling an APK.