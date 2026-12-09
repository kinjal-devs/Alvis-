package com.alvis.assistant.wechat

import com.alvis.assistant.channel.PreparedInboundImage
import com.alvis.assistant.channel.prepareInboundImage
import com.alvis.assistant.core.cap.wechat.WechatDownloadedImage

internal fun prepareWechatImage(image: WechatDownloadedImage): PreparedWechatImage =
    prepareInboundImage(image.bytes, image.extension)
