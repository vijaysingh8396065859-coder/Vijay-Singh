package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.AppLang

/**
 * v3.1: Milk Diary Pro — Membership screen (sirf jaankari).
 * Koi billing/payment code nahi hai; payment Play Store launch par
 * Google Play Billing se active hoga. Tab tak poora app sabke liye free hai.
 * Rate Vijay ke final hain: ₹149/mahina, ₹1,499/saal, 1 mahina FREE trial.
 */
@Composable
fun MembershipScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "mem_header") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 8.dp)
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = AppLang.s("वापस", "Back")
                    )
                }
                Text(
                    text = "⭐ Milk Diary Pro",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        item(key = "mem_trial") {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primary
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WorkspacePremium,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(40.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = AppLang.s(
                                "1 Mahina FREE Trial",
                                "1 Month FREE Trial"
                            ),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = AppLang.s(
                                "Pro ke saare fayde pehle ek mahina bilkul muft me aazmao",
                                "Try every Pro benefit free for the first month"
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.92f)
                        )
                    }
                }
            }
        }

        item(key = "mem_plans_title") {
            Text(
                text = AppLang.s("Apna plan chuno", "Choose your plan"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        item(key = "mem_plans") {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PlanCard(
                    price = "₹149",
                    period = AppLang.s("/ mahina", "/ month"),
                    note = AppLang.s(
                        "Har mahine ka chhota kharcha",
                        "A small monthly cost"
                    ),
                    highlighted = false,
                    badge = null,
                    modifier = Modifier.weight(1f)
                )
                PlanCard(
                    price = "₹1,499",
                    period = AppLang.s("/ saal", "/ year"),
                    note = AppLang.s(
                        "Mahina ke hisaab se sirf ₹125 — 2 mahine bilkul bachat",
                        "Just ₹125 per month — 2 months saved"
                    ),
                    highlighted = true,
                    badge = AppLang.s("Sabse Bachat", "Best Saving"),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item(key = "mem_features_title") {
            Text(
                text = AppLang.s("Pro me kya-kya milega", "What Pro includes"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        item(key = "mem_features") {
            Card(
                shape = RoundedCornerShape(20.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ProFeatureRow(
                        AppLang.s(
                            "Bina limit suppliers aur graahak jodo",
                            "Unlimited suppliers and customers"
                        )
                    )
                    ProFeatureRow(
                        AppLang.s(
                            "PDF bill — print aur share ke liye taiyaar",
                            "PDF bills — ready to print and share"
                        )
                    )
                    ProFeatureRow(
                        AppLang.s(
                            "Hisaab sheet WhatsApp par ek tap me",
                            "Hisaab sheet on WhatsApp in one tap"
                        )
                    )
                    ProFeatureRow(
                        AppLang.s(
                            "Staff / helper login — kaam baant kar karo",
                            "Staff / helper login — share the work"
                        )
                    )
                    ProFeatureRow(
                        AppLang.s(
                            "Dusre products — dahi, ghee ka hisaab bhi",
                            "More products — curd, ghee accounts too"
                        )
                    )
                    ProFeatureRow(
                        AppLang.s(
                            "Rate chart import jaise aage ke naye features sabse pehle",
                            "New features like rate chart import, first"
                        )
                    )
                }
            }
        }

        item(key = "mem_note") {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = AppLang.s(
                            "Payment Play Store launch par active hoga — abhi app " +
                                "sabke liye poora free hai। Launch par ye button " +
                                "chalega aur Pro yahin se turant shuru ho jayega।",
                            "Payment will activate at the Play Store launch — " +
                                "right now the full app is free for everyone. " +
                                "At launch this button will work and Pro will " +
                                "start right here."
                        ),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Button(
                        onClick = { },
                        enabled = false,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(AppLang.s("Pro Lein — jald aa raha hai", "Get Pro — coming soon"))
                    }
                }
            }
        }
    }
}

@Composable
private fun PlanCard(
    price: String,
    period: String,
    note: String,
    highlighted: Boolean,
    badge: String?,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (highlighted) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        border = if (highlighted) {
            BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
        } else {
            null
        },
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (badge != null) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primary
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = price,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (highlighted) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                )
                Text(
                    text = period,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }
            Text(
                text = note,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ProFeatureRow(text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f)
        )
        Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
        ) {
            Text(
                text = "PRO",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
            )
        }
    }
}
