package com.example.ui.settings

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.widget.MewoCounterWidgetProvider
import com.example.widget.MewoDialWidgetProvider
import com.example.widget.MewoStatusBarWidgetProvider
import com.example.widget.MewoTreatBowlWidgetProvider
import com.example.widget.MewoWidgetUpdater

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppearanceWidgetsCard() {
    val context = LocalContext.current
    val pinSupported = remember(context) { MewoWidgetUpdater.isRequestPinSupported(context) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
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
                    imageVector = Icons.Outlined.Widgets,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = stringResource(R.string.appearance_widgets_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.appearance_widgets_desc),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (pinSupported) {
                Spacer(modifier = Modifier.height(12.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PinWidgetButton(
                        label = stringResource(R.string.appearance_pin_dial),
                        testTag = "pin_dial_widget_button",
                        onClick = {
                            MewoWidgetUpdater.requestPinWidget(context, MewoDialWidgetProvider::class.java)
                        }
                    )
                    PinWidgetButton(
                        label = stringResource(R.string.appearance_pin_bar),
                        testTag = "pin_bar_widget_button",
                        onClick = {
                            MewoWidgetUpdater.requestPinWidget(context, MewoStatusBarWidgetProvider::class.java)
                        }
                    )
                    PinWidgetButton(
                        label = stringResource(R.string.appearance_pin_counter),
                        testTag = "pin_counter_widget_button",
                        onClick = {
                            MewoWidgetUpdater.requestPinWidget(context, MewoCounterWidgetProvider::class.java)
                        }
                    )
                    PinWidgetButton(
                        label = stringResource(R.string.appearance_pin_treats),
                        testTag = "pin_treats_widget_button",
                        onClick = {
                            MewoWidgetUpdater.requestPinWidget(context, MewoTreatBowlWidgetProvider::class.java)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun PinWidgetButton(
    label: String,
    testTag: String,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = MaterialTheme.colorScheme.primary
        ),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 48.dp)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = Icons.Outlined.Widgets,
            contentDescription = null,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.size(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge
        )
    }
}
