package com.alvis.assistant.cap.sandbox

import com.alvis.assistant.core.workspace.NioFdSys
import com.alvis.assistant.core.workspace.WorkspaceFileGate

/** JVM 测试里的关口(按路径的近似;手机上是 AndroidFdSys.gate)。 */
internal val JVM_GATE = WorkspaceFileGate(NioFdSys)
