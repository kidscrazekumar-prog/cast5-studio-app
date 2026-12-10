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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.TipsAndUpdates
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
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
import com.example.data.remote.KaizenReview
import com.example.ui.model.StudioText
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.util.formatTimestamp
import com.example.ui.viewmodel.DashboardUiState
import com.example.ui.viewmodel.KaizenListUiState

private val KAIZEN_PILLAR_KEYS = listOf(
    "ui_ux",
    "upload_speed",
    "thumbnails_seo",
    "scheduling",
    "ai_coach",
    "other"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KaizenSubmitDialog(
    state: DashboardUiState,
    text: StudioText,
    onNameChange: (String) -> Unit,
    onPillarChange: (String) -> Unit,
    onIssueChange: (String) -> Unit,
    onProposalChange: (String) -> Unit,
    onBenefitChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onSubmit: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { if (!state.isSubmittingKaizen) onDismiss() },
        icon = {
            Icon(
                imageVector = Icons.Filled.TipsAndUpdates,
                contentDescription = text.kaizenDialogTitle,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text(text.kaizenDialogTitle) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = text.kaizenDialogDesc,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = state.kaizenFormName,
                    onValueChange = onNameChange,
                    label = { Text(text.kaizenNameLabel) },
                    singleLine = true,
                    enabled = !state.isSubmittingKaizen,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("kaizen_name_input")
                )

                Text(
                    text = text.kaizenPillarLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    KAIZEN_PILLAR_KEYS.forEach { key ->
                        FilterChip(
                            selected = state.kaizenFormPillar == key,
                            onClick = { onPillarChange(key) },
                            enabled = !state.isSubmittingKaizen,
                            label = { Text(text.kaizenPillarLabelFor(key)) },
                            modifier = Modifier.testTag("kaizen_pillar_$key")
                        )
                    }
                }

                OutlinedTextField(
                    value = state.kaizenFormIssue,
                    onValueChange = onIssueChange,
                    label = { Text(text.kaizenIssueLabel) },
                    minLines = 2,
                    maxLines = 4,
                    enabled = !state.isSubmittingKaizen,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("kaizen_issue_input")
                )

                OutlinedTextField(
                    value = state.kaizenFormProposal,
                    onValueChange = onProposalChange,
                    label = { Text(text.kaizenProposalLabel) },
                    minLines = 2,
                    maxLines = 5,
                    enabled = !state.isSubmittingKaizen,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("kaizen_proposal_input")
                )

                OutlinedTextField(
                    value = state.kaizenFormBenefit,
                    onValueChange = onBenefitChange,
                    label = { Text(text.kaizenBenefitLabel) },
                    singleLine = true,
                    enabled = !state.isSubmittingKaizen,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("kaizen_benefit_input")
                )

                if (!state.kaizenFormError.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = state.kaizenFormError,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onSubmit,
                enabled = !state.isSubmittingKaizen,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("kaizen_submit_confirm_button")
            ) {
                if (state.isSubmittingKaizen) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(text.submittingLabel)
                } else {
                    Text(text.kaizenSaveBtn)
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !state.isSubmittingKaizen
            ) {
                Text(text.cancel)
            }
        }
    )
}

@Composable
fun KaizenContributorsDialog(
    state: DashboardUiState,
    text: StudioText,
    onOpenSubmitForm: () -> Unit,
    onMarkShipped: (KaizenReview) -> Unit,
    onDeleteReview: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Filled.WorkspacePremium,
                contentDescription = text.kaizenContributorsTitle,
                tint = MaterialTheme.colorScheme.tertiary
            )
        },
        title = { Text(text.kaizenContributorsTitle) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (val kaizenState = state.kaizenState) {
                    is KaizenListUiState.Loading -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Text(text.loadingLabel, style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    is KaizenListUiState.Error -> {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = kaizenState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    is KaizenListUiState.Success -> {
                        if (kaizenState.reviews.isEmpty()) {
                            Text(
                                text = text.kaizenEmptyDesc,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            kaizenState.reviews.forEachIndexed { idx, item ->
                                KaizenReviewItemCard(
                                    review = item,
                                    text = text,
                                    onMarkShipped = { onMarkShipped(item) },
                                    onDelete = { onDeleteReview(item.id) }
                                )
                                if (idx < kaizenState.reviews.lastIndex) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onDismiss()
                    onOpenSubmitForm()
                },
                modifier = Modifier
                    .height(48.dp)
                    .testTag("kaizen_dialog_add_review_button")
            ) {
                Text(text.kaizenSubmitBtn)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text.closeLabel)
            }
        }
    )
}

@Composable
fun KaizenReviewItemCard(
    review: KaizenReview,
    text: StudioText,
    onMarkShipped: () -> Unit,
    onDelete: () -> Unit
) {
    val isShipped = review.status == "implemented"
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = text.kaizenByLine(review.reviewerName),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = if (isShipped) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.16f)
                    else MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (isShipped) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        val statusLabel = if (isShipped) {
                            if (review.updateVersion.isNotBlank()) {
                                "${text.kaizenStatusImplemented} • ${review.updateVersion}"
                            } else {
                                text.kaizenStatusImplemented
                            }
                        } else {
                            text.kaizenStatusSubmitted
                        }
                        Text(
                            text = statusLabel,
                            style = MonoMetricStyle,
                            color = if (isShipped) MaterialTheme.colorScheme.tertiary
                            else MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }

            Text(
                text = text.kaizenPillarLabelFor(review.pillar),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary
            )

            Text(
                text = review.proposedImprovement,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = review.currentIssue,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (review.expectedBenefit.isNotBlank()) {
                Text(
                    text = review.expectedBenefit,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.tertiary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val createdMs = review.createdAt?.toDate()?.time
                Text(
                    text = if (createdMs != null) formatTimestamp(createdMs) else "",
                    style = MonoMetricStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (!isShipped && review.id.isNotBlank()) {
                        OutlinedButton(
                            onClick = onMarkShipped,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("mark_kaizen_shipped_${review.id}")
                        ) {
                            Text(text.kaizenMarkShippedBtn)
                        }
                    }
                    if (review.id.isNotBlank()) {
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.testTag("delete_kaizen_${review.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = text.kaizenDeleteDesc,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun KaizenShipUpdateDialog(
    review: KaizenReview,
    text: StudioText,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var versionText by remember(review.id) { mutableStateOf("v2.1") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text.kaizenVersionDialogTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = text.kaizenByLine(review.reviewerName),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = review.proposedImprovement,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
                OutlinedTextField(
                    value = versionText,
                    onValueChange = { versionText = it.take(32) },
                    label = { Text(text.kaizenVersionLabel) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("kaizen_version_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(versionText) },
                modifier = Modifier
                    .height(48.dp)
                    .testTag("confirm_kaizen_shipped_button")
            ) {
                Text(text.confirmSet)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text.cancel)
            }
        }
    )
}
