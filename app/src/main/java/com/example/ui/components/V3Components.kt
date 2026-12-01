package com.example.ui.components

import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.AppLang

/**
 * v3.0: Contacts se naam + number chunne ka helper.
 * PickContact contract system picker kholta hai — iske liye READ_CONTACTS
 * permission ki sakht zaroorat nahi padti aur user mana kare / picker band
 * kare to manual entry pehle ki tarah hi chalti rehti hai (graceful).
 * Lautata hai ek launcher function; click par picker khulega.
 */
@Composable
fun rememberContactPicker(
    onPicked: (name: String, phone: String) -> Unit
): () -> Unit {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickContact()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            var pickedName = ""
            var pickedPhone = ""
            context.contentResolver.query(
                uri,
                arrayOf(ContactsContract.Contacts._ID, ContactsContract.Contacts.DISPLAY_NAME),
                null, null, null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val id = cursor.getString(0) ?: ""
                    pickedName = cursor.getString(1) ?: ""
                    if (id.isNotBlank()) {
                        context.contentResolver.query(
                            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                            arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER),
                            ContactsContract.CommonDataKinds.Phone.CONTACT_ID + " = ?",
                            arrayOf(id),
                            null
                        )?.use { phoneCursor ->
                            if (phoneCursor.moveToFirst()) {
                                pickedPhone = phoneCursor.getString(0) ?: ""
                            }
                        }
                    }
                }
            }
            if (pickedName.isNotBlank() || pickedPhone.isNotBlank()) {
                onPicked(pickedName, pickedPhone.filter { it.isDigit() || it == '+' })
            }
        }
    }
    return { runCatching { launcher.launch(null) } }
}

/**
 * v3.0: Save ke baad bada saaf confirmation popup — competitor jaisa,
 * par apne shabdon me ("Save ho gaya" + naam + code/ID jab ho).
 */
@Composable
fun SaveSuccessDialog(
    title: String,
    name: String,
    code: String? = null,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(48.dp)
            )
        },
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                if (!code.isNullOrBlank()) {
                    Text(
                        text = code,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = AppLang.s(
                        "Hisaab surakshit save ho gaya hai।",
                        "Saved safely."
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text(AppLang.s("ठीक है", "OK"))
            }
        }
    )
}

/**
 * v3.0: Pehli baar ke user ke liye 3-step onboarding.
 * Step 1: Swagat. Step 2: Dairy ka naam + apna naam.
 * Step 3: "Aap kaun hain?" — Collection / Local Sale / Dono.
 * Sab kuch AppLang (SharedPreferences) me save hota hai — koi naya
 * Firestore collection nahi. Skip bhi ho sakta hai.
 */
@Composable
fun OnboardingDialog(
    onFinish: (dairyName: String, ownerName: String, dairyType: String) -> Unit,
    onSkip: () -> Unit
) {
    var step by remember { mutableStateOf(1) }
    var dairyName by remember { mutableStateOf("") }
    var ownerName by remember { mutableStateOf("") }
    var dairyType by remember { mutableStateOf("BOTH") }

    AlertDialog(
        onDismissRequest = onSkip,
        title = {
            Text(
                text = when (step) {
                    1 -> AppLang.s("🥛 Milk Diary me swagat hai!", "🥛 Welcome to Milk Diary!")
                    2 -> AppLang.s("Apni dairy ki jaankari", "Your dairy details")
                    else -> AppLang.s("Aap kaun hain?", "What do you do?")
                },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when (step) {
                    1 -> {
                        Text(
                            text = AppLang.s(
                                "Doodh ka poora hisaab — collection, graahak khaata, " +
                                    "10-din ka hisaab — ab ek hi app me, bina copy-kitaab ke। " +
                                    "Bas 2 chhote step aur, phir kaam shuru।",
                                "Your complete milk accounts — collection, customer " +
                                    "ledger, 10-day settlements — in one app, no notebooks. " +
                                    "Just 2 quick steps to begin."
                            ),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = AppLang.s(
                                "आपका विश्वास ही हमारी पहचान है",
                                "Your trust is our identity"
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    2 -> {
                        OutlinedTextField(
                            value = dairyName,
                            onValueChange = { dairyName = it },
                            label = {
                                Text(AppLang.s("Dairy ka naam *", "Dairy name *"))
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = ownerName,
                            onValueChange = { ownerName = it },
                            label = {
                                Text(AppLang.s("Aapka naam (chaaho to)", "Your name (optional)"))
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = AppLang.s(
                                "Dairy ka naam hisaab sheet par chhapega।",
                                "The dairy name prints on the hisaab sheet."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    else -> {
                        val options = listOf(
                            "COLLECTION" to AppLang.s(
                                "Collection Center — suppliers se doodh leta hoon",
                                "Collection Center — I collect milk from suppliers"
                            ),
                            "LOCAL_SALE" to AppLang.s(
                                "Local Sale — graahkon ko doodh bechta hoon",
                                "Local Sale — I sell milk to customers"
                            ),
                            "BOTH" to AppLang.s(
                                "Dono — leta bhi hoon, bechta bhi hoon",
                                "Both — I collect and sell"
                            )
                        )
                        options.forEach { (value, label) ->
                            FilterChip(
                                selected = dairyType == value,
                                onClick = { dairyType = value },
                                label = { Text(label) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = AppLang.s(
                                "Ye sirf shuruaat ke liye hai — saare features sabke liye khule rahenge।",
                                "This only personalises the start — every feature stays open for everyone."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$step / 3",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        step < 3 -> step += 1
                        else -> onFinish(dairyName.trim(), ownerName.trim(), dairyType)
                    }
                },
                enabled = step != 2 || dairyName.isNotBlank()
            ) {
                Text(
                    when (step) {
                        1 -> AppLang.s("Shuru karein", "Get started")
                        2 -> AppLang.s("Aage", "Next")
                        else -> AppLang.s("Ho gaya — kaam shuru!", "Done — start working!")
                    }
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onSkip) {
                Text(AppLang.s("Baad me (Skip)", "Skip"))
            }
        }
    )
}
