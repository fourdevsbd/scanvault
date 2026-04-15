package com.fourdevs.scanvault.core.ocr

enum class OcrScript(val value: String, val displayName: String) {
    LATIN("latin", "Latin (English, etc.)"),
    CHINESE("chinese", "Chinese"),
    DEVANAGARI("devanagari", "Devanagari"),
    JAPANESE("japanese", "Japanese"),
    KOREAN("korean", "Korean");

    companion object {
        fun fromValue(value: String): OcrScript = entries.find { it.value == value } ?: LATIN
    }
}