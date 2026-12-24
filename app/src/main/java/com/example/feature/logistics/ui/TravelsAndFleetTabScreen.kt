package com.example.feature.logistics.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FlightLand
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.core.database.logistics.TripScheduleEntity
import com.example.core.database.logistics.VehicleBookingEntity
import com.example.core.i18n.AppLanguage
import com.example.core.types.EventRecord
import com.example.feature.logistics.domain.LogisticsWhatsAppShares
import com.example.feature.logistics.domain.TripStatus
import com.example.feature.logistics.domain.VehicleType
import com.example.feature.logistics.domain.formatLogisticsDateTime
import com.example.feature.logistics.ui.LogisticsDataState
import com.example.feature.logistics.ui.LogisticsMiniChip
import com.example.feature.logistics.ui.LogisticsToggleRow
import com.example.feature.logistics.ui.LogisticsViewModel
import com.example.feature.logistics.ui.TripEditorDialog
import com.example.feature.logistics.ui.VehicleEditorDialog
import com.example.ui.theme.CurrencyText
import com.example.ui.theme.EventDeskTokens
import com.example.ui.theme.EventDeskTypography
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GoldPrimaryButton
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusPill

private const val KEY_FLIGHT_TRAIN_MATCH = "FLEET::flight_train_match"
private const val KEY_SHOW_DECOR_NOTES = "FLEET::show_decor_notes"

private enum class FleetSubTab(val label: String) {
    RADAR("Pickup/Drop Radar"),
    VEHICLES("Vehicles & Expenses")
}

