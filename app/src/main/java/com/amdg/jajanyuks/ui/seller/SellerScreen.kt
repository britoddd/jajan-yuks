package com.amdg.jajanyuks.ui.seller

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.amdg.jajanyuks.R
import com.amdg.jajanyuks.location.LocationService
import com.amdg.jajanyuks.ui.components.AccountTab
import com.amdg.jajanyuks.ui.components.JajanCard
import com.amdg.jajanyuks.ui.components.LogoutConfirmDialog
import com.amdg.jajanyuks.ui.components.LogoutNavItem
import com.amdg.jajanyuks.ui.components.RatingSummaryText
import com.amdg.jajanyuks.ui.components.StatusBadge
import com.amdg.jajanyuks.ui.theme.JajanTheme
import com.amdg.jajanyuks.ui.theme.Spacing

private val permissions = buildList {
    add(Manifest.permission.ACCESS_FINE_LOCATION)
    add(Manifest.permission.ACCESS_COARSE_LOCATION)
    // Android 13+ needs permission to show the "you are live" notification.
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) add(Manifest.permission.POST_NOTIFICATIONS)
}.toTypedArray()

@Composable
fun SellerScreen(onLogout: () -> Unit, viewModel: SellerViewModel = viewModel(factory = SellerViewModel.Factory)) {
    val context = LocalContext.current
    val menu by viewModel.menu.collectAsStateWithLifecycle()
    val orders by viewModel.activeOrders.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val voice by viewModel.voice.collectAsStateWithLifecycle()
    val rating by viewModel.rating.collectAsStateWithLifecycle()
    var adding by rememberSaveable { mutableStateOf(false) }
    var voiceOpen by rememberSaveable { mutableStateOf(false) }
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var confirmLogout by rememberSaveable { mutableStateOf(false) }
    val serviceIntent = remember { Intent(context, LocationService::class.java) }
    // Reads the service's StateFlow as Compose state, pausing while the app is in the background.
    val isLive by LocationService.isRunning.collectAsStateWithLifecycle()
    var denied by remember { mutableStateOf(false) }

    // Shows the system permission dialog; the lambda gets the result.
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        denied = !granted
        if (granted) ContextCompat.startForegroundService(context, serviceIntent)
    }

    Scaffold(
        bottomBar = {
            Column {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    windowInsets = WindowInsets(0),
                ) {
                    NavigationBarItem(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        icon = { Icon(Icons.Rounded.Storefront, contentDescription = null) },
                        label = { Text(stringResource(R.string.tab_home)) },
                    )
                    NavigationBarItem(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        icon = { Icon(Icons.Rounded.RestaurantMenu, contentDescription = null) },
                        label = { Text(stringResource(R.string.tab_menu)) },
                    )
                    NavigationBarItem(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        icon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                        label = { Text(stringResource(R.string.tab_account)) },
                    )
                    LogoutNavItem(onClick = { confirmLogout = true })
                }
            }
        },
    ) { innerPadding ->
        Box(Modifier.fillMaxSize().padding(innerPadding)) {
            when (selectedTab) {
                0 -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(Spacing.md),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    item {
                        JajanCard(Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(Spacing.md),
                                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                StatusBadge(
                                    text = stringResource(if (isLive) R.string.vendor_live else R.string.vendor_offline),
                                    textColor = if (isLive) JajanTheme.extra.open else JajanTheme.extra.closed,
                                    containerColor = if (isLive) JajanTheme.extra.openContainer else JajanTheme.extra.closedContainer,
                                )
                                Text(
                                    stringResource(if (isLive) R.string.status_live else R.string.status_offline),
                                    style = MaterialTheme.typography.bodyMedium,
                                    textAlign = TextAlign.Center,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Button(
                                    onClick = { if (isLive) context.stopService(serviceIntent) else launcher.launch(permissions) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isLive) JajanTheme.extra.closed else JajanTheme.extra.open,
                                    ),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = Spacing.touchTarget),
                                ) {
                                    Text(stringResource(if (isLive) R.string.stop_live else R.string.go_live))
                                }
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Text(stringResource(R.string.seller_rating_title), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                    RatingSummaryText(rating)
                                }
                            }
                        }
                    }
                    if (denied) item { Text(stringResource(R.string.permission_denied), color = MaterialTheme.colorScheme.error) }
                    item {
                        Text(
                            stringResource(R.string.incoming_orders, orders.size),
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    if (orders.isEmpty()) item { Text(stringResource(R.string.no_incoming_orders), color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    items(orders, key = { "order-${it.id}" }) { order ->
                        IncomingOrderCard(
                            order = order,
                            onAccept = { viewModel.accept(order) },
                            onReject = { viewModel.reject(order) },
                            onReady = { viewModel.markReady(order) },
                            onComplete = { viewModel.complete(order) },
                        )
                    }
                }
                1 -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(Spacing.md),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    item {
                        OutlinedButton(
                            onClick = { voiceOpen = true },
                            modifier = Modifier.fillMaxWidth().heightIn(min = Spacing.touchTarget),
                        ) {
                            Icon(Icons.Rounded.Mic, contentDescription = null)
                            Spacer(Modifier.width(Spacing.xs))
                            Text(stringResource(R.string.voice_button))
                        }
                    }
                    item {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(stringResource(R.string.menu_title), style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                            OutlinedButton(onClick = { adding = true }) { Text(stringResource(R.string.add_menu)) }
                        }
                    }
                    if (menu.isEmpty()) item { Text(stringResource(R.string.menu_empty), color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    items(menu, key = { it.id }) { item ->
                        MenuItemRow(
                            item = item,
                            onChangeStock = { delta -> viewModel.changeStock(item, delta) },
                            onDelete = { viewModel.delete(item) },
                        )
                    }
                }
                2 -> AccountTab(
                    rating = rating,
                    showRating = true,
                )
            }
        }
    }

    if (confirmLogout) {
        LogoutConfirmDialog(
            isLiveBlocked = isLive,
            onDismiss = { confirmLogout = false },
            onConfirm = {
                confirmLogout = false
                onLogout()
            },
        )
    }

    // One-time message, e.g. "not enough stock" when accepting an order.
    message?.let {
        AlertDialog(
            onDismissRequest = viewModel::messageShown,
            text = { Text(stringResource(it)) },
            confirmButton = { TextButton(onClick = viewModel::messageShown) { Text(stringResource(R.string.ok)) } },
        )
    }

    if (voiceOpen) {
        val close = {
            viewModel.resetVoice()
            voiceOpen = false
        }
        VoiceDialog(
            state = voice,
            onParse = viewModel::parseVoice,
            onVoiceUnavailable = viewModel::voiceUnavailable,
            onSave = {
                viewModel.applyVoice()
                voiceOpen = false
            },
            onRetry = viewModel::resetVoice,
            onDismiss = close,
        )
    }

    if (adding) {
        AddMenuItemDialog(
            onDismiss = { adding = false },
            onSave = { name, price, stock ->
                viewModel.addItem(name, price, stock)
                adding = false
            },
        )
    }
}
