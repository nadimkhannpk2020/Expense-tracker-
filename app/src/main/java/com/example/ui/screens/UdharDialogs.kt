package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.data.local.UdharContactEntity
import com.example.data.local.UdharTransactionEntity
import com.example.data.model.CurrencyOption
import com.example.data.model.PaymentMethod
import com.example.data.model.UdharTransactionType
import com.example.ui.components.RupeeFlowDatePickerDialog
import com.example.ui.theme.RupeeFlowThemeTokens
import com.example.util.DateUtils

internal fun extractContactNameAndPhone(context: Context, uri: Uri): Pair<String, String>? {
    val projection = arrayOf(
        ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
        ContactsContract.CommonDataKinds.Phone.NUMBER
    )
    return runCatching {
        context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                val name = if (nameIdx >= 0) cursor.getString(nameIdx).orEmpty().trim() else ""
                val phone = if (numIdx >= 0) cursor.getString(numIdx).orEmpty().trim() else ""
                name to phone
            } else null
        }
    }.getOrNull()
}

private enum class FriendTxIntent(
    val label: String,
    val accountingType: UdharTransactionType,
    val defaultNote: String
) {
    YOU_GAVE("You Gave Money", UdharTransactionType.LENT, ""),
    YOU_RECEIVED("You Received Money", UdharTransactionType.PAYMENT_RECEIVED, ""),
    FRIEND_GAVE("Friend Gave Money", UdharTransactionType.BORROWED, ""),
    YOU_PAID_BEHALF("Paid on Friend's Behalf", UdharTransactionType.LENT, "Paid on behalf of friend"),
    FRIEND_PAID_BEHALF("Friend Paid for You", UdharTransactionType.BORROWED, "Friend paid on my behalf"),
    YOU_PAID_BACK("You Paid Back", UdharTransactionType.PAYMENT_GIVEN, "")
}

