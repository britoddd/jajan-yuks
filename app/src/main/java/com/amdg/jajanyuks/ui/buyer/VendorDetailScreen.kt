package com.amdg.jajanyuks.ui.buyer

import android.content.Intent
import android.text.format.DateUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.amdg.jajanyuks.R
import com.amdg.jajanyuks.domain.MenuItem
import com.amdg.jajanyuks.domain.isOnline
import com.amdg.jajanyuks.ui.components.BackButton
import com.amdg.jajanyuks.ui.components.JajanCard
import com.amdg.jajanyuks.ui.components.RatingSummaryText
import com.amdg.jajanyuks.ui.components.StatusBadge
import com.amdg.jajanyuks.ui.components.formatRupiah
import com.amdg.jajanyuks.ui.theme.JajanTheme
import com.amdg.jajanyuks.ui.theme.Spacing

@Composable
fun VendorDetailScreen(
    onBack: () -> Unit,
    onOrderPlaced: (orderId: String) -> Unit,
    viewModel: VendorDetailViewModel = viewModel(factory = VendorDetailViewModel.Factory),
) {
    val context = LocalContext.current
    val vendor by viewModel.vendor.collectAsStateWithLifecycle()
    val menu by viewModel.menu.collectAsStateWithLifecycle()
    val cart by viewModel.cart.collectAsStateWithLifecycle()
    val placing by viewModel.placing.collectAsStateWithLifecycle()
    val rating by viewModel.rating.collectAsStateWithLifecycle()
    val online = vendor?.isOnline() == true
    val canOrder = online && !viewModel.tooFar
    val total = menu.sumOf { it.price * (cart[it.id] ?: 0) }
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    Column(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            item { BackButton(onClick = onBack) }
            item {
                val v = vendor
                if (v == null) {
                    Text(stringResource(R.string.vendor_not_found))
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                        Text(v.name ?: stringResource(R.string.vendor_default_name), style = MaterialTheme.typography.headlineSmall)
                        RatingSummaryText(rating)
                        StatusBadge(
                            text = stringResource(if (online) R.string.vendor_live else R.string.vendor_offline),
                            textColor = if (online) JajanTheme.extra.open else JajanTheme.extra.closed,
                            containerColor = if (online) JajanTheme.extra.openContainer else JajanTheme.extra.closedContainer,
                        )
                        if (online && viewModel.tooFar) {
                            Text(
                                stringResource(R.string.too_far_to_order),
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }
            }
            item {
                PrimaryTabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = MaterialTheme.colorScheme.surface,
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text(stringResource(R.string.tab_menu)) },
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text(stringResource(R.string.tab_info)) },
                    )
                }
            }
            if (selectedTab == 0) {
                if (menu.isEmpty()) {
                    item { Text(stringResource(R.string.vendor_menu_empty), color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
                items(menu, key = { it.id }) { item ->
                    BuyerMenuRow(item, qty = cart[item.id] ?: 0, canOrder = canOrder, onChangeQty = { viewModel.changeQty(item, it) })
                }
            } else {
                val v = vendor
                if (v != null) {
                    item {
                        JajanCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(Spacing.md), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                                v.statusText?.takeIf { it.isNotBlank() }?.let {
                                    Text(it, style = MaterialTheme.typography.bodyLarge)
                                }
                                v.updatedAt?.let {
                                    Text(
                                        stringResource(R.string.updated_at, DateUtils.getRelativeTimeSpanString(it).toString()),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                RatingSummaryText(rating)
                            }
                        }
                    }
                }
            }
        }
        // Bottom CTA: place order if cart has items, otherwise offer walking directions when vendor is present.
        val v = vendor
        if (canOrder && total > 0) {
            Button(
                onClick = { viewModel.placeOrder(onOrderPlaced) },
                enabled = !placing,
                modifier = Modifier.fillMaxWidth().padding(Spacing.md).heightIn(min = Spacing.touchTarget),
            ) { Text(stringResource(R.string.place_order, formatRupiah(total))) }
        } else if (v != null && online) {
            OutlinedButton(
                onClick = {
                    val uri = "https://www.google.com/maps/dir/?api=1&destination=${v.lat},${v.lng}&travelmode=walking".toUri()
                    context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                },
                modifier = Modifier.fillMaxWidth().padding(Spacing.md).heightIn(min = Spacing.touchTarget),
            ) { Text(stringResource(R.string.route_here)) }
        }
    }
}

@Composable
private fun BuyerMenuRow(item: MenuItem, qty: Int, canOrder: Boolean, onChangeQty: (Int) -> Unit) {
    JajanCard(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(Spacing.md), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
                Text(item.name, style = MaterialTheme.typography.titleMedium)
                Text(formatRupiah(item.price), style = MaterialTheme.typography.bodyMedium)
                if (item.stock > 0) {
                    Text(
                        stringResource(R.string.stock_count, item.stock),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Text(
                        stringResource(R.string.sold_out),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
            if (canOrder && item.stock > 0) {
                OutlinedButton(onClick = { onChangeQty(-1) }, enabled = qty > 0) { Text("−") }
                Text("$qty", Modifier.padding(horizontal = Spacing.sm), style = MaterialTheme.typography.titleMedium)
                OutlinedButton(onClick = { onChangeQty(1) }, enabled = qty < item.stock) { Text("+") }
            }
        }
    }
}