@Composable
fun TravelsAndFleetTabScreen(
    event: EventRecord,
    logisticsState: LogisticsDataState,
    viewModel: LogisticsViewModel,
    isOwner: Boolean,
    activeActorCode: String,
    privacyMasked: Boolean,
    shareLanguage: AppLanguage,
    onToggleSubFeature: (String, Boolean) -> Unit,
    onLogPettyCash: (title: String, amount: Long) -> Unit = { _, _ -> },
    onToast: (String) -> Unit
) {
    val tokens = EventDeskTokens.current
    val context = LocalContext.current
    var subTab by remember { mutableStateOf(FleetSubTab.RADAR) }
    var showTier3 by remember { mutableStateOf(false) }
    var showVehicleDialog by remember { mutableStateOf(false) }
    var editingVehicle by remember { mutableStateOf<VehicleBookingEntity?>(null) }
    var showTripDialog by remember { mutableStateOf(false) }
    var editingTrip by remember { mutableStateOf<TripScheduleEntity?>(null) }
    var showPettyCashDialog by remember { mutableStateOf(false) }

    val showFlightMatch = event.subFeatureOverrides[KEY_FLIGHT_TRAIN_MATCH] ?: true
    val showDecorNotes = event.subFeatureOverrides[KEY_SHOW_DECOR_NOTES] ?: true

    val vehicles = logisticsState.vehiclesForEvent(event.id)
    val trips = logisticsState.tripsForEvent(event.id)
    val guests = logisticsState.guestsForEvent(event.id)
    val financeSummary = logisticsState.financeSummaryForEvent(event.id)

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("travels_fleet_tab"),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FleetSubTab.entries.forEach { t ->
                        LogisticsMiniChip(label = t.label, selected = subTab == t, onClick = { subTab = t })
                    }
                }
                IconButton(onClick = { showTier3 = true }) {
                    Icon(Icons.Rounded.Settings, contentDescription = "Fleet settings", tint = tokens.goldAccent)
                }
            }
        }

        item {
            GlassCard(cornerRadius = 18.dp, strong = true, contentPadding = PaddingValues(14.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("Trips Scheduled", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                        Text("${trips.size} (${trips.count { it.status == TripStatus.ON_THE_WAY.name }} live)", style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Vehicles", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                        Text("${vehicles.size} booked", style = EventDeskTypography.titleMedium, color = tokens.goldText)
                    }
                    if (isOwner) {
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Fleet Total", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                            CurrencyText(financeSummary.travelsTotal, privacyMasked, EventDeskTypography.titleMedium, StatusEmerald, compact = true)
                        }
                    } else {
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Access", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                            StatusPill(label = "FARES HIDDEN", color = StatusAmber, dotVisible = false)
                        }
                    }
                }
                if (isOwner) {
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { viewModel.syncToEventFinance(event.id, activeActorCode) { onToast(it) } },
                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Sync Fleet Expenses to Event Finance")
                    }
                }
            }
        }

        if (subTab == FleetSubTab.RADAR) {
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Pickup / Drop Timeline", style = EventDeskTypography.titleLarge, color = tokens.textPrimary)
                    GoldPrimaryButton(
                        text = "Add Trip",
                        enabled = vehicles.isNotEmpty(),
                        onClick = { showTripDialog = true },
                        leadingContent = { Icon(Icons.Rounded.Add, contentDescription = null, tint = tokens.bgTop, modifier = Modifier.size(16.dp)) }
                    )
                }
            }
            if (trips.isEmpty()) {
                item {
                    GlassCard(cornerRadius = 16.dp, goldBorder = false, contentPadding = PaddingValues(18.dp)) {
                        Text("No trips scheduled yet. Add a vehicle and schedule station/airport pickups.", style = EventDeskTypography.bodyMedium, color = tokens.textMuted)
                    }
                }
            } else {
                items(trips, key = { it.id }) { trip ->
                    val vehicle = vehicles.firstOrNull { it.id == trip.vehicleId }
                    val status = runCatching { TripStatus.valueOf(trip.status) }.getOrDefault(TripStatus.SCHEDULED)
                    val matchedGuest = remember(trip.guestNames, guests) {
                        guests.firstOrNull { g ->
                            trip.guestNames.contains(g.guestName.substringBefore(" "), ignoreCase = true) ||
                                g.guestName.contains(trip.guestNames.substringBefore(" "), ignoreCase = true)
                        }
                    }
                    val flightInfo = matchedGuest?.let { "${it.trainOrFlightNo} • ${it.phone}".trim(' ', '•') }.orEmpty()

                    GlassCard(cornerRadius = 18.dp, goldBorder = status == TripStatus.ON_THE_WAY, contentPadding = PaddingValues(14.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(trip.tripTitle, style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Schedule, contentDescription = null, tint = tokens.goldAccent, modifier = Modifier.size(13.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(formatLogisticsDateTime(trip.scheduledTime), style = EventDeskTypography.labelSmall, color = tokens.goldText)
                                }
                            }
                            StatusPill(
                                label = status.label,
                                color = when (status) {
                                    TripStatus.ON_THE_WAY -> StatusAmber
                                    TripStatus.COMPLETED -> StatusEmerald
                                    TripStatus.SCHEDULED -> tokens.goldAccent
                                },
                                dotVisible = true
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = StatusEmerald, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("${trip.pickupLocation}  →  ${trip.dropLocation}", style = EventDeskTypography.labelSmall, color = tokens.textPrimary)
                        }
                        Text("Guests: ${trip.guestNames}", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                        if (showFlightMatch && flightInfo.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.FlightLand, contentDescription = null, tint = StatusAmber, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Matched Arrival: $flightInfo", style = EventDeskTypography.labelSmall, color = StatusAmber)
                            }
                        }
                        if (vehicle != null) {
                            Spacer(Modifier.height(4.dp))
                            Text("Vehicle: ${vehicle.vehicleNumber} • Driver: ${vehicle.driverName}", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            if (vehicle != null && vehicle.driverPhone.isNotBlank()) {
                                Surface(
                                    onClick = { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${vehicle.driverPhone}"))) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = StatusEmerald.copy(alpha = 0.14f),
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Call, contentDescription = "Call driver", tint = StatusEmerald, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Call", style = EventDeskTypography.labelSmall, color = StatusEmerald)
                                    }
                                }
                            }
                            Surface(
                                onClick = {
                                    val msg = LogisticsWhatsAppShares.buildDriverTripSheet(shareLanguage, event.title, trip, vehicle, flightInfo)
                                    LogisticsWhatsAppShares.shareText(context, msg, "Share Driver Trip Sheet")
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = tokens.goldAccent.copy(alpha = 0.16f),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Share, contentDescription = "Share trip", tint = tokens.goldText, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("WhatsApp", style = EventDeskTypography.labelSmall, color = tokens.goldText)
                                }
                            }
                            val nextStatus = when (status) {
                                TripStatus.SCHEDULED -> TripStatus.ON_THE_WAY
                                TripStatus.ON_THE_WAY -> TripStatus.COMPLETED
                                TripStatus.COMPLETED -> TripStatus.SCHEDULED
                            }
                            Surface(
                                onClick = {
                                    val now = System.currentTimeMillis()
                                    viewModel.saveTrip(
                                        trip.copy(
                                            status = nextStatus.name,
                                            actualDepartureTime = if (nextStatus == TripStatus.ON_THE_WAY) now else trip.actualDepartureTime,
                                            actualArrivalTime = if (nextStatus == TripStatus.COMPLETED) now else trip.actualArrivalTime
                                        ),
                                        activeActorCode
                                    ) { onToast("${trip.tripTitle} → ${nextStatus.label}") }
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = tokens.chipFill,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text(
                                    text = if (status == TripStatus.SCHEDULED) "Start" else if (status == TripStatus.ON_THE_WAY) "Complete" else "Reset",
                                    style = EventDeskTypography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = tokens.textPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // Vehicles & Expenses Tab
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Fleet & Expenses", style = EventDeskTypography.titleLarge, color = tokens.textPrimary)
                    GoldPrimaryButton(
                        text = "Add Vehicle",
                        onClick = { showVehicleDialog = true },
                        leadingContent = { Icon(Icons.Rounded.Add, contentDescription = null, tint = tokens.bgTop, modifier = Modifier.size(16.dp)) }
                    )
                }
            }
            if (!isOwner) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = StatusAmber.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, StatusAmber.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Supervisor Mode: Base fares & vendor totals are hidden. Log driver toll or bhatta receipts straight into Petty Cash:",
                                style = EventDeskTypography.labelSmall,
                                color = StatusAmber
                            )
                            GoldPrimaryButton(
                                text = "Log Toll / Bhatta (Petty Cash)",
                                onClick = { showPettyCashDialog = true },
                                modifier = Modifier.fillMaxWidth().testTag("fleet_log_petty_cash_button")
                            )
                        }
                    }
                }
            }
            items(vehicles, key = { it.id }) { v ->
                val vType = runCatching { VehicleType.valueOf(v.vehicleType).label }.getOrDefault(v.vehicleType)
                val vTotal = v.baseFare + v.extraKmOrHrCharge + v.driverBhattaFood + v.nightHaltCharge + v.tollParkingCharge
                GlassCard(cornerRadius = 18.dp, goldBorder = false, contentPadding = PaddingValues(14.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.DirectionsBus, contentDescription = null, tint = tokens.goldText, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${v.vehicleNumber} • $vType", style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                            Text("Driver: ${v.driverName} • ${v.driverPhone}", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                        }
                        if (v.driverPhone.isNotBlank()) {
                            IconButton(onClick = { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${v.driverPhone}"))) }) {
                                Icon(Icons.Rounded.Call, contentDescription = "Call driver", tint = StatusEmerald, modifier = Modifier.size(18.dp))
                            }
                        }
                        IconButton(onClick = { editingVehicle = v }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit vehicle", tint = tokens.goldAccent, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { viewModel.deleteVehicle(v.id, activeActorCode) { onToast("Removed vehicle") } }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete vehicle", tint = tokens.textMuted, modifier = Modifier.size(18.dp))
                        }
                    }
                    if (showDecorNotes && v.floralDecorTimingNote.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text("Decor Note: ${v.floralDecorTimingNote}", style = EventDeskTypography.labelSmall, color = StatusAmber)
                    }
                    if (isOwner) {
                        Spacer(Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text("Base Fare", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                CurrencyText(v.baseFare, privacyMasked, EventDeskTypography.labelMedium, tokens.textPrimary)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Bhatta/Halt/Toll", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                CurrencyText(v.driverBhattaFood + v.nightHaltCharge + v.tollParkingCharge + v.extraKmOrHrCharge, privacyMasked, EventDeskTypography.labelMedium, StatusAmber)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Total", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                CurrencyText(vTotal, privacyMasked, EventDeskTypography.labelLarge, tokens.goldText)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showTier3) {
        Dialog(onDismissRequest = { showTier3 = false }) {
            GlassCard(cornerRadius = 22.dp, strong = true, contentPadding = PaddingValues(18.dp)) {
                Text("Travels & Fleet Controls", style = EventDeskTypography.headlineLarge, color = tokens.goldText)
                Spacer(Modifier.height(10.dp))
                LogisticsToggleRow("Train / Flight Auto-Match", "Show linked guest train/flight arrival info on trip cards", showFlightMatch) { onToggleSubFeature(KEY_FLIGHT_TRAIN_MATCH, it) }
                Spacer(Modifier.height(8.dp))
                LogisticsToggleRow("Show Decor Timing Notes", "Display floral ribbon & baraat banner timings", showDecorNotes) { onToggleSubFeature(KEY_SHOW_DECOR_NOTES, it) }
                Spacer(Modifier.height(12.dp))
                GoldPrimaryButton(text = "Done", onClick = { showTier3 = false }, modifier = Modifier.fillMaxWidth())
            }
        }
    }

    if (showVehicleDialog || editingVehicle != null) {
        VehicleEditorDialog(
            eventId = event.id,
            existing = editingVehicle,
            isOwner = isOwner,
            onSave = { v -> viewModel.saveVehicle(v, activeActorCode) { onToast("Saved ${v.vehicleNumber}") }; showVehicleDialog = false; editingVehicle = null },
            onDismiss = { showVehicleDialog = false; editingVehicle = null }
        )
    }

    if (showTripDialog || editingTrip != null) {
        TripEditorDialog(
            eventId = event.id,
            vehicles = vehicles,
            existing = editingTrip,
            onSave = { t -> viewModel.saveTrip(t, activeActorCode) { onToast("Saved trip ${t.tripTitle}") }; showTripDialog = false; editingTrip = null },
            onDismiss = { showTripDialog = false; editingTrip = null }
        )
    }

    if (showPettyCashDialog) {
        var titleText by remember { mutableStateOf("Driver Toll & Bhatta") }
        var amountText by remember { mutableStateOf("") }
        Dialog(onDismissRequest = { showPettyCashDialog = false }) {
            GlassCard(cornerRadius = 20.dp, strong = true, contentPadding = PaddingValues(18.dp)) {
                Text("Log Toll / Bhatta", style = EventDeskTypography.headlineLarge, color = tokens.goldText)
                Text("Submits to Owner for Petty Cash approval.", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(value = titleText, onValueChange = { titleText = it }, label = { Text("Expense Note") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = amountText, onValueChange = { amountText = it.filter(Char::isDigit) }, label = { Text("Amount ₹") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(12.dp))
                GoldPrimaryButton(
                    text = "Submit Receipt",
                    enabled = titleText.isNotBlank() && (amountText.toLongOrNull() ?: 0L) > 0L,
                    onClick = {
                        onLogPettyCash(titleText.trim(), amountText.toLongOrNull() ?: 0L)
                        showPettyCashDialog = false
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
