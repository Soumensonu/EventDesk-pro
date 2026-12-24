package com.example.feature.logistics.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.database.logistics.GuestEntity
import com.example.core.database.logistics.LodgingPropertyEntity
import com.example.core.database.logistics.RoomAllocationEntity
import com.example.core.database.logistics.TripScheduleEntity
import com.example.core.database.logistics.VehicleBookingEntity
import com.example.core.db.SeedData
import com.example.core.types.SyncStatus
import com.example.feature.logistics.domain.FloorTag
import com.example.feature.logistics.domain.GuestDietTag
import com.example.feature.logistics.domain.GuestSideTag
import com.example.feature.logistics.domain.RoomCheckInStatus
import com.example.feature.logistics.domain.RsvpStatus
import com.example.feature.logistics.domain.TripStatus
import com.example.feature.logistics.domain.VehicleType
import com.example.ui.components.EventDeskDropdownField
import com.example.ui.theme.EventDeskTokens
import com.example.ui.theme.EventDeskTypography
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GoldPrimaryButton

@Composable
internal fun LogisticsMiniChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = EventDeskTokens.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) tokens.goldAccent else tokens.chipFill,
        border = BorderStroke(1.dp, if (selected) tokens.goldAccent else tokens.subtleBorder),
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = EventDeskTypography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp),
                color = if (selected) Color(0xFF0B0F1A) else tokens.textPrimary,
                maxLines = 1
            )
        }
    }
}

@Composable
internal fun LogisticsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val tokens = EventDeskTokens.current
    Surface(shape = RoundedCornerShape(14.dp), color = tokens.chipFill, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = EventDeskTypography.labelLarge, color = tokens.textPrimary)
                Text(subtitle, style = EventDeskTypography.labelSmall, color = tokens.textMuted)
            }
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}

