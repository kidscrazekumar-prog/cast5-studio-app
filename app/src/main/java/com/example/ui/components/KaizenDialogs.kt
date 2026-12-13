package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.model.StudioText
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.util.ReviewImageHelper
import com.example.ui.util.formatTimestamp
import com.example.ui.viewmodel.DashboardUiState
import com.example.ui.viewmodel.KaizenListUiState
import com.example.ui.viewmodel.ReviewBoardFilter
import com.example.ui.viewmodel.ReviewBoardItem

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
    onPickImage: (Uri) -> Unit,
    onClearImage: () -> Unit,
    onDismiss: () -> Unit,
    onSubmit: () -> Unit
) {
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onPickImage(uri)
        }
    }

    val attachedPreview = remember(state.kaizenFormImageBase64) {
        ReviewImageHelper.decodeBase64ToBitmap(state.kaizenFormImageBase64)?.asImageBitmap()
    }

    AlertDialog(
        onDismissRequest = { if (!state.isSubmittingKaizen) onDismiss() },
        icon = {
            Icon(
                imageVector = Icons.Filled.RateReview,
                contentDescription = text.kaizenDialogTitle,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text(text.kaizenDialogTitle) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp)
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

                if (state.isEncodingReviewImage) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Text(
                                text = text.reviewImageEncodingLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else if (attachedPreview != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = text.reviewImageAttachedLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                                IconButton(
                                    onClick = onClearImage,
                                    enabled = !state.isSubmittingKaizen,
                                    modifier = Modifier.testTag("remove_review_image_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = text.reviewRemoveImageDesc,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Image(
                                bitmap = attachedPreview,
                                contentDescription = text.reviewImageAttachedLabel,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp)
                                    .clip(MaterialTheme.shapes.small)
                            )
                            OutlinedButton(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                enabled = !state.isSubmittingKaizen,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("change_review_image_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AddPhotoAlternate,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(text.reviewChangeImageBtn)
                            }
                        }
                    }
                } else {
                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = !state.isSubmittingKaizen,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("attach_review_image_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AddPhotoAlternate,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(text.reviewAttachImageBtn)
                    }
                }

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
                enabled = !state.isSubmittingKaizen && !state.isEncodingReviewImage,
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReviewFilterChipsRow(
    selectedFilter: ReviewBoardFilter,
    text: StudioText,
    onSelectFilter: (ReviewBoardFilter) -> Unit
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        FilterChip(
            selected = selectedFilter == ReviewBoardFilter.TOP_VOTED,
            onClick = { onSelectFilter(ReviewBoardFilter.TOP_VOTED) },
            label = { Text(text.reviewFilterTopVoted) },
            modifier = Modifier.testTag("review_filter_top")
        )
        FilterChip(
            selected = selectedFilter == ReviewBoardFilter.NEWEST,
            onClick = { onSelectFilter(ReviewBoardFilter.NEWEST) },
            label = { Text(text.reviewFilterNewest) },
            modifier = Modifier.testTag("review_filter_newest")
        )
        FilterChip(
            selected = selectedFilter == ReviewBoardFilter.MY_REVIEWS,
            onClick = { onSelectFilter(ReviewBoardFilter.MY_REVIEWS) },
            label = { Text(text.reviewFilterMine) },
            modifier = Modifier.testTag("review_filter_mine")
        )
    }
}

@Composable
fun KaizenContributorsDialog(
    state: DashboardUiState,
    text: StudioText,
    onSelectFilter: (ReviewBoardFilter) -> Unit,
    onToggleUpvote: (ReviewBoardItem) -> Unit,
    onOpenSubmitForm: () -> Unit,
    onMarkShipped: (ReviewBoardItem) -> Unit,
    onDeleteReview: (ReviewBoardItem) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Filled.RateReview,
                contentDescription = text.kaizenContributorsTitle,
                tint = MaterialTheme.colorScheme.tertiary
            )
        },
        title = { Text(text.kaizenContributorsTitle) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ReviewFilterChipsRow(
                    selectedFilter = state.reviewFilter,
                    text = text,
                    onSelectFilter = onSelectFilter
                )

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
                                text = if (state.reviewFilter == ReviewBoardFilter.MY_REVIEWS) {
                                    text.reviewEmptyFilterMine
                                } else {
                                    text.kaizenEmptyDesc
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            kaizenState.reviews.forEachIndexed { idx, item ->
                                KaizenReviewItemCard(
                                    item = item,
                                    text = text,
                                    isUpvoting = state.upvotingReviewId == item.review.id,
                                    onToggleUpvote = { onToggleUpvote(item) },
                                    onMarkShipped = { onMarkShipped(item) },
                                    onDelete = { onDeleteReview(item) }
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KaizenReviewItemCard(
    item: ReviewBoardItem,
    text: StudioText,
    isUpvoting: Boolean,
    onToggleUpvote: () -> Unit,
    onMarkShipped: () -> Unit,
    onDelete: () -> Unit
) {
    val review = item.review
    val context = LocalContext.current
    val isShipped = review.status == "implemented"
    val reviewImageBitmap = remember(review.imageBase64) {
        ReviewImageHelper.decodeBase64ToBitmap(review.imageBase64)?.asImageBitmap()
    }
    var showFullImage by remember(review.id, review.imageBase64) { mutableStateOf(false) }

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

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = text.kaizenPillarLabelFor(review.pillar),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
                if (item.isSharedCommunity) {
                    Text(
                        text = "• ${text.reviewCommunityBadge}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
            }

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

            if (reviewImageBitmap != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.small)
                        .clickable { showFullImage = true }
                        .testTag("review_image_preview_${review.id}")
                ) {
                    Image(
                        bitmap = reviewImageBitmap,
                        contentDescription = text.reviewImagePreviewTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.scrim.copy(alpha = 0.58f),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ZoomIn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = text.reviewTapToZoomHint,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }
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

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    if (item.isSharedCommunity && review.id.isNotBlank()) {
                        OutlinedButton(
                            onClick = onToggleUpvote,
                            enabled = !isUpvoting,
                            colors = if (item.isUpvotedByMe) {
                                ButtonDefaults.outlinedButtonColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            } else {
                                ButtonDefaults.outlinedButtonColors()
                            },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("upvote_review_${review.id}")
                        ) {
                            if (isUpvoting) {
                                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(
                                    imageVector = if (item.isUpvotedByMe) Icons.Filled.ThumbUp else Icons.Outlined.ThumbUp,
                                    contentDescription = text.reviewUpvoteDesc,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = review.upvoteCount.toString(),
                                style = MonoMetricStyle
                            )
                        }
                    }

                    IconButton(
                        onClick = { ReviewImageHelper.shareReview(context, review, text) },
                        modifier = Modifier.testTag("share_review_${review.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = text.reviewShareBtn,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (item.isOwnReview && !isShipped && review.id.isNotBlank()) {
                        OutlinedButton(
                            onClick = onMarkShipped,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("mark_kaizen_shipped_${review.id}")
                        ) {
                            Text(text.kaizenMarkShippedBtn)
                        }
                    }
                    if (item.isOwnReview && review.id.isNotBlank()) {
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

    if (showFullImage && reviewImageBitmap != null) {
        AlertDialog(
            onDismissRequest = { showFullImage = false },
            title = { Text(text.reviewImagePreviewTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = text.kaizenByLine(review.reviewerName),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Image(
                        bitmap = reviewImageBitmap,
                        contentDescription = text.reviewImagePreviewTitle,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp)
                            .clip(MaterialTheme.shapes.medium)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { ReviewImageHelper.shareReview(context, review, text) },
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(text.reviewShareBtn)
                }
            },
            dismissButton = {
                TextButton(onClick = { showFullImage = false }) {
                    Text(text.closeLabel)
                }
            }
        )
    }
}

@Composable
fun KaizenShipUpdateDialog(
    item: ReviewBoardItem,
    text: StudioText,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val review = item.review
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
