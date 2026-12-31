package com.systemforge.cleaner.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.systemforge.cleaner.data.model.PackageStatus
import com.systemforge.cleaner.data.model.RiskLevel
import com.systemforge.cleaner.ui.theme.SfColors

enum class ButtonKind { PRIMARY, SECONDARY, DANGER, GHOST }

@Composable
fun SfButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    kind: ButtonKind = ButtonKind.PRIMARY,
    loading: Boolean = false
) {
    val active = enabled && !loading
    val content: @Composable RowScope.() -> Unit = {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = when (kind) {
                    ButtonKind.PRIMARY -> SfColors.OnMint
                    ButtonKind.DANGER -> SfColors.Error
                    else -> SfColors.Mint
                }
            )
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )
    }
    val shape = RoundedCornerShape(12.dp)
    when (kind) {
        ButtonKind.PRIMARY -> Button(
            onClick = onClick,
            modifier = modifier.height(44.dp),
            enabled = active,
            shape = shape,
            contentPadding = PaddingValues(horizontal = 12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = SfColors.Mint,
                contentColor = SfColors.OnMint,
                disabledContainerColor = SfColors.Surface3,
                disabledContentColor = SfColors.TextTertiary
            ),
            content = content
        )

        ButtonKind.SECONDARY -> OutlinedButton(
            onClick = onClick,
            modifier = modifier.height(44.dp),
            enabled = active,
            shape = shape,
            contentPadding = PaddingValues(horizontal = 12.dp),
            border = BorderStroke(1.dp, if (enabled) SfColors.Border else SfColors.Surface3),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = SfColors.Surface1,
                contentColor = SfColors.TextPrimary,
                disabledContainerColor = SfColors.Surface1,
                disabledContentColor = SfColors.TextTertiary
            ),
            content = content
        )

        ButtonKind.DANGER -> OutlinedButton(
            onClick = onClick,
            modifier = modifier.height(44.dp),
            enabled = active,
            shape = shape,
            contentPadding = PaddingValues(horizontal = 12.dp),
            border = BorderStroke(1.dp, if (active) SfColors.Error.copy(alpha = 0.55f) else SfColors.Surface3),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = SfColors.Error.copy(alpha = 0.10f),
                contentColor = SfColors.Error,
                disabledContainerColor = Color.Transparent,
                disabledContentColor = SfColors.TextTertiary
            ),
            content = content
        )

        ButtonKind.GHOST -> TextButton(
            onClick = onClick,
            modifier = modifier.height(40.dp),
            enabled = active,
            contentPadding = PaddingValues(horizontal = 8.dp),
            colors = ButtonDefaults.textButtonColors(
                contentColor = SfColors.Mint,
                disabledContentColor = SfColors.TextTertiary
            ),
            content = content
        )
    }
}

@Composable
fun ScreenHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = SfColors.TextPrimary,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    color = SfColors.TextSecondary,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            content = actions
        )
    }
}

@Composable
fun SectionCard(
    modifier: Modifier = Modifier,
    title: String? = null,
    subtitle: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = SfColors.Surface1,
        border = BorderStroke(1.dp, SfColors.Border)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!title.isNullOrBlank()) {
                Text(
                    text = title,
                    color = SfColors.TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    color = SfColors.TextSecondary,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
            }
            content()
        }
    }
}