@Composable
fun GuestEditorDialog(
    eventId: String,
    existing: GuestEntity?,
    onSave: (GuestEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = EventDeskTokens.current
    var name by remember { mutableStateOf(existing?.guestName ?: "") }
    var phone by remember { mutableStateOf(existing?.phone ?: "") }
    var family by remember { mutableStateOf(existing?.groupOrFamilyName ?: "") }
    var sideTag by remember {
        mutableStateOf(runCatching { GuestSideTag.valueOf(existing?.sideTag ?: GuestSideTag.GENERAL.name) }.getOrDefault(GuestSideTag.GENERAL))
    }
    var dietTag by remember {
        mutableStateOf(runCatching { GuestDietTag.valueOf(existing?.dietTag ?: GuestDietTag.NON_VEG.name) }.getOrDefault(GuestDietTag.NON_VEG))
    }
    var rsvp by remember {
        mutableStateOf(runCatching { RsvpStatus.valueOf(existing?.rsvpStatus ?: RsvpStatus.CONFIRMED.name) }.getOrDefault(RsvpStatus.CONFIRMED))
    }
    var isVip by remember { mutableStateOf(existing?.isVip ?: false) }
    var isOutstation by remember { mutableStateOf(existing?.isOutstation ?: true) }
    var trainFlight by remember { mutableStateOf(existing?.trainOrFlightNo ?: "") }
    var specialNote by remember { mutableStateOf(existing?.specialNote ?: "") }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        GlassCard(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).heightIn(max = 680.dp),
            cornerRadius = 22.dp,
            strong = true,
            contentPadding = PaddingValues(18.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(if (existing == null) "Add Guest / VIP" else "Edit Guest", style = EventDeskTypography.headlineLarge, color = tokens.goldText)
                IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, contentDescription = "Close", tint = tokens.textMuted) }
            }
            Column(
                modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Guest / Head Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = family, onValueChange = { family = it }, label = { Text("Family / Group") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Text("Side / Group Tag", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(GuestSideTag.entries) { tag ->
                        LogisticsMiniChip(label = tag.label, selected = sideTag == tag, onClick = { sideTag = tag })
                    }
                }
                EventDeskDropdownField(
                    label = "Dietary Preference",
                    selectedText = dietTag.label,
                    options = GuestDietTag.entries,
                    optionLabel = { it.label },
                    onSelect = { dietTag = it },
                    testTag = "guest_diet_dropdown"
                )
                Text("RSVP Status", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    RsvpStatus.entries.forEach { st ->
                        LogisticsMiniChip(label = st.label, selected = rsvp == st, onClick = { rsvp = st })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("VIP", style = EventDeskTypography.labelLarge, color = tokens.goldText)
                        Switch(checked = isVip, onCheckedChange = { isVip = it })
                    }
                    Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Outstation", style = EventDeskTypography.labelLarge, color = tokens.textPrimary)
                        Switch(checked = isOutstation, onCheckedChange = { isOutstation = it })
                    }
                }
                OutlinedTextField(value = trainFlight, onValueChange = { trainFlight = it }, label = { Text("Train / Flight No.") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = specialNote, onValueChange = { specialNote = it }, label = { Text("Special Note (Wheelchair, Infant, Jain)") }, modifier = Modifier.fillMaxWidth())
            }
            Spacer(Modifier.height(12.dp))
            GoldPrimaryButton(
                text = "Save Guest",
                enabled = name.isNotBlank(),
                onClick = {
                    onSave(
                        GuestEntity(
                            id = existing?.id ?: "",
                            workspaceId = existing?.workspaceId ?: SeedData.OWNER_WORKSPACE_ID,
                            ownerBusinessId = existing?.ownerBusinessId ?: SeedData.OWNER_BUSINESS_ID,
                            updatedAt = System.currentTimeMillis(), updatedBy = "",
                            syncStatus = SyncStatus.PENDING.name, isDeleted = false,
                            eventId = eventId, guestName = name.trim(), phone = phone.trim(),
                            groupOrFamilyName = family.trim(), sideTag = sideTag.name,
                            isVip = isVip, isOutstation = isOutstation, dietTag = dietTag.name,
                            specialNote = specialNote.trim(),
                            arrivalDateTime = existing?.arrivalDateTime ?: (System.currentTimeMillis() + 3 * 3600_000L),
                            departureDateTime = existing?.departureDateTime,
                            trainOrFlightNo = trainFlight.trim(), rsvpStatus = rsvp.name
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun LodgingPropertyEditorDialog(
    eventId: String,
    existing: LodgingPropertyEntity?,
    isOwner: Boolean,
    onSave: (LodgingPropertyEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = EventDeskTokens.current
    var name by remember { mutableStateOf(existing?.hotelName ?: "") }
    var address by remember { mutableStateOf(existing?.address ?: "") }
    var phone by remember { mutableStateOf(existing?.managerPhone ?: "") }
    var checkIn by remember { mutableStateOf(existing?.checkInRuleTime ?: "12:00 PM") }
    var checkOut by remember { mutableStateOf(existing?.checkOutRuleTime ?: "11:00 AM") }
    var roomRate by remember { mutableStateOf((existing?.defaultRoomRate ?: 3500L).toString()) }
    var mattressRate by remember { mutableStateOf((existing?.extraMattressRate ?: 800L).toString()) }

    Dialog(onDismissRequest = onDismiss) {
        GlassCard(cornerRadius = 22.dp, strong = true, contentPadding = PaddingValues(18.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(if (existing == null) "Add Hotel / Lodge" else "Edit Hotel", style = EventDeskTypography.headlineLarge, color = tokens.goldText)
                IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, contentDescription = "Close", tint = tokens.textMuted) }
            }
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Hotel / Guest House Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Address / Area") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Manager Phone") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = checkIn, onValueChange = { checkIn = it }, label = { Text("Check-In Rule") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = checkOut, onValueChange = { checkOut = it }, label = { Text("Check-Out Rule") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                if (isOwner) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = roomRate, onValueChange = { roomRate = it.filter(Char::isDigit) }, label = { Text("Room Rate ₹") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                        OutlinedTextField(value = mattressRate, onValueChange = { mattressRate = it.filter(Char::isDigit) }, label = { Text("Mattress ₹") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            GoldPrimaryButton(
                text = "Save Hotel",
                enabled = name.isNotBlank(),
                onClick = {
                    onSave(
                        LodgingPropertyEntity(
                            id = existing?.id ?: "",
                            workspaceId = existing?.workspaceId ?: SeedData.OWNER_WORKSPACE_ID,
                            ownerBusinessId = existing?.ownerBusinessId ?: SeedData.OWNER_BUSINESS_ID,
                            updatedAt = System.currentTimeMillis(), updatedBy = "",
                            syncStatus = SyncStatus.PENDING.name, isDeleted = false,
                            eventId = eventId, hotelName = name.trim(), address = address.trim(),
                            managerPhone = phone.trim(), checkInRuleTime = checkIn.trim().ifBlank { "12:00 PM" },
                            checkOutRuleTime = checkOut.trim().ifBlank { "11:00 AM" },
                            defaultRoomRate = if (isOwner) roomRate.toLongOrNull() ?: 0L else (existing?.defaultRoomRate ?: 0L),
                            extraMattressRate = if (isOwner) mattressRate.toLongOrNull() ?: 0L else (existing?.extraMattressRate ?: 0L),
                            vendorId = existing?.vendorId
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun RoomAllocationEditorDialog(
    eventId: String,
    properties: List<LodgingPropertyEntity>,
    existing: RoomAllocationEntity?,
    isOwner: Boolean,
    onSave: (RoomAllocationEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = EventDeskTokens.current
    var selectedProp by remember { mutableStateOf(properties.firstOrNull { it.id == existing?.propertyId } ?: properties.firstOrNull()) }
    var propMenu by remember { mutableStateOf(false) }
    var roomNo by remember { mutableStateOf(existing?.roomNumber ?: "") }
    var floorTag by remember {
        mutableStateOf(runCatching { FloorTag.valueOf(existing?.floorTag ?: FloorTag.GROUND_FLOOR.name) }.getOrDefault(FloorTag.GROUND_FLOOR))
    }
    var sideZone by remember { mutableStateOf(existing?.sideZone ?: "VIP Wing") }
    var guests by remember { mutableStateOf(existing?.assignedGuestNames ?: "") }
    var guestCount by remember { mutableStateOf((existing?.guestCount ?: 2).toString()) }
    var extraMattress by remember { mutableIntStateOf(existing?.extraMattressCount ?: 0) }
    var extrasCost by remember { mutableStateOf((existing?.roomServiceExtrasCost ?: 0L).toString()) }
    var latePenalty by remember { mutableStateOf((existing?.lateCheckoutPenalty ?: 0L).toString()) }
    var status by remember {
        mutableStateOf(runCatching { RoomCheckInStatus.valueOf(existing?.checkInStatus ?: RoomCheckInStatus.BOOKED.name) }.getOrDefault(RoomCheckInStatus.BOOKED))
    }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        GlassCard(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).heightIn(max = 680.dp),
            cornerRadius = 22.dp,
            strong = true,
            contentPadding = PaddingValues(18.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(if (existing == null) "Allocate Room" else "Edit Room ${existing.roomNumber}", style = EventDeskTypography.headlineLarge, color = tokens.goldText)
                IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, contentDescription = "Close", tint = tokens.textMuted) }
            }
            Column(modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                EventDeskDropdownField(
                    label = "Hotel Property",
                    selectedText = selectedProp?.hotelName ?: "Select Hotel",
                    options = properties,
                    optionLabel = { it.hotelName },
                    onSelect = { selectedProp = it },
                    testTag = "room_hotel_dropdown"
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = roomNo, onValueChange = { roomNo = it.uppercase() }, label = { Text("Room No") }, singleLine = true, modifier = Modifier.weight(0.9f))
                    OutlinedTextField(value = sideZone, onValueChange = { sideZone = it }, label = { Text("Wing / Zone") }, singleLine = true, modifier = Modifier.weight(1.1f))
                }
                EventDeskDropdownField(
                    label = "Room Floor (Elderly-Friendly)",
                    selectedText = floorTag.label,
                    options = FloorTag.entries,
                    optionLabel = { it.label },
                    onSelect = { floorTag = it },
                    testTag = "room_floor_dropdown"
                )
                OutlinedTextField(value = guests, onValueChange = { guests = it }, label = { Text("Assigned Guest Names") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = guestCount, onValueChange = { guestCount = it.filter(Char::isDigit) }, label = { Text("Guests") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = extraMattress.toString(), onValueChange = { extraMattress = it.filter(Char::isDigit).toIntOrNull() ?: 0 }, label = { Text("Extra Mattress") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                }
                if (isOwner) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = extrasCost, onValueChange = { extrasCost = it.filter(Char::isDigit) }, label = { Text("Extras ₹") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                        OutlinedTextField(value = latePenalty, onValueChange = { latePenalty = it.filter(Char::isDigit) }, label = { Text("Late Penalty ₹") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    RoomCheckInStatus.entries.forEach { st ->
                        LogisticsMiniChip(label = st.label, selected = status == st, onClick = { status = st })
                    }
                }
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") }, modifier = Modifier.fillMaxWidth())
            }
            Spacer(Modifier.height(12.dp))
            GoldPrimaryButton(
                text = "Save Room",
                enabled = selectedProp != null && roomNo.isNotBlank(),
                onClick = {
                    val prop = selectedProp ?: return@GoldPrimaryButton
                    onSave(
                        RoomAllocationEntity(
                            id = existing?.id ?: "",
                            workspaceId = existing?.workspaceId ?: SeedData.OWNER_WORKSPACE_ID,
                            ownerBusinessId = existing?.ownerBusinessId ?: SeedData.OWNER_BUSINESS_ID,
                            updatedAt = System.currentTimeMillis(), updatedBy = "",
                            syncStatus = SyncStatus.PENDING.name, isDeleted = false,
                            eventId = eventId, propertyId = prop.id, roomNumber = roomNo.trim(),
                            floorTag = floorTag.name, sideZone = sideZone.trim(),
                            assignedGuestNames = guests.trim(), guestCount = guestCount.toIntOrNull() ?: 1,
                            extraMattressCount = extraMattress,
                            roomServiceExtrasCost = if (isOwner) extrasCost.toLongOrNull() ?: 0L else (existing?.roomServiceExtrasCost ?: 0L),
                            lateCheckoutPenalty = if (isOwner) latePenalty.toLongOrNull() ?: 0L else (existing?.lateCheckoutPenalty ?: 0L),
                            checkInStatus = status.name, notes = notes.trim()
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun VehicleEditorDialog(
    eventId: String,
    existing: VehicleBookingEntity?,
    isOwner: Boolean,
    onSave: (VehicleBookingEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = EventDeskTokens.current
    var type by remember {
        mutableStateOf(runCatching { VehicleType.valueOf(existing?.vehicleType ?: VehicleType.SUV.name) }.getOrDefault(VehicleType.SUV))
    }
    var number by remember { mutableStateOf(existing?.vehicleNumber ?: "") }
    var driverName by remember { mutableStateOf(existing?.driverName ?: "") }
    var driverPhone by remember { mutableStateOf(existing?.driverPhone ?: "") }
    var baseFare by remember { mutableStateOf((existing?.baseFare ?: 0L).toString()) }
    var extraKm by remember { mutableStateOf((existing?.extraKmOrHrCharge ?: 0L).toString()) }
    var bhatta by remember { mutableStateOf((existing?.driverBhattaFood ?: 0L).toString()) }
    var nightHalt by remember { mutableStateOf((existing?.nightHaltCharge ?: 0L).toString()) }
    var toll by remember { mutableStateOf((existing?.tollParkingCharge ?: 0L).toString()) }
    var decorNote by remember { mutableStateOf(existing?.floralDecorTimingNote ?: "") }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        GlassCard(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).heightIn(max = 680.dp),
            cornerRadius = 22.dp,
            strong = true,
            contentPadding = PaddingValues(18.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(if (existing == null) "Book Vehicle" else "Edit Vehicle & Expenses", style = EventDeskTypography.headlineLarge, color = tokens.goldText)
                IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, contentDescription = "Close", tint = tokens.textMuted) }
            }
            Column(modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                EventDeskDropdownField(
                    label = "Vehicle Type",
                    selectedText = type.label,
                    options = VehicleType.entries,
                    optionLabel = { it.label },
                    onSelect = { type = it },
                    testTag = "vehicle_type_dropdown"
                )
                OutlinedTextField(value = number, onValueChange = { number = it.uppercase() }, label = { Text("Vehicle Number") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = driverName, onValueChange = { driverName = it }, label = { Text("Driver Name") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = driverPhone, onValueChange = { driverPhone = it }, label = { Text("Driver Phone") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.weight(1f))
                }
                if (isOwner) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = baseFare, onValueChange = { baseFare = it.filter(Char::isDigit) }, label = { Text("Base Fare ₹") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                        OutlinedTextField(value = extraKm, onValueChange = { extraKm = it.filter(Char::isDigit) }, label = { Text("Extra Km/Hr ₹") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = bhatta, onValueChange = { bhatta = it.filter(Char::isDigit) }, label = { Text("Bhatta ₹") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                        OutlinedTextField(value = nightHalt, onValueChange = { nightHalt = it.filter(Char::isDigit) }, label = { Text("Night Halt ₹") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                        OutlinedTextField(value = toll, onValueChange = { toll = it.filter(Char::isDigit) }, label = { Text("Toll/Park ₹") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    }
                }
                OutlinedTextField(value = decorNote, onValueChange = { decorNote = it }, label = { Text("Floral Decor / Special Timing Note") }, modifier = Modifier.fillMaxWidth())
            }
            Spacer(Modifier.height(12.dp))
            GoldPrimaryButton(
                text = "Save Vehicle",
                enabled = number.isNotBlank() && driverName.isNotBlank(),
                onClick = {
                    onSave(
                        VehicleBookingEntity(
                            id = existing?.id ?: "",
                            workspaceId = existing?.workspaceId ?: SeedData.OWNER_WORKSPACE_ID,
                            ownerBusinessId = existing?.ownerBusinessId ?: SeedData.OWNER_BUSINESS_ID,
                            updatedAt = System.currentTimeMillis(), updatedBy = "",
                            syncStatus = SyncStatus.PENDING.name, isDeleted = false,
                            eventId = eventId, vehicleType = type.name,
                            vehicleNumber = number.trim(), driverName = driverName.trim(), driverPhone = driverPhone.trim(),
                            vendorId = existing?.vendorId,
                            baseFare = if (isOwner) baseFare.toLongOrNull() ?: 0L else (existing?.baseFare ?: 0L),
                            extraKmOrHrCharge = if (isOwner) extraKm.toLongOrNull() ?: 0L else (existing?.extraKmOrHrCharge ?: 0L),
                            driverBhattaFood = if (isOwner) bhatta.toLongOrNull() ?: 0L else (existing?.driverBhattaFood ?: 0L),
                            nightHaltCharge = if (isOwner) nightHalt.toLongOrNull() ?: 0L else (existing?.nightHaltCharge ?: 0L),
                            tollParkingCharge = if (isOwner) toll.toLongOrNull() ?: 0L else (existing?.tollParkingCharge ?: 0L),
                            floralDecorTimingNote = decorNote.trim()
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun TripEditorDialog(
    eventId: String,
    vehicles: List<VehicleBookingEntity>,
    existing: TripScheduleEntity?,
    onSave: (TripScheduleEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = EventDeskTokens.current
    var selectedVehicle by remember { mutableStateOf(vehicles.firstOrNull { it.id == existing?.vehicleId } ?: vehicles.firstOrNull()) }
    var vehMenu by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf(existing?.tripTitle ?: "") }
    var guests by remember { mutableStateOf(existing?.guestNames ?: "") }
    var pickup by remember { mutableStateOf(existing?.pickupLocation ?: "") }
    var drop by remember { mutableStateOf(existing?.dropLocation ?: "") }
    var hoursFromNow by remember { mutableStateOf("2") }
    var status by remember {
        mutableStateOf(runCatching { TripStatus.valueOf(existing?.status ?: TripStatus.SCHEDULED.name) }.getOrDefault(TripStatus.SCHEDULED))
    }

    Dialog(onDismissRequest = onDismiss) {
        GlassCard(cornerRadius = 22.dp, strong = true, contentPadding = PaddingValues(18.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(if (existing == null) "Schedule Trip" else "Edit Trip", style = EventDeskTypography.headlineLarge, color = tokens.goldText)
                IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, contentDescription = "Close", tint = tokens.textMuted) }
            }
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Trip Title") }, placeholder = { Text("Station Pickup - Uncle Family") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                EventDeskDropdownField(
                    label = "Assigned Vehicle",
                    selectedText = selectedVehicle?.let { "${it.vehicleNumber} • ${it.driverName}" } ?: "Select Vehicle",
                    options = vehicles,
                    optionLabel = { "${it.vehicleNumber} (${it.driverName})" },
                    onSelect = { selectedVehicle = it },
                    testTag = "trip_vehicle_dropdown"
                )
                OutlinedTextField(value = guests, onValueChange = { guests = it }, label = { Text("Guests") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = pickup, onValueChange = { pickup = it }, label = { Text("Pickup Location") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = drop, onValueChange = { drop = it }, label = { Text("Drop Location") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                if (existing == null) {
                    OutlinedTextField(value = hoursFromNow, onValueChange = { hoursFromNow = it.filter(Char::isDigit) }, label = { Text("Pickup In (Hours)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TripStatus.entries.forEach { st ->
                        LogisticsMiniChip(label = st.label, selected = status == st, onClick = { status = st })
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            GoldPrimaryButton(
                text = "Save Trip",
                enabled = title.isNotBlank() && selectedVehicle != null,
                onClick = {
                    val v = selectedVehicle ?: return@GoldPrimaryButton
                    val sched = existing?.scheduledTime ?: (System.currentTimeMillis() + (hoursFromNow.toLongOrNull() ?: 2L) * 3600_000L)
                    onSave(
                        TripScheduleEntity(
                            id = existing?.id ?: "",
                            workspaceId = existing?.workspaceId ?: SeedData.OWNER_WORKSPACE_ID,
                            ownerBusinessId = existing?.ownerBusinessId ?: SeedData.OWNER_BUSINESS_ID,
                            updatedAt = System.currentTimeMillis(), updatedBy = "",
                            syncStatus = SyncStatus.PENDING.name, isDeleted = false,
                            eventId = eventId, vehicleId = v.id, tripTitle = title.trim(),
                            guestNames = guests.trim(), pickupLocation = pickup.trim(),
                            dropLocation = drop.trim(), scheduledTime = sched,
                            actualDepartureTime = existing?.actualDepartureTime,
                            actualArrivalTime = existing?.actualArrivalTime,
                            status = status.name
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
