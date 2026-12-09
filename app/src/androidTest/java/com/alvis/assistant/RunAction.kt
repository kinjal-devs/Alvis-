package com.alvis.assistant

import com.alvis.assistant.core.action.ActionExecutor
import com.alvis.assistant.core.action.ActionRecorder
import com.alvis.assistant.core.action.Origin
import com.alvis.assistant.core.action.execution
import com.alvis.assistant.core.safety.guard.OperationGuards
import com.alvis.assistant.core.model.Part
import com.alvis.assistant.core.run.record.RunSink
import com.alvis.assistant.core.tool.ToolDispatcher
import com.alvis.assistant.core.tool.ToolExecution

/** 设备测试里直接做一个工具调用:和产品一样经执行入口(不配确认关卡,不等锁屏)。 */
suspend fun ToolDispatcher.runAction(call: Part.ToolCall): ToolExecution =
    ActionExecutor(this, OperationGuards(), null, gate = {}, recorder = ActionRecorder(RunSink.NONE)).run(call, Origin.Model(0)).execution()