@Composable
fun StatusBadge(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
    filled: Boolean = false
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = if (filled) color else color.copy(alpha = 0.14f)
    ) {
        Text(
            text = text,
            color = if (filled) SfColors.Background else color,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

fun riskColor(risk: RiskLevel): Color = when (risk) {
    RiskLevel.SAFE -> SfColors.Mint
    RiskLevel.CAUTION -> SfColors.Warning
    RiskLevel.UNSAFE -> SfColors.Error
}

@Composable
fun RiskBadge(risk: RiskLevel, modifier: Modifier = Modifier) {
    StatusBadge(text = risk.title, color = riskColor(risk), modifier = modifier)
}

fun statusColor(status: PackageStatus): Color = when (status) {
    PackageStatus.ACTIVE -> SfColors.Mint
    PackageStatus.DISABLED -> SfColors.Warning
    PackageStatus.REMOVED -> SfColors.Info
    PackageStatus.NOT_PRESENT -> SfColors.TextTertiary
    PackageStatus.UNKNOWN -> SfColors.TextSecondary
}

@Composable
fun StatusBadgeForPackage(status: PackageStatus, modifier: Modifier = Modifier) {
    StatusBadge(text = status.title, color = statusColor(status), modifier = modifier)
}

@Composable
fun InfoBanner(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = SfColors.Info
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = color.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f))
    ) {
        Text(
            text = text,
            color = color,
            fontSize = 12.sp,
            lineHeight = 17.sp,
            modifier = Modifier.padding(12.dp)
        )
    }
}

@Composable
fun EmptyState(
    title: String,
    text: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp, horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = title,
            color = SfColors.TextSecondary,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )
        Text(
            text = text,
            color = SfColors.TextTertiary,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 6.dp)
        )
    }
}

@Composable
fun KeyValueRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = SfColors.TextPrimary
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            color = SfColors.TextSecondary,
            fontSize = 13.sp,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            color = valueColor,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1.4f)
        )
    }
}

@Composable
fun StatBlock(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    hint: String? = null,
    accent: Color = SfColors.Mint
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = SfColors.Background.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, SfColors.Border)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(text = label, color = SfColors.TextTertiary, fontSize = 11.sp)
            Text(
                text = value,
                color = accent,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp)
            )
            if (!hint.isNullOrBlank()) {
                Text(
                    text = hint,
                    color = SfColors.TextSecondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
    }
}

@Composable
fun ProgressLine(
    fraction: Float,
    modifier: Modifier = Modifier,
    color: Color = SfColors.Mint
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(SfColors.Surface3)
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .background(color)
        )
    }
}

@Composable
fun ChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(50)
    Surface(
        modifier = modifier
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = if (selected) SfColors.MintContainer else SfColors.Surface1,
        border = BorderStroke(1.dp, if (selected) SfColors.Mint else SfColors.Border)
    ) {
        Text(
            text = label,
            color = if (selected) SfColors.Mint else SfColors.TextSecondary,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        )
    }
}

@Composable
fun LoadingRow(text: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(16.dp),
            color = SfColors.Mint,
            strokeWidth = 2.dp
        )
        Text(text = text, color = SfColors.TextSecondary, fontSize = 13.sp)
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    text: String,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    danger: Boolean = false
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SfColors.Surface2,
        titleContentColor = SfColors.TextPrimary,
        textContentColor = SfColors.TextSecondary,
        title = {
            Text(text = title, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        },
        text = {
            Text(text = text, fontSize = 14.sp, lineHeight = 20.sp)
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = confirmText,
                    color = if (danger) SfColors.Error else SfColors.Mint,
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Отмена", color = SfColors.TextSecondary)
            }
        }
    )
}

/** Диалог показа готового текста (ADB-скрипт) с копированием в буфер обмена. */
@Composable
fun ScriptDialog(
    title: String,
    script: String,
    onDismiss: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SfColors.Surface2,
        titleContentColor = SfColors.TextPrimary,
        textContentColor = SfColors.TextSecondary,
        title = {
            Text(text = title, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        },
        text = {
            SelectionContainer {
                Text(
                    text = script,
                    color = SfColors.TextPrimary,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    lineHeight = 16.sp,
                    modifier = Modifier
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState())
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                clipboard.setText(AnnotatedString(script))
                copied = true
            }) {
                Text(
                    text = if (copied) "Скопировано" else "Копировать",
                    color = SfColors.Mint,
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Закрыть", color = SfColors.TextSecondary)
            }
        }
    )
}
