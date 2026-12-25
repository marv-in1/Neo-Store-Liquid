package com.machiav3lli.fdroid.ui.components.appsheet

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.machiav3lli.fdroid.R
import com.machiav3lli.fdroid.data.entity.ProductPreview
import com.machiav3lli.fdroid.manager.network.createIconUri
import com.machiav3lli.fdroid.ui.components.NetworkImage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductPreviewSheet(
    preview: ProductPreview?,
    onDismiss: () -> Unit,
    onOpen: (String) -> Unit,
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    if (preview == null) return

    val iconData: Pair<String?, String?> = remember(
        preview.icon,
        preview.metadataIcon,
        preview.repository,
    ) {
        val icon = preview.icon.ifBlank { preview.metadataIcon }
        if (icon.isBlank()) {
            null to null
        } else {
            preview.repository?.let { repository ->
                createIconUri(
                    icon = icon,
                    address = repository.address,
                    auth = repository.authentication,
                )
            } ?: (icon to icon)
        }
    }
    val description = preview.summary.ifBlank { preview.description }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        scrimColor = Color.Black.copy(alpha = 0.32f),
        shape = MaterialTheme.shapes.extraLarge,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                NetworkImage(
                    modifier = Modifier.size(56.dp),
                    data = iconData.first,
                    fallbackData = iconData.second,
                    shape = RoundedCornerShape(12.dp),
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 16.dp),
                ) {
                    Text(
                        text = preview.name.ifBlank { preview.packageName },
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (preview.developer.isNotBlank()) {
                        Text(
                            text = preview.developer,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (preview.version.isNotBlank()) {
                        Text(
                            text = stringResource(R.string.version_FORMAT, preview.version),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            if (preview.isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.padding(vertical = 20.dp),
                )
            } else if (description.isNotBlank()) {
                Text(
                    text = description,
                    modifier = Modifier.padding(top = 16.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Button(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 20.dp),
                onClick = { onOpen(preview.packageName) },
            ) {
                Text(text = stringResource(R.string.show_more))
            }
        }
    }
}
