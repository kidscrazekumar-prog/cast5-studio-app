package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.MetadataTemplateEntity
import com.example.ui.model.StudioText
import com.example.ui.theme.MonoMetricStyle

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MetadataTemplatesDialog(
    templates: List<MetadataTemplateEntity>,
    text: StudioText,
    onSaveTemplate: (String) -> Unit,
    onApplyTemplate: (MetadataTemplateEntity) -> Unit,
    onDeleteTemplate: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var templateName by remember { mutableStateOf("") }
    val starterPresets = remember(text.lang) {
        listOf(
            MetadataTemplateEntity(
                id = "starter_shorts",
                name = text.templatePresetShortsTitle,
                titlePrefix = "",
                descriptionTemplate = "Subscribe for daily Shorts!\n\n#Shorts #Trending #Cast5Studio",
                tagsCsv = "shorts, viral, trending, youtube shorts",
                categoryId = "24",
                isShort = true
            ),
            MetadataTemplateEntity(
                id = "starter_tech",
                name = text.templatePresetTechTitle,
                titlePrefix = "",
                descriptionTemplate = "Full step-by-step guide & timestamps:\n00:00 Intro\n01:00 Walkthrough\n\nLike & Subscribe for more tutorials!",
                tagsCsv = "tutorial, tech, how to, guide, review",
                categoryId = "28",
                isShort = false
            ),
            MetadataTemplateEntity(
                id = "starter_vlog",
                name = text.templatePresetVlogTitle,
                titlePrefix = "",
                descriptionTemplate = "Thanks for watching today's vlog! Share your thoughts in the comments.\n\n#Vlog #DailyVlog",
                tagsCsv = "vlog, daily vlog, lifestyle, behind the scenes",
                categoryId = "22",
                isShort = false
            )
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text.templatesDialogTitle) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = templateName,
                    onValueChange = { templateName = it.take(60) },
                    label = { Text(text.templateNameHint) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("template_name_input")
                )
                Button(
                    onClick = {
                        if (templateName.isNotBlank()) {
                            onSaveTemplate(templateName)
                            templateName = ""
                        }
                    },
                    enabled = templateName.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("save_template_button")
                ) {
                    Icon(Icons.Filled.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(text.saveCurrentTemplateBtn)
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                Text(
                    text = text.templateQuickPresetsTitle,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    starterPresets.forEach { preset ->
                        AssistChip(
                            onClick = {
                                onApplyTemplate(preset)
                                onDismiss()
                            },
                            label = { Text(preset.name) },
                            modifier = Modifier.testTag("apply_${preset.id}")
                        )
                    }
                }

                if (templates.isEmpty()) {
                    Text(
                        text = text.noTemplatesYet,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 220.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(
                            items = templates,
                            key = { it.id },
                            contentType = { "template_item" }
                        ) { template ->
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = template.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (template.isShort) {
                                                Text(
                                                    text = text.shortsBadgeLabel,
                                                    style = MonoMetricStyle,
                                                    color = MaterialTheme.colorScheme.tertiary
                                                )
                                            }
                                        }
                                        if (template.tagsCsv.isNotBlank()) {
                                            Text(
                                                text = template.tagsCsv,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            onApplyTemplate(template)
                                            onDismiss()
                                        },
                                        modifier = Modifier
                                            .height(40.dp)
                                            .testTag("apply_template_${template.id}")
                                    ) {
                                        Text(if (text.lang.code == "hi") "लागू करें" else "Apply")
                                    }
                                    IconButton(
                                        onClick = { onDeleteTemplate(template.id) },
                                        modifier = Modifier.testTag("delete_template_${template.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.DeleteOutline,
                                            contentDescription = "Delete template",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text.closeLabel)
            }
        }
    )
}
