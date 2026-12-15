package com.nativelap.eumshoppingmall.ui.audit.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.nativelap.eumshoppingmall.core.designsystem.R
import com.nativelap.eumshoppingmall.ui.common.EumTopBarBackButton
import com.nativelap.eumshoppingmall.ui.theme.EumSpacing
import com.nativelap.eumshoppingmall.ui.theme.eumColors

@Composable
fun UiAuditTopBar(
    title: String,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    isCloseAction: Boolean = false,
) {
    val backActionDescription = stringResource(
        if (isCloseAction) R.string.ui_audit_close else R.string.ui_audit_back,
    )
    Box(modifier.fillMaxWidth().heightIn(min = EumSpacing.x56)) {
        Text(
            text = title,
            modifier = Modifier.fillMaxWidth().align(Alignment.Center)
                .padding(horizontal = EumSpacing.x64),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.eumColors.textPrimary,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        EumTopBarBackButton(
            onClick = onBackClick,
            contentDescription = backActionDescription,
            modifier = Modifier.align(Alignment.CenterStart).padding(start = EumSpacing.topBarInset),
            iconResId = if (isCloseAction) R.drawable.ic_close else R.drawable.ic_arrow_left,
        )
    }
}
