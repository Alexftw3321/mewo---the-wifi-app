package com.example.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Router
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.monitor.LiveMonitorSnapshot

@Composable
fun NetworkingInspectorCard(liveSnapshot: LiveMonitorSnapshot) {
    val details = liveSnapshot.wifiDetails
    val downstreamLabel = if (details.downstreamKbps > 0) {
        "${details.downstreamKbps / 1000} Mbps (${details.downstreamKbps} Kbps)"
    } else {
        "--"
    }
    val upstreamLabel = if (details.upstreamKbps > 0) {
        "${details.upstreamKbps / 1000} Mbps (${details.upstreamKbps} Kbps)"
    } else {
        "--"
    }
    val dnsLabel = if (details.dnsServers.isNotEmpty()) {
        details.dnsServers.joinToString(", ")
    } else {
        "--"
    }
    val validationLabel = stringResource(
        if (details.isValidated) R.string.networking_inspector_validated_yes
        else R.string.networking_inspector_validated_no
    )
    val meteredLabel = stringResource(
        if (details.isMetered) R.string.networking_inspector_metered_yes
        else R.string.networking_inspector_metered_no
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("networking_inspector_card"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Router,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = stringResource(R.string.networking_inspector_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.networking_inspector_desc),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(12.dp))
            InspectorRow(stringResource(R.string.networking_inspector_downstream), downstreamLabel)
            InspectorRow(stringResource(R.string.networking_inspector_upstream), upstreamLabel)
            InspectorRow(stringResource(R.string.networking_inspector_dns), dnsLabel)
            InspectorRow(stringResource(R.string.networking_inspector_validated), validationLabel)
            InspectorRow(stringResource(R.string.networking_inspector_metered), meteredLabel)
        }
    }
}

@Composable
private fun InspectorRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(end = 12.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
