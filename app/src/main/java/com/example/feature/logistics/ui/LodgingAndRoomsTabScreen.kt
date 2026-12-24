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
import androidx.compose.material.icons.rounded.Accessible
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FlightLand
import androidx.compose.material.icons.rounded.Hotel
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import com.example.core.database.logistics.GuestEntity
import com.example.core.database.logistics.LodgingPropertyEntity
import com.example.core.database.logistics.RoomAllocationEntity
import com.example.core.i18n.AppLanguage
import com.example.core.types.EventRecord
import com.example.feature.logistics.domain.FloorTag
import com.example.feature.logistics.domain.GuestDietTag
import com.example.feature.logistics.domain.GuestSideTag
import com.example.feature.logistics.domain.LogisticsFinanceAggregator
import com.example.feature.logistics.domain.LogisticsWhatsAppShares
import com.example.feature.logistics.domain.RoomCheckInStatus
import com.example.feature.logistics.domain.RsvpStatus
import com.example.feature.logistics.domain.formatLogisticsDateTime
import com.example.ui.theme.CurrencyText
import com.example.ui.theme.EventDeskTokens
import com.example.ui.theme.EventDeskTypography
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GoldPrimaryButton
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusPill

private const val KEY_ELDERLY_BADGES = "LODGING::elderly_badges"
private const val KEY_CHECKOUT_ALERTS = "LODGING::checkout_alerts"
private const val KEY_VIP_HIGHLIGHT = "LODGING::vip_highlight"

private enum class LodgingSubTab(val label: String) {
    GUESTS("Guest & VIP List"),
    ROOMS("Room Matrix")
}

