package com.amdg.jajanyuks.ui.seller

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.amdg.jajanyuks.R
import com.amdg.jajanyuks.domain.Order
import com.amdg.jajanyuks.domain.OrderStatus
import com.amdg.jajanyuks.ui.components.JajanCard
import com.amdg.jajanyuks.ui.components.OrderLines
import com.amdg.jajanyuks.ui.components.StatusBadge
import com.amdg.jajanyuks.ui.components.orderStatusColor
import com.amdg.jajanyuks.ui.components.orderStatusContainerColor
import com.amdg.jajanyuks.ui.components.orderStatusLabel
import com.amdg.jajanyuks.ui.theme.Spacing

// One incoming order with the next action the seller can take.
@Composable
fun IncomingOrderCard(order: Order, onAccept: () -> Unit, onReject: () -> Unit, onReady: () -> Unit, onComplete: () -> Unit) {
    JajanCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(Spacing.md), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Text(order.buyerName.ifBlank { stringResource(R.string.buyer_default_name) }, style = MaterialTheme.typography.titleMedium)
            StatusBadge(
                text = orderStatusLabel(order.status),
                textColor = orderStatusColor(order.status),
                containerColor = orderStatusContainerColor(order.status),
            )
            OrderLines(order)
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                when (order.status) {
                    OrderStatus.PENDING -> {
                        Button(onClick = onAccept, modifier = Modifier.heightIn(min = Spacing.touchTarget)) {
                            Text(stringResource(R.string.accept))
                        }
                        OutlinedButton(onClick = onReject, modifier = Modifier.heightIn(min = Spacing.touchTarget)) {
                            Text(stringResource(R.string.reject))
                        }
                    }
                    OrderStatus.ACCEPTED -> Button(onClick = onReady, modifier = Modifier.heightIn(min = Spacing.touchTarget)) {
                        Text(stringResource(R.string.mark_ready))
                    }
                    OrderStatus.READY -> Button(onClick = onComplete, modifier = Modifier.heightIn(min = Spacing.touchTarget)) {
                        Text(stringResource(R.string.mark_completed))
                    }
                    else -> Unit
                }
            }
        }
    }
}
