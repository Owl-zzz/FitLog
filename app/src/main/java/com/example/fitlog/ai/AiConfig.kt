package com.example.fitlog.ai

import android.content.Context

enum class AiProtocol(val label: String) {
    GEMINI("Gemini 协议"),
    OPENAI_COMPAT("OpenAI 兼容协议")
}

enum class AiProviderPreset(
    val displayName: String,
    val protocol: AiProtocol,
    val defaultBaseUrl: String,
    val defaultModel: String
) {
    GEMINI(
        displayName = "Google Gemini",
        protocol = AiProtocol.GEMINI,
        defaultBaseUrl = "https://generativelanguage.googleapis.com/v1beta",
        defaultModel = "gemini-2.5-flash"
    ),
    DEEPSEEK(
        displayName = "DeepSeek",
        protocol = AiProtocol.OPENAI_COMPAT,
        defaultBaseUrl = "https://api.deepseek.com/v1",
        defaultModel = "deepseek-chat"
    ),
    QWEN(
        displayName = "通义千问",
        protocol = AiProtocol.OPENAI_COMPAT,
        defaultBaseUrl = "https://dashscope.aliyuncs.com/compatible-mode/v1",
        defaultModel = "qwen-plus"
    ),
    KIMI(
        displayName = "Kimi",
        protocol = AiProtocol.OPENAI_COMPAT,
        defaultBaseUrl = "https://api.moonshot.cn/v1",
        defaultModel = "moonshot-v1-8k"
    ),
    OPENAI(
        displayName = "OpenAI",
        protocol = AiProtocol.OPENAI_COMPAT,
        defaultBaseUrl = "https://api.openai.com/v1",
        defaultModel = "gpt-4o-mini"
    ),
    CUSTOM(
        displayName = "自定义端点",
        protocol = AiProtocol.OPENAI_COMPAT,
        defaultBaseUrl = "",
        defaultModel = ""
    )
}

data class AiConfig(
    val preset: AiProviderPreset = AiProviderPreset.GEMINI,
    val protocol: AiProtocol = AiProviderPreset.GEMINI.protocol,
    val baseUrl: String = AiProviderPreset.GEMINI.defaultBaseUrl,
    val model: String = AiProviderPreset.GEMINI.defaultModel,
    val apiKey: String = ""
) {
    val isConfigured: Boolean
        get() = apiKey.isNotBlank() && baseUrl.isNotBlank() && model.isNotBlank()
}

class AiConfigStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(
        "fitlog_ai_prefs",
        Context.MODE_PRIVATE
    )

    fun load(): AiConfig {
        val presetName = prefs.getString(KEY_PRESET, AiProviderPreset.GEMINI.name)
        val preset = AiProviderPreset.entries.find { it.name == presetName } ?: AiProviderPreset.GEMINI
        val protocolName = prefs.getString(KEY_PROTOCOL, preset.protocol.name)
        val protocol = AiProtocol.entries.find { it.name == protocolName } ?: preset.protocol
        return AiConfig(
            preset = preset,
            protocol = protocol,
            baseUrl = prefs.getString(KEY_BASE_URL, preset.defaultBaseUrl) ?: preset.defaultBaseUrl,
            model = prefs.getString(KEY_MODEL, preset.defaultModel) ?: preset.defaultModel,
            apiKey = prefs.getString(KEY_API_KEY, "") ?: ""
        )
    }

    fun save(config: AiConfig) {
        prefs.edit()
            .putString(KEY_PRESET, config.preset.name)
            .putString(KEY_PROTOCOL, config.protocol.name)
            .putString(KEY_BASE_URL, config.baseUrl.trim())
            .putString(KEY_MODEL, config.model.trim())
            .putString(KEY_API_KEY, config.apiKey.trim())
            .apply()
    }

    companion object {
        private const val KEY_PRESET = "preset"
        private const val KEY_PROTOCOL = "protocol"
        private const val KEY_BASE_URL = "base_url"
        private const val KEY_MODEL = "model"
        private const val KEY_API_KEY = "api_key"
    }
}
