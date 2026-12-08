package com.alvis.assistant.core.cap.transcribe

import com.alvis.assistant.core.tool.AgentTool

internal object TranscribeGroup {
    val tools: List<AgentTool> = listOf(AudioTranscribe)
}