@Composable
fun UdharContactEditorDialog(
    existing: UdharContactEntity?,
    onSave: (UdharContactEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val tokens = RupeeFlowThemeTokens.colors
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var phone by remember { mutableStateOf(existing?.phoneNumber ?: "") }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var photoUri by remember { mutableStateOf(existing?.photoUri ?: "") }
    var permissionMessage by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) photoUri = uri.toString()
    }

    val contactPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri = result.data?.data ?: return@rememberLauncherForActivityResult
            val parsed = extractContactNameAndPhone(context, uri)
            if (parsed != null) {
                if (parsed.first.isNotBlank()) name = parsed.first
                if (parsed.second.isNotBlank()) phone = parsed.second
                permissionMessage = null
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionMessage = null
            val intent = Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI)
            contactPickerLauncher.launch(intent)
        } else {
            permissionMessage = "Contacts permission denied. You can still enter name and mobile manually."
        }
    }

    fun launchPhoneContacts() {
        val hasPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) {
            val intent = Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI)
            contactPickerLauncher.launch(intent)
        } else {
            permissionLauncher.launch(Manifest.permission.READ_CONTACTS)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add Friend" else "Edit Friend") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Optional Profile Photo Picker
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(tokens.accentSoft)
                            .clickable {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (photoUri.isNotBlank()) {
                            AsyncImage(
                                model = photoUri,
                                contentDescription = "Friend profile photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(56.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        OutlinedButton(
                            onClick = {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (photoUri.isBlank()) "Profile Photo" else "Change Photo")
                        }
                        if (photoUri.isNotBlank()) {
                            TextButton(onClick = { photoUri = "" }) { Text("Remove Photo") }
                        }
                    }
                }

                if (existing == null) {
                    OutlinedButton(
                        onClick = { launchPhoneContacts() },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("import_phone_contact_button")
                    ) {
                        Icon(Icons.Filled.Contacts, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Import from Phone Contacts")
                    }
                    permissionMessage?.let { msg ->
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Friend Name *") },
                    placeholder = { Text("e.g., Aarav, Priya, Rohan") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("udhar_contact_name_input")
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Mobile Number (Optional)") },
                    placeholder = { Text("+91 98765 43210") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("udhar_contact_phone_input")
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.isNotEmpty()) {
                        onSave(
                            existing?.copy(
                                name = trimmed,
                                phoneNumber = phone.trim(),
                                notes = notes.trim(),
                                photoUri = photoUri
                            ) ?: UdharContactEntity(
                                name = trimmed,
                                phoneNumber = phone.trim(),
                                notes = notes.trim(),
                                photoUri = photoUri
                            )
                        )
                    }
                },
                enabled = name.trim().isNotEmpty(),
                modifier = Modifier.testTag("save_udhar_contact_button")
            ) {
                Text("Save Friend")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun UdharTransactionEditorDialog(
    initialType: UdharTransactionType,
    contacts: List<UdharContactEntity>,
    lockedContactId: Long? = null,
    existing: UdharTransactionEntity? = null,
    currency: CurrencyOption,
    datePattern: String,
    onCreateContactInline: (UdharContactEntity, (Long) -> Unit) -> Unit,
    onSave: (UdharTransactionEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = RupeeFlowThemeTokens.colors
    var selectedIntent by remember {
        val initial = existing?.let { e ->
            when (e.type) {
                UdharTransactionType.LENT.name ->
                    if (e.notes.contains("behalf", ignoreCase = true)) FriendTxIntent.YOU_PAID_BEHALF else FriendTxIntent.YOU_GAVE
                UdharTransactionType.PAYMENT_RECEIVED.name -> FriendTxIntent.YOU_RECEIVED
                UdharTransactionType.BORROWED.name ->
                    if (e.notes.contains("behalf", ignoreCase = true)) FriendTxIntent.FRIEND_PAID_BEHALF else FriendTxIntent.FRIEND_GAVE
                UdharTransactionType.PAYMENT_GIVEN.name -> FriendTxIntent.YOU_PAID_BACK
                else -> FriendTxIntent.YOU_GAVE
            }
        } ?: when (initialType) {
            UdharTransactionType.LENT -> FriendTxIntent.YOU_GAVE
            UdharTransactionType.PAYMENT_RECEIVED -> FriendTxIntent.YOU_RECEIVED
            UdharTransactionType.BORROWED -> FriendTxIntent.FRIEND_GAVE
            UdharTransactionType.PAYMENT_GIVEN -> FriendTxIntent.YOU_PAID_BACK
        }
        mutableStateOf(initial)
    }

    var selectedContactId by remember {
        mutableStateOf(existing?.contactId ?: lockedContactId ?: contacts.firstOrNull()?.id)
    }
    var amountText by remember {
        mutableStateOf(
            existing?.amount?.let {
                if (it % 1.0 == 0.0) it.toLong().toString() else it.toString()
            } ?: ""
        )
    }
    var dateMillis by remember { mutableLongStateOf(existing?.dateMillis ?: System.currentTimeMillis()) }
    var paymentMethod by remember {
        mutableStateOf(
            existing?.let { e -> PaymentMethod.entries.firstOrNull { it.name == e.paymentMethod } }
                ?: PaymentMethod.UPI
        )
    }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var showDatePicker by remember { mutableStateOf(false) }
    var showInlineNewContact by remember { mutableStateOf(false) }

    val amountVal = amountText.toDoubleOrNull() ?: 0.0
    val canSave = amountVal > 0.0 && selectedContactId != null

    val titleText = if (existing != null) "Edit Len-Den Entry" else "Add Len-Den Transaction"

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(titleText, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Transaction Type", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(FriendTxIntent.entries) { intent ->
                        FilterChip(
                            selected = selectedIntent == intent,
                            onClick = {
                                selectedIntent = intent
                                if (notes.isBlank() && intent.defaultNote.isNotBlank()) {
                                    notes = intent.defaultNote
                                }
                            },
                            label = { Text(intent.label) }
                        )
                    }
                }

                if (lockedContactId == null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Friend / Person", style = MaterialTheme.typography.labelMedium)
                        TextButton(onClick = { showInlineNewContact = true }) {
                            Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("New Friend")
                        }
                    }

                    if (contacts.isEmpty()) {
                        OutlinedButton(
                            onClick = { showInlineNewContact = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Add Friend First")
                        }
                    } else {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(contacts, key = { it.id }) { c ->
                                FilterChip(
                                    selected = selectedContactId == c.id,
                                    onClick = { selectedContactId = c.id },
                                    label = { Text(c.name) }
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { raw ->
                        val filtered = raw.filter { it.isDigit() || it == '.' }
                        if (filtered.count { it == '.' } <= 1) amountText = filtered
                    },
                    label = { Text("Amount (${currency.symbol}) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("udhar_amount_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(100, 500, 1000, 2000).forEach { delta ->
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    val cur = amountText.toDoubleOrNull() ?: 0.0
                                    val next = cur + delta
                                    amountText = if (next % 1.0 == 0.0) next.toLong().toString() else next.toString()
                                },
                            shape = RoundedCornerShape(10.dp),
                            color = tokens.pill
                        ) {
                            Text(
                                text = "+${currency.symbol}$delta",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                modifier = Modifier.padding(vertical = 7.dp, horizontal = 4.dp)
                            )
                        }
                    }
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showDatePicker = true },
                    shape = RoundedCornerShape(12.dp),
                    color = tokens.pill
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Date", style = MaterialTheme.typography.bodySmall)
                        Text(
                            text = DateUtils.formatDate(dateMillis, datePattern),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Text("Payment Mode", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(PaymentMethod.standardOptions) { pm ->
                        FilterChip(
                            selected = paymentMethod == pm,
                            onClick = { paymentMethod = pm },
                            label = { Text(pm.shortLabel) }
                        )
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes / Reason (Optional)") },
                    placeholder = { Text("e.g., Dinner split, Cash loan, Partial return") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cId = selectedContactId
                    if (cId != null && amountVal > 0.0) {
                        val finalNotes = notes.trim().ifBlank { selectedIntent.defaultNote }
                        onSave(
                            existing?.copy(
                                contactId = cId,
                                type = selectedIntent.accountingType.name,
                                amount = amountVal,
                                dateMillis = dateMillis,
                                paymentMethod = paymentMethod.name,
                                notes = finalNotes
                            ) ?: UdharTransactionEntity(
                                contactId = cId,
                                type = selectedIntent.accountingType.name,
                                amount = amountVal,
                                dateMillis = dateMillis,
                                paymentMethod = paymentMethod.name,
                                notes = finalNotes
                            )
                        )
                    }
                },
                enabled = canSave,
                modifier = Modifier.testTag("save_udhar_tx_button")
            ) {
                Text(if (existing == null) "Save Entry" else "Update Entry")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )

    if (showDatePicker) {
        RupeeFlowDatePickerDialog(
            initialMillis = dateMillis,
            onDateSelected = {
                dateMillis = it
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false }
        )
    }

    if (showInlineNewContact) {
        UdharContactEditorDialog(
            existing = null,
            onSave = { newContact ->
                onCreateContactInline(newContact) { newId ->
                    selectedContactId = newId
                }
                showInlineNewContact = false
            },
            onDismiss = { showInlineNewContact = false }
        )
    }
}
