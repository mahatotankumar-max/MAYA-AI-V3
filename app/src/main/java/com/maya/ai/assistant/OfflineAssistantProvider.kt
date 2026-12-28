package com.maya.ai.assistant

class OfflineAssistantProvider {
    fun reply(prompt: String, preferredName: String): String {
        val normalizedPrompt = prompt.trim().lowercase()
        val name = preferredName.trim()
        val salutation = if (name.isBlank()) "नमस्ते!" else "नमस्ते, $name!"

        return when {
            normalizedPrompt.isBlank() -> "कृपया अपना संदेश लिखें।"
            normalizedPrompt.contains("नमस्ते") ||
                normalizedPrompt.startsWith("नमस्कार") ||
                normalizedPrompt.startsWith("hello") ||
                normalizedPrompt.startsWith("hi ") ||
                normalizedPrompt == "hi" -> "$salutation मैं अभी ऑफलाइन बेसिक मोड में हूँ।"
            normalizedPrompt.contains("तुम कौन") ||
                normalizedPrompt.contains("who are you") -> "मैं MAYA AI V3 का ऑफलाइन बेसिक मोड हूँ।"
            normalizedPrompt.contains("मेरा नाम") ||
                normalizedPrompt.contains("my name") ->
                if (name.isBlank()) {
                    "आप अपना नाम Settings में जोड़ सकते हैं।"
                } else {
                    "आपने मुझे आपको $name कहने के लिए कहा है।"
                }
            else -> "मैं अभी ऑफलाइन बेसिक मोड में हूँ। बाहरी AI सेवा कनेक्ट नहीं है।"
        }
    }
}
