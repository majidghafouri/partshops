package ir.partshops.nativeapp.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ir.partshops.nativeapp.data.remote.RequestDto
import ir.partshops.nativeapp.ui.formatCountdown
import ir.partshops.nativeapp.ui.formatDate
import ir.partshops.nativeapp.ui.formatNumber
import ir.partshops.nativeapp.ui.remainingSeconds
import ir.partshops.nativeapp.ui.requestStatusColor
import ir.partshops.nativeapp.ui.requestStatusLabel
import ir.partshops.nativeapp.ui.theme.PartshopGreen
import ir.partshops.nativeapp.ui.theme.PartshopOrange
import kotlinx.coroutines.delay

@Composable
fun RequestListCard(
    request: RequestDto,
    modifier: Modifier = Modifier,
    showCustomer: Boolean = false,
    onClick: () -> Unit,
) {
    val remaining by produceState(
        initialValue = remainingSeconds(request.expiresAt),
        key1 = request.expiresAt,
        key2 = request.status,
    ) {
        if (request.status == "OPEN") {
            while (value > 0) {
                delay(1000)
                value = remainingSeconds(request.expiresAt)
            }
        }
    }

    CardContainer(modifier = modifier.clickable(onClick = onClick)) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = request.items.joinToString("، ") { it.title }.ifBlank { "درخواست قطعه" },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                StatusPill(
                    text = requestStatusLabel(request.status),
                    color = requestStatusColor(request.status),
                )
            }

            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Filled.Schedule,
                    contentDescription = null,
                    modifier = Modifier.size(13.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = formatDate(request.createdAt),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (!request.city.isNullOrBlank()) {
                    Spacer(Modifier.width(10.dp))
                    Icon(
                        Icons.Filled.LocationOn,
                        contentDescription = null,
                        modifier = Modifier.size(13.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = request.city,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (showCustomer && request.customer.name.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.Person,
                        contentDescription = null,
                        modifier = Modifier.size(13.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = request.customer.name,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${formatNumber(request.items.size)} قطعه · ${formatNumber(request.offerCount)} پیشنهاد",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (request.status == "OPEN" && remaining > 0) {
                    Text(
                        text = formatCountdown(remaining),
                        style = MaterialTheme.typography.labelMedium,
                        color = PartshopOrange,
                    )
                } else if (request.myOffer != null) {
                    Text(
                        text = "پیشنهاد شما ثبت شده",
                        style = MaterialTheme.typography.bodySmall,
                        color = PartshopGreen,
                    )
                }
            }
        }
    }
}

@Suppress("unused")
private val unusedColor: Color = Color.Unspecified
