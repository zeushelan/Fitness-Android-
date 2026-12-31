package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DirectionsBike
import androidx.compose.material.icons.automirrored.outlined.DirectionsWalk
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.SportsTennis
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ActivityEntry
import com.example.model.ActivityType
import com.example.model.MinutesValidationResult

fun ActivityType.icon(): ImageVector {
    return when (this) {
        ActivityType.WALKING -> Icons.AutoMirrored.Outlined.DirectionsWalk
        ActivityType.CYCLING -> Icons.AutoMirrored.Outlined.DirectionsBike
        ActivityType.BADMINTON -> Icons.Outlined.SportsTennis
        ActivityType.GYM -> Icons.Outlined.FitnessCenter
        ActivityType.OTHER -> Icons.Outlined.Bolt
    }
}

@Composable
fun MinutesValidationResult.errorMessage(): String? {
    return when (this) {
        is MinutesValidationResult.Valid -> null
        MinutesValidationResult.InvalidEmpty -> stringResource(R.string.error_minutes_required)
        MinutesValidationResult.InvalidFormat -> stringResource(R.string.error_minutes_whole)
        MinutesValidationResult.OutOfRange -> stringResource(R.string.error_minutes_range)
    }
}

@Composable
fun ActivityEntryRow(
    entry: ActivityEntry,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val typeLabel = stringResource(entry.type.labelRes)
    val deleteCd = stringResource(R.string.today_entry_delete_cd, typeLabel, entry.minutes)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("entry_row_${entry.type.storageKey}"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.tertiaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = entry.type.icon(),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(20.dp)
                )
            }

            Text(
                text = typeLabel,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )

            Text(
                text = stringResource(R.string.today_entry_minutes_format, entry.minutes),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            IconButton(
                onClick = onDelete,
                modifier = Modifier
                    .testTag("delete_entry_${entry.id}")
                    .semantics { contentDescription = deleteCd }
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}
