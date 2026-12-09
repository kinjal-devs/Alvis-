package com.alvis.assistant.settings.ui.models

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alvis.assistant.R
import com.alvis.assistant.core.model.ImageAspect
import com.alvis.assistant.core.model.ImageRequest
import com.alvis.assistant.i18n.tr
import com.alvis.assistant.settings.ImageChoice
import com.alvis.assistant.settings.ImageModelSettings
import com.alvis.assistant.settings.ImageProtocol
import com.alvis.assistant.settings.ProviderConfig
import com.alvis.assistant.settings.ProviderStore
import com.alvis.assistant.settings.imageModel
import com.alvis.assistant.ui.components.FooterNote
import com.alvis.assistant.ui.components.GroupCard
import com.alvis.assistant.ui.components.GroupLabel
import com.alvis.assistant.ui.components.InputRow
import com.alvis.assistant.ui.components.ListRow
import com.alvis.assistant.ui.components.ALVISButton
import com.alvis.assistant.ui.components.ALVISSwitch
import com.alvis.assistant.ui.components.RadioRow
import com.alvis.assistant.ui.theme.ALVISTheme
import kotlinx.coroutines.launch

/**
 * 设置 › 模型 › 图片模型:选服务商、模型、接口,打开总开关;保存到相册另有开关和每次询问。
 * 不在 [com.alvis.assistant.core.model.ModelRole] 里:图片模型不参与对话、工具调用和上下文。
 */
@Composable
fun ImageModelScreen(store: ProviderStore, onBack: () -> Unit) {
    val context = LocalContext.current
    val settings = remember { ImageModelSettings.get(context) }
    val state by settings.state.collectAsState()
    val providers by store.providers.collectAsState()
    val scope = rememberCoroutineScope()
    val c = ALVISTheme.colors
    var model by remember { mutableStateOf(state.choice?.model.orEmpty()) }
    var test by remember { mutableStateOf<String?>(null) }
    val eligibleProviders = providers
    val choice = state.choice?.takeIf { selected -> eligibleProviders.any { it.id == selected.providerId } }

    Page(tr(R.string.role_image), onBack) {
        Text(tr(R.string.image_hint), Modifier.padding(top = 4.dp, bottom = 12.dp), fontSize = 14.5.sp, lineHeight = 22.sp, color = c.ink2)
        GroupCard {
            ListRow(
                null, tr(R.string.image_enable), note = tr(R.string.image_enable_note), first = true,
                trailing = { ALVISSwitch(state.enabled, settings::setEnabled) },
            )
        }

        GroupLabel(tr(R.string.image_provider), Modifier.padding(top = 12.dp))
        if (eligibleProviders.isEmpty()) {
            FooterNote(tr(R.string.image_no_providers))
        } else {
            GroupCard {
                eligibleProviders.forEachIndexed { i, p ->
                    RadioRow(
                        ModelsCopy.providerName(p), selected = choice?.providerId == p.id, first = i == 0,
                        subtitle = p.baseUrl,
                        onClick = {
                            val protocol = if (p.kind == ProviderConfig.Kind.Gemini) ImageProtocol.GeminiImage else ImageProtocol.OpenAiImages
                            settings.setChoice(ImageChoice(p.id, model, protocol))
                            test = null
                        },
                    )
                }
            }
        }

        choice?.let { choice ->
            GroupCard {
                InputRow(
                    tr(R.string.image_model_name), model,
                    onChange = {
                        model = it
                        settings.setChoice(choice.copy(model = it))
                        test = null
                    },
                    placeholder = "gpt-image-1 / gemini-3-pro-image-preview", first = true,
                )
            }
            GroupLabel(tr(R.string.image_protocol))
            GroupCard {
                RadioRow(
                    tr(R.string.image_protocol_openai), choice.protocol == ImageProtocol.OpenAiImages, first = true,
                    onClick = { settings.setChoice(choice.copy(protocol = ImageProtocol.OpenAiImages)); test = null },
                )
                RadioRow(
                    tr(R.string.image_protocol_gemini), choice.protocol == ImageProtocol.GeminiImage,
                    onClick = { settings.setChoice(choice.copy(protocol = ImageProtocol.GeminiImage)); test = null },
                )
            }
            GroupCard {
                ListRow(
                    null, tr(R.string.image_supports_edit), first = true,
                    trailing = { ALVISSwitch(state.supportsEdit, settings::setSupportsEdit) },
                )
            }
        }

        GroupLabel(tr(R.string.image_limits), Modifier.padding(top = 12.dp))
        GroupCard {
            InputRow(
                tr(R.string.image_max_per_task), state.maxPerTask.toString(),
                onChange = { it.toIntOrNull()?.let(settings::setMaxPerTask) }, placeholder = "8",
                keyboard = KeyboardType.Number, first = true,
            )
            ListRow(
                null, tr(R.string.image_save_enabled), note = tr(R.string.image_save_enabled_note),
                trailing = { ALVISSwitch(state.saveEnabled, settings::setSaveEnabled) },
            )
            ListRow(
                null, tr(R.string.image_ask_before_save),
                trailing = { ALVISSwitch(state.askBeforeSave, settings::setAskBeforeSave, enabled = state.saveEnabled) },
            )
            ListRow(
                null, tr(R.string.image_ask_before_generate),
                trailing = { ALVISSwitch(state.askBeforeGenerate, settings::setAskBeforeGenerate) },
            )
        }

        ALVISButton(
            tr(R.string.image_test),
            onClick = {
                val choice = choice ?: return@ALVISButton
                val caps = settings.capabilities() ?: return@ALVISButton
                val port = store.imageModel(choice, caps) ?: return@ALVISButton
                scope.launch {
                    test = tr(R.string.image_testing)
                    test = try {
                        val response = port.generate(ImageRequest("A small red apple on a white table", ImageAspect.Square, 1))
                        if (response.images.isEmpty()) tr(R.string.image_test_failed, "no image") else tr(R.string.image_test_ok)
                    } catch (e: Exception) {
                        tr(R.string.image_test_failed, e.message ?: e.javaClass.simpleName)
                    }
                }
            },
            enabled = choice != null && model.isNotBlank(),
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
        )
        test?.let { FooterNote(it, Modifier.padding(top = 8.dp)) }
        FooterNote(tr(R.string.image_footer), Modifier.padding(top = 10.dp))
    }
}
