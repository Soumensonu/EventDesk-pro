package com.example.core.ai

enum class AiResponseLanguage(val label: String, val instructionName: String) {
    FOLLOW_APP("Follow App Language", "Follow the app UI language"),
    BENGALI("বাংলা (Bengali)", "Bengali (বাংলা)"),
    ENGLISH("English", "English"),
    HINDI("हिन्दी (Hindi)", "Hindi (हिन्दी)")
}

enum class AiActionType(val label: String, val ownerOnly: Boolean = false, val isDelete: Boolean = false) {
    CREATE_EVENT("Create Event"),
    UPDATE_EVENT("Update Event"),
    ADD_STOCK_ITEM("Add Stock Item"),
    STOCK_IN("Stock In / Purchase"),
    UPDATE_STOCK_QTY("Update Stock Qty"),
    LOG_REPAIR_OR_LOST("Log Repair / Lost"),
    GENERATE_EVENT_MENU("Generate Event Menu"),
    GENERATE_GROCERY_LIST("Generate Grocery List"),
    CREATE_CLIENT("Create Client"),
    CREATE_VENDOR("Create Vendor"),
    DRAFT_WHATSAPP_MESSAGE("Draft WhatsApp Message"),
    CREATE_MAINTENANCE_LOG("Log Maintenance / Service"),
    CREATE_LEAD("Create Lead Inquiry"),
    ADD_EXPENSE("Add Expense", ownerOnly = true),
    RECORD_PAYMENT("Record Payment", ownerOnly = true),
    DELETE_RECORD("Delete Record", isDelete = true)
}

enum class AiActionStatus {
    PENDING,
    CONFIRMED,
    CANCELLED,
    FAILED
}

data class AiProposedAction(
    val id: String,
    val type: AiActionType,
    val title: String,
    val summary: String,
    val data: Map<String, String>,
    val status: AiActionStatus = AiActionStatus.PENDING,
    val resultNote: String? = null
)

data class AiChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val timestampMs: Long = System.currentTimeMillis(),
    val actions: List<AiProposedAction> = emptyList(),
    val isError: Boolean = false,
    val isRawFallback: Boolean = false,
    val latencyMs: Long? = null
)

data class AiParsedResponse(
    val reply: String,
    val actions: List<AiProposedAction>,
    val wasMalformedJson: Boolean = false
)

data class AiSettingsSnapshot(
    val isEnabled: Boolean = false,
    val hasApiKey: Boolean = false,
    val maskedApiKey: String = "",
    val selectedModelId: String = "",
    val availableModels: List<String> = emptyList(),
    val responseLanguage: AiResponseLanguage = AiResponseLanguage.FOLLOW_APP
)

sealed interface GeminiResult<out T> {
    data class Success<T>(val data: T, val latencyMs: Long) : GeminiResult<T>
    data class Error(
        val httpCode: Int?,
        val serverMessage: String,
        val latencyMs: Long = 0L
    ) : GeminiResult<Nothing>
}