@Composable
fun LodgingAndRoomsTabScreen(
    event: EventRecord,
    logisticsState: LogisticsDataState,
    viewModel: LogisticsViewModel,
    isOwner: Boolean,
    activeActorCode: String,
    privacyMasked: Boolean,
    shareLanguage: AppLanguage,
    onToggleSubFeature: (String, Boolean) -> Unit,
    onToast: (String) -> Unit
) {
    val tokens = EventDeskTokens.current
    val context = LocalContext.current
    var subTab by remember { mutableStateOf(LodgingSubTab.ROOMS) }
    var showTier3 by remember { mutableStateOf(false) }
    var showGuestDialog by remember { mutableStateOf(false) }
    var editingGuest by remember { mutableStateOf<GuestEntity?>(null) }
    var showPropDialog by remember { mutableStateOf(false) }
    var editingProp by remember { mutableStateOf<LodgingPropertyEntity?>(null) }
    var showRoomDialog by remember { mutableStateOf(false) }
    var editingRoom by remember { mutableStateOf<RoomAllocationEntity?>(null) }
    var extrasTargetRoom by remember { mutableStateOf<RoomAllocationEntity?>(null) }

    val showElderlyBadges = event.subFeatureOverrides[KEY_ELDERLY_BADGES] ?: true
    val showCheckoutAlerts = event.subFeatureOverrides[KEY_CHECKOUT_ALERTS] ?: true
    val highlightVips = event.subFeatureOverrides[KEY_VIP_HIGHLIGHT] ?: true

    val guests = logisticsState.guestsForEvent(event.id)
    val properties = logisticsState.propertiesForEvent(event.id)
    val rooms = logisticsState.roomsForEvent(event.id)
    val financeSummary = logisticsState.financeSummaryForEvent(event.id)

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("lodging_rooms_tab"),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Sub-pills + Tier 3 gear
        item {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LodgingSubTab.entries.forEach { t ->
                        LogisticsMiniChip(label = t.label, selected = subTab == t, onClick = { subTab = t })
                    }
                }
                IconButton(onClick = { showTier3 = true }) {
                    Icon(Icons.Rounded.Settings, contentDescription = "Lodging settings", tint = tokens.goldAccent)
                }
            }
        }

        // Snapshot Strip + 1-Tap Finance Sync (Owner Only)
        item {
            GlassCard(cornerRadius = 18.dp, strong = true, contentPadding = PaddingValues(14.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("Guests / VIPs", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                        Text("${guests.size} (${guests.count { it.isVip }} VIP)", style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Rooms Booked", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                        Text("${rooms.size} (${rooms.sumOf { it.extraMattressCount }} ext.)", style = EventDeskTypography.titleMedium, color = tokens.goldText)
                    }
                    if (isOwner) {
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Lodging Total", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                            CurrencyText(financeSummary.lodgingTotal, privacyMasked, EventDeskTypography.titleMedium, StatusEmerald, compact = true)
                        }
                    } else {
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Access", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                            StatusPill(label = "RATES HIDDEN", color = StatusAmber, dotVisible = false)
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
                        Text("Sync Lodging, Fleet & Print to Event Finance")
                    }
                }
            }
        }

        if (subTab == LodgingSubTab.GUESTS) {
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Master Guest & VIP List", style = EventDeskTypography.titleLarge, color = tokens.textPrimary)
                    GoldPrimaryButton(
                        text = "Add Guest",
                        onClick = { showGuestDialog = true },
                        leadingContent = { Icon(Icons.Rounded.Add, contentDescription = null, tint = tokens.bgTop, modifier = Modifier.size(16.dp)) }
                    )
                }
            }
            if (guests.isEmpty()) {
                item {
                    GlassCard(cornerRadius = 16.dp, goldBorder = false, contentPadding = PaddingValues(18.dp)) {
                        Text("No guests added for this event yet.", style = EventDeskTypography.bodyMedium, color = tokens.textMuted)
                    }
                }
            } else {
                items(guests, key = { it.id }) { g ->
                    val side = runCatching { GuestSideTag.valueOf(g.sideTag).label }.getOrDefault(g.sideTag)
                    val diet = runCatching { GuestDietTag.valueOf(g.dietTag).label }.getOrDefault(g.dietTag)
                    val rsvp = runCatching { RsvpStatus.valueOf(g.rsvpStatus) }.getOrDefault(RsvpStatus.CONFIRMED)
                    GlassCard(
                        cornerRadius = 16.dp,
                        goldBorder = highlightVips && g.isVip,
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(g.guestName, style = EventDeskTypography.titleMedium, color = if (highlightVips && g.isVip) tokens.goldText else tokens.textPrimary)
                                Text("${g.groupOrFamilyName.ifBlank { side }} • $diet", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                            }
                            if (g.phone.isNotBlank()) {
                                IconButton(onClick = {
                                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${g.phone}")))
                                }) {
                                    Icon(Icons.Rounded.Call, contentDescription = "Call guest", tint = StatusEmerald, modifier = Modifier.size(18.dp))
                                }
                            }
                            IconButton(onClick = { editingGuest = g }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit guest", tint = tokens.goldAccent, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { viewModel.deleteGuest(g.id, activeActorCode) { onToast("Removed guest") } }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete guest", tint = tokens.textMuted, modifier = Modifier.size(18.dp))
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (g.isVip) StatusPill(label = "VIP", color = tokens.goldAccent, dotVisible = false)
                            StatusPill(
                                label = rsvp.label,
                                color = when (rsvp) {
                                    RsvpStatus.ARRIVED -> StatusEmerald
                                    RsvpStatus.DEPARTED -> tokens.textMuted
                                    RsvpStatus.CONFIRMED -> StatusAmber
                                },
                                dotVisible = false
                            )
                            if (g.isOutstation) StatusPill(label = "OUTSTATION", color = StatusAmber, dotVisible = false)
                        }
                        if (g.trainOrFlightNo.isNotBlank() || g.arrivalDateTime != null) {
                            Spacer(Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.FlightLand, contentDescription = null, tint = tokens.goldAccent, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    "${g.trainOrFlightNo.ifBlank { "Arrival" }} • ${formatLogisticsDateTime(g.arrivalDateTime)}",
                                    style = EventDeskTypography.labelSmall,
                                    color = tokens.textPrimary
                                )
                            }
                        }
                        if (g.specialNote.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(g.specialNote, style = EventDeskTypography.labelSmall, color = StatusAmber)
                        }
                    }
                }
            }
        } else {
            // Room Matrix Tab
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GoldPrimaryButton(
                        text = "+ Allocate Room",
                        enabled = properties.isNotEmpty(),
                        onClick = { showRoomDialog = true },
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = { showPropDialog = true },
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Rounded.Hotel, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add Hotel")
                    }
                }
            }

            if (properties.isEmpty()) {
                item {
                    GlassCard(cornerRadius = 16.dp, goldBorder = false, contentPadding = PaddingValues(18.dp)) {
                        Text("Tap 'Add Hotel' to add a lodge/guest house and begin allocating rooms.", style = EventDeskTypography.bodyMedium, color = tokens.textMuted)
                    }
                }
            }

            properties.forEach { prop ->
                val propRooms = rooms.filter { it.propertyId == prop.id }
                item(key = "prop_${prop.id}") {
                    GlassCard(cornerRadius = 18.dp, strong = true, contentPadding = PaddingValues(14.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Hotel, contentDescription = null, tint = tokens.goldText, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(prop.hotelName, style = EventDeskTypography.titleMedium, color = tokens.goldText)
                                Text("In ${prop.checkInRuleTime} • Out ${prop.checkOutRuleTime} • ${propRooms.size} rooms", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                            }
                            IconButton(onClick = {
                                val text = LogisticsWhatsAppShares.buildHotelRoomAllocationList(shareLanguage, event.title, prop, propRooms)
                                LogisticsWhatsAppShares.shareText(context, text, "Share Room List (${shareLanguage.englishName})")
                            }) {
                                Icon(Icons.Rounded.Share, contentDescription = "Share hotel room list", tint = StatusEmerald, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { editingProp = prop }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit hotel", tint = tokens.goldAccent, modifier = Modifier.size(18.dp))
                            }
                        }
                        if (isOwner) {
                            Spacer(Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row {
                                    Text("Room: ", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                    CurrencyText(prop.defaultRoomRate, privacyMasked, EventDeskTypography.labelSmall, tokens.goldText)
                                }
                                Row {
                                    Text("Mattress: ", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                    CurrencyText(prop.extraMattressRate, privacyMasked, EventDeskTypography.labelSmall, StatusAmber)
                                }
                            }
                        }
                    }
                }

                items(propRooms, key = { it.id }) { room ->
                    val floor = runCatching { FloorTag.valueOf(room.floorTag) }.getOrDefault(FloorTag.GROUND_FLOOR)
                    val status = runCatching { RoomCheckInStatus.valueOf(room.checkInStatus) }.getOrDefault(RoomCheckInStatus.BOOKED)
                    val overdue = showCheckoutAlerts && LogisticsFinanceAggregator.isCheckoutOverdue(room, prop)

                    GlassCard(cornerRadius = 16.dp, goldBorder = !overdue, contentPadding = PaddingValues(14.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Room ${room.roomNumber} • ${room.sideZone}", style = EventDeskTypography.titleMedium, color = tokens.textPrimary)
                                Text("${room.assignedGuestNames} (${room.guestCount} guests)", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                            }
                            IconButton(onClick = { editingRoom = room }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit room", tint = tokens.goldAccent, modifier = Modifier.size(18.dp))
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (showElderlyBadges) {
                                StatusPill(
                                    label = if (floor.isElderlyFriendly) "♿ ${floor.shortBadge}" else floor.shortBadge,
                                    color = if (floor.isElderlyFriendly) StatusEmerald else tokens.textMuted,
                                    dotVisible = false
                                )
                            }
                            StatusPill(
                                label = status.label,
                                color = when (status) {
                                    RoomCheckInStatus.CHECKED_IN -> StatusEmerald
                                    RoomCheckInStatus.CHECKED_OUT -> tokens.textMuted
                                    RoomCheckInStatus.BOOKED -> StatusAmber
                                },
                                dotVisible = true
                            )
                            if (overdue) {
                                StatusPill(label = "CHECKOUT OVERDUE", color = StatusCrimson, dotVisible = true)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            // Live Check-In Toggle Pill
                            val nextStatus = when (status) {
                                RoomCheckInStatus.BOOKED -> RoomCheckInStatus.CHECKED_IN
                                RoomCheckInStatus.CHECKED_IN -> RoomCheckInStatus.CHECKED_OUT
                                RoomCheckInStatus.CHECKED_OUT -> RoomCheckInStatus.BOOKED
                            }
                            Surface(
                                onClick = {
                                    viewModel.saveRoom(room.copy(checkInStatus = nextStatus.name), activeActorCode) {
                                        onToast("Room ${room.roomNumber} → ${nextStatus.label}")
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = StatusEmerald.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, StatusEmerald.copy(alpha = 0.4f)),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text(
                                    text = if (status == RoomCheckInStatus.BOOKED) "Check In" else if (status == RoomCheckInStatus.CHECKED_IN) "Check Out" else "Re-Open",
                                    style = EventDeskTypography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = StatusEmerald,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                            // Quick + Extra Mattress Stepper
                            Surface(
                                onClick = {
                                    viewModel.saveRoom(room.copy(extraMattressCount = room.extraMattressCount + 1), activeActorCode) {
                                        onToast("Added extra mattress to Room ${room.roomNumber}")
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = tokens.goldAccent.copy(alpha = 0.16f),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text(
                                    text = "+ Mattress (${room.extraMattressCount})",
                                    style = EventDeskTypography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = tokens.goldText,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                            if (isOwner) {
                                Surface(
                                    onClick = { extrasTargetRoom = room },
                                    shape = RoundedCornerShape(10.dp),
                                    color = tokens.chipFill,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Text(
                                        text = "Extras ₹",
                                        style = EventDeskTypography.labelSmall,
                                        color = tokens.textPrimary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                        if (isOwner && (room.roomServiceExtrasCost > 0L || room.lateCheckoutPenalty > 0L)) {
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row {
                                    Text("Extras: ", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                    CurrencyText(room.roomServiceExtrasCost, privacyMasked, EventDeskTypography.labelSmall, StatusAmber)
                                }
                                if (room.lateCheckoutPenalty > 0L) {
                                    Row {
                                        Text("Late Fee: ", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                                        CurrencyText(room.lateCheckoutPenalty, privacyMasked, EventDeskTypography.labelSmall, StatusCrimson)
                                    }
                                }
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
                Text("Lodging & Guest Controls", style = EventDeskTypography.headlineLarge, color = tokens.goldText)
                Spacer(Modifier.height(10.dp))
                LogisticsToggleRow("Elderly Floor Badges", "Show Ground Floor / Lift badges on room cards", showElderlyBadges) { onToggleSubFeature(KEY_ELDERLY_BADGES, it) }
                Spacer(Modifier.height(8.dp))
                LogisticsToggleRow("Checkout Overdue Alert", "Flag Checked-In rooms past hotel checkout rule time", showCheckoutAlerts) { onToggleSubFeature(KEY_CHECKOUT_ALERTS, it) }
                Spacer(Modifier.height(8.dp))
                LogisticsToggleRow("Highlight VIP Gold Borders", "Emphasize VIP guests across the guest list", highlightVips) { onToggleSubFeature(KEY_VIP_HIGHLIGHT, it) }
                Spacer(Modifier.height(12.dp))
                GoldPrimaryButton(text = "Done", onClick = { showTier3 = false }, modifier = Modifier.fillMaxWidth())
            }
        }
    }

    if (showGuestDialog || editingGuest != null) {
        GuestEditorDialog(
            eventId = event.id,
            existing = editingGuest,
            onSave = { g -> viewModel.saveGuest(g, activeActorCode) { onToast("Saved ${g.guestName}") }; showGuestDialog = false; editingGuest = null },
            onDismiss = { showGuestDialog = false; editingGuest = null }
        )
    }

    if (showPropDialog || editingProp != null) {
        LodgingPropertyEditorDialog(
            eventId = event.id,
            existing = editingProp,
            isOwner = isOwner,
            onSave = { p -> viewModel.saveProperty(p, activeActorCode) { onToast("Saved ${p.hotelName}") }; showPropDialog = false; editingProp = null },
            onDismiss = { showPropDialog = false; editingProp = null }
        )
    }

    if (showRoomDialog || editingRoom != null) {
        RoomAllocationEditorDialog(
            eventId = event.id,
            properties = properties,
            existing = editingRoom,
            isOwner = isOwner,
            onSave = { r -> viewModel.saveRoom(r, activeActorCode) { onToast("Saved Room ${r.roomNumber}") }; showRoomDialog = false; editingRoom = null },
            onDismiss = { showRoomDialog = false; editingRoom = null }
        )
    }

    extrasTargetRoom?.let { room ->
        var extrasText by remember { mutableStateOf(room.roomServiceExtrasCost.toString()) }
        var penaltyText by remember { mutableStateOf(room.lateCheckoutPenalty.toString()) }
        Dialog(onDismissRequest = { extrasTargetRoom = null }) {
            GlassCard(cornerRadius = 20.dp, strong = true, contentPadding = PaddingValues(18.dp)) {
                Text("Room ${room.roomNumber} Extras", style = EventDeskTypography.headlineLarge, color = tokens.goldText)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(value = extrasText, onValueChange = { extrasText = it.filter(Char::isDigit) }, label = { Text("Room Service Extras (Tea/Water/Laundry ₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = penaltyText, onValueChange = { penaltyText = it.filter(Char::isDigit) }, label = { Text("Late Checkout Penalty (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(12.dp))
                GoldPrimaryButton(
                    text = "Save Extras",
                    onClick = {
                        viewModel.saveRoom(
                            room.copy(
                                roomServiceExtrasCost = extrasText.toLongOrNull() ?: 0L,
                                lateCheckoutPenalty = penaltyText.toLongOrNull() ?: 0L
                            ),
                            activeActorCode
                        ) { onToast("Updated Room ${room.roomNumber} charges") }
                        extrasTargetRoom = null
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
