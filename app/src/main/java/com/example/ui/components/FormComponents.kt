package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.EventDeskTokens
import com.example.ui.theme.EventDeskTypography
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusPill

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun rememberNonSwipeDismissSheetState(): SheetState {
    return rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { newState -> newState != SheetValue.Hidden }
    )
}

@Composable
fun DiscardChangesDialog(
    onConfirmDiscard: () -> Unit,
    onKeepEditing: () -> Unit,
    title: String = "Discard unsaved changes?",
    message: String = "You have unsaved entries in this form. Closing now will lose them."
) {
    val tokens = EventDeskTokens.current
    AlertDialog(
        onDismissRequest = onKeepEditing,
        containerColor = tokens.bgBottom,
        titleContentColor = tokens.textPrimary,
        textContentColor = tokens.textMuted,
        title = {
            Text(title, style = EventDeskTypography.titleLarge, color = tokens.textPrimary)
        },
        text = {
            Text(message, style = EventDeskTypography.bodyMedium, color = tokens.textMuted)
        },
        confirmButton = {
            Button(
                onClick = onConfirmDiscard,
                colors = ButtonDefaults.buttonColors(
                    containerColor = StatusCrimson,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("discard_changes_confirm_button")
            ) {
                Text("Discard", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onKeepEditing,
                modifier = Modifier.testTag("discard_changes_cancel_button")
            ) {
                Text("Keep Editing", color = tokens.goldText, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

@Composable
fun ModalSheetHeader(
    title: String,
    subtitle: String? = null,
    badge: String? = null,
    badgeColor: Color? = null,
    onClose: () -> Unit,
    closeTestTag: String = "sheet_close_button"
) {
    val tokens = EventDeskTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = title,
                    style = EventDeskTypography.headlineLarge,
                    color = tokens.goldText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (!badge.isNullOrBlank()) {
                    StatusPill(
                        label = badge,
                        color = badgeColor ?: tokens.goldAccent,
                        dotVisible = false
                    )
                }
            }
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = EventDeskTypography.labelMedium,
                    color = tokens.textMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        IconButton(
            onClick = onClose,
            modifier = Modifier
                .size(48.dp)
                .testTag(closeTestTag)
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Close",
                tint = tokens.textPrimary
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> EventDeskDropdownField(
    label: String,
    selectedText: String,
    options: List<T>,
    optionLabel: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    supportingText: String? = null,
    testTag: String? = null
) {
    val tokens = EventDeskTokens.current
    var expanded by remember { mutableStateOf(false) }
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "dropdown_chevron_rotation"
    )

    ExposedDropdownMenuBox(
        expanded = expanded && enabled,
        onExpandedChange = {
            if (enabled && options.isNotEmpty()) expanded = !expanded
        },
        modifier = modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = selectedText,
            onValueChange = {},
            readOnly = true,
            enabled = enabled,
            singleLine = true,
            label = { Text(label) },
            supportingText = if (!supportingText.isNullOrBlank()) {
                { Text(supportingText, color = tokens.textMuted) }
            } else null,
            trailingIcon = {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Open $label options",
                    tint = if (enabled) tokens.goldText else tokens.textMuted,
                    modifier = Modifier.rotate(rotation)
                )
            },
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = tokens.goldAccent,
                unfocusedBorderColor = tokens.glassBorder,
                focusedTextColor = tokens.textPrimary,
                unfocusedTextColor = tokens.textPrimary,
                focusedLabelColor = tokens.goldText,
                unfocusedLabelColor = tokens.textMuted,
                focusedContainerColor = tokens.glassFill,
                unfocusedContainerColor = tokens.glassFill,
                disabledBorderColor = tokens.subtleBorder,
                disabledTextColor = tokens.textMuted,
                disabledLabelColor = tokens.textMuted
            ),
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled = enabled)
                .let { base -> if (testTag != null) base.testTag(testTag) else base }
        )

        ExposedDropdownMenu(
            expanded = expanded && enabled,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(tokens.bgBottom)
        ) {
            options.forEach { option ->
                val optionText = optionLabel(option)
                val isSelected = optionText == selectedText
                DropdownMenuItem(
                    text = {
                        Text(
                            text = optionText,
                            color = if (isSelected) tokens.goldText else tokens.textPrimary,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    },
                    modifier = Modifier
                        .background(if (isSelected) tokens.goldAccent.copy(alpha = 0.14f) else Color.Transparent)
                )
            }
        }
    }
}

@Composable
fun EventDeskSheetActions(
    primaryLabel: String,
    onPrimary: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    cancelLabel: String = "Cancel",
    primaryEnabled: Boolean = true,
    primaryTestTag: String = "sheet_save_button",
    cancelTestTag: String = "sheet_cancel_button"
) {
    val tokens = EventDeskTokens.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TextButton(
            onClick = onCancel,
            modifier = Modifier
                .weight(0.4f)
                .height(48.dp)
                .testTag(cancelTestTag)
        ) {
            Text(cancelLabel, color = tokens.textMuted, fontWeight = FontWeight.SemiBold)
        }
        Button(
            onClick = onPrimary,
            enabled = primaryEnabled,
            colors = ButtonDefaults.buttonColors(
                containerColor = tokens.goldAccent,
                contentColor = Color(0xFF0B0F1A)
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .weight(0.6f)
                .height(48.dp)
                .testTag(primaryTestTag)
        ) {
            Text(primaryLabel, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun ModalSheetCancelBanner(
    label: String = "Close",
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = EventDeskTokens.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = EventDeskTypography.labelLarge,
            color = tokens.goldText
        )
    }
}

@Composable
fun MoreDetailsSection(
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    collapsedLabel: String = "More Details (Optional)",
    expandedLabel: String = "Hide Extra Details",
    testTag: String = "more_details_toggle",
    content: @Composable ColumnScope.() -> Unit
) {
    val tokens = EventDeskTokens.current
    Column(modifier = modifier.fillMaxWidth()) {
        Surface(
            onClick = onToggle,
            shape = RoundedCornerShape(12.dp),
            color = tokens.goldAccent.copy(alpha = if (expanded) 0.14f else 0.08f),
            border = BorderStroke(1.dp, tokens.glassBorder),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag(testTag)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = if (expanded) Icons.Rounded.Remove else Icons.Rounded.Add,
                    contentDescription = null,
                    tint = tokens.goldText,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (expanded) expandedLabel else collapsedLabel,
                    style = EventDeskTypography.labelLarge,
                    color = tokens.goldText,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                content = content
            )
        }
    }
}
