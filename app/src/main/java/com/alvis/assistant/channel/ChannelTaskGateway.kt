package com.alvis.assistant.channel

import android.content.Context
import com.alvis.assistant.ALVISApp
import com.alvis.assistant.core.action.ConfirmChoice
import com.alvis.assistant.core.run.Channel
import com.alvis.assistant.core.run.ChannelGateway
import com.alvis.assistant.core.run.ChannelPeer
import com.alvis.assistant.core.run.OwnerIdentity
import com.alvis.assistant.core.run.RunId
import com.alvis.assistant.settings.ALVISPause
import com.alvis.assistant.task.TaskService
import com.alvis.assistant.task.replyPaused
import com.alvis.assistant.task.replyStopped

/**
 * 远程渠道进任务系统的统一入口:新消息起任务、回答提问、停止、暂停时的回复都走 [TaskService]
 * 和应用的任务状态。各渠道只交出自己的 [Channel] 和主人身份,不再各写一份同样的路由。
 */
fun channelTaskGateway(context: Context, owners: OwnerIdentity, channel: () -> Channel): ChannelGateway {
    val app = context.applicationContext as ALVISApp
    return ChannelGateway(
        owners,
        { threadId -> app.taskState.run(threadId)?.activeAsk },
        object : ChannelGateway.Route {
            override suspend fun newTask(peer: ChannelPeer, messageId: String, text: String) {
                ChannelActivity.touch(context, peer.channelId)
                TaskService.startChannel(context, peer, messageId, text)
            }

            override suspend fun paused(peer: ChannelPeer, messageId: String) =
                replyPaused(app.outbox, channel(), peer, messageId)

            override suspend fun answer(threadId: String, askId: String, text: String): Boolean {
                ChannelActivity.touch(context, channel().id)
                return app.taskState.run(threadId)?.answerFromChannel(text, askId) == true
            }

            override suspend fun confirm(threadId: String, askId: String, choice: ConfirmChoice) = false
            override suspend fun stop(runId: RunId) = TaskService.cancel(context, runId.value)
            override suspend fun stopThread(peer: ChannelPeer, messageId: String, text: String) =
                replyStopped(app.outbox, channel(), peer, messageId, TaskService.stopChannelThread(context, peer))

            override suspend fun cancelAsk(threadId: String) {
                val run = app.taskState.run(threadId) ?: return
                run.activeAsk?.askId?.let(run::cancelAsk)
            }
        },
        ALVISPause.get(context),
    )
}
