package com.maya.ai.assistant

enum class ModelProvider {
    GEMINI,
    CHATGPT,
    DEEPSEEK,
    GROQ,
    OFFLINE,
}

enum class ConversationRole {
    USER,
    ASSISTANT,
}

data class ConversationMessage(
    val role: ConversationRole,
    val content: String,
)

data class SearchResult(
    val title: String,
    val snippet: String,
    val url: String,
)

data class AvatarAsset(val resourcePath: String)

enum class PhoneAction {
    OPEN_DIALER,
    OPEN_SETTINGS,
    OPEN_URL,
}

interface RemoteAssistantGateway {
    suspend fun complete(
        provider: ModelProvider,
        conversation: List<ConversationMessage>,
    ): String
}

interface HindiSpeechOutput {
    fun speak(text: String)
    fun stop()
}

interface AvatarAssetSource {
    fun permanentAvatarAsset(): AvatarAsset?
}

interface CameraCapture {
    fun requestCapture()
}

interface WebSearchGateway {
    suspend fun search(query: String): List<SearchResult>
}

interface PhoneActionConfirmation {
    fun requestConfirmation(
        action: PhoneAction,
        description: String,
        onConfirmed: () -> Unit,
    )
}
