package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.Factory
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.example.ui.theme.MonoFontFamily

@Composable
fun FactoryOnboardingScreen(
    defaultDisplayName: String,
    isBusy: Boolean,
    onCreateFactory: (name: String, location: String, displayName: String, designation: String) -> Unit,
    onJoinFactory: (code: String, displayName: String, designation: String) -> Unit,
    onSignOut: () -> Unit,
) {
    var createMode by remember { mutableStateOf(true) }
    var displayName by remember(defaultDisplayName) { mutableStateOf(defaultDisplayName) }
    var designation by remember { mutableStateOf("मुख्य इलेक्ट्रिशन") }
    var factoryName by remember { mutableStateOf("") }
    var plantLocation by remember { mutableStateOf("") }
    var joinCode by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 540.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondary,
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ElectricBolt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondary,
                            modifier = Modifier
                                .padding(8.dp)
                                .size(22.dp),
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "तुमची फॅक्टरी टीम जोडा",
                            style = MaterialTheme.typography.headlineSmall,
                        )
                        Text(
                            text = "नवीन प्लॅन्ट सुरू करा किंवा सहकाऱ्याचा कोड वापरा",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                IconButton(
                    onClick = onSignOut,
                    modifier = Modifier.testTag("onboarding_signout_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = "साइन आउट",
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilterChip(
                    selected = createMode,
                    onClick = {
                        createMode = true
                        designation = "मुख्य इलेक्ट्रिशन"
                    },
                    label = { Text("नवीन फॅक्टरी सुरू करा") },
                    leadingIcon = {
                        Icon(Icons.Filled.Factory, contentDescription = null, modifier = Modifier.size(18.dp))
                    },
                    modifier = Modifier.testTag("mode_create_factory_chip"),
                )
                FilterChip(
                    selected = !createMode,
                    onClick = {
                        createMode = false
                        designation = "मेंटेनन्स सहकारी"
                    },
                    label = { Text("कोडने सामील व्हा") },
                    leadingIcon = {
                        Icon(Icons.Filled.GroupAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    },
                    modifier = Modifier.testTag("mode_join_factory_chip"),
                )
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text(
                        text = if (createMode) "मुख्य इलेक्ट्रिशनसाठी नवीन सेटअप" else "सहकारी म्हणून टीममध्ये सामील व्हा",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = if (createMode) {
                            "फॅक्टरी तयार होताच तुम्हाला ६ अक्षरांचा जॉईन कोड मिळेल. तो तुमच्या सहकाऱ्यांना पाठवा म्हणजे सर्वजण एकाच सिस्टीमवर काम करतील."
                        } else {
                            "तुमच्या मुख्य इलेक्ट्रिशनने दिलेला ६ अक्षरांचा जॉईन कोड खाली टाका."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it },
                        label = { Text("तुमचे नाव") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_name_input"),
                    )

                    OutlinedTextField(
                        value = designation,
                        onValueChange = { designation = it },
                        label = { Text("पद / भूमिका (उदा. मुख्य इलेक्ट्रिशन, शिफ्ट ऑपरेटर)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    if (createMode) {
                        OutlinedTextField(
                            value = factoryName,
                            onValueChange = { factoryName = it },
                            label = { Text("फॅक्टरी / प्लॅन्टचे नाव *") },
                            placeholder = { Text("उदा. युनिट १ - मुख्य प्लॅन्ट") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("factory_name_input"),
                        )
                        OutlinedTextField(
                            value = plantLocation,
                            onValueChange = { plantLocation = it },
                            label = { Text("ठिकाण / MIDC (पर्यायी)") },
                            placeholder = { Text("उदा. पुणे / चाकण / औरंगाबाद") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(4.dp))
                        Button(
                            onClick = {
                                onCreateFactory(factoryName, plantLocation, displayName, designation)
                            },
                            enabled = !isBusy && factoryName.trim().length >= 2 && displayName.isNotBlank(),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("create_factory_submit_button"),
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp,
                                )
                            } else {
                                Text("फॅक्टरी तयार करा", fontWeight = FontWeight.Bold)
                            }
                        }
                    } else {
                        OutlinedTextField(
                            value = joinCode,
                            onValueChange = { input ->
                                joinCode = input.uppercase().filter { it.isLetterOrDigit() }.take(6)
                            },
                            label = { Text("६ अक्षरांचा जॉईन कोड *") },
                            placeholder = { Text("उदा. ET4K9M") },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFontFamily),
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("join_code_input"),
                        )
                        Spacer(Modifier.height(4.dp))
                        Button(
                            onClick = {
                                onJoinFactory(joinCode, displayName, designation)
                            },
                            enabled = !isBusy && joinCode.length == 6 && displayName.isNotBlank(),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("join_factory_submit_button"),
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp,
                                )
                            } else {
                                Text("टीममध्ये सामील व्हा", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}
