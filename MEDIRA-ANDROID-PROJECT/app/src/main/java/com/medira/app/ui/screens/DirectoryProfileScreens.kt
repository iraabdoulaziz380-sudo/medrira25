package com.medira.app.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Directions
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.medira.app.ui.theme.MediraCyan
import com.medira.app.ui.theme.MediraDanger
import com.medira.app.ui.theme.MediraNavy
import com.medira.app.ui.theme.MediraTurquoise
import com.medira.app.ui.viewmodel.MediraAppViewModel

@Composable
fun FacilityLocatorScreen(vm: MediraAppViewModel, isProfessionalDirectory: Boolean) {
    val context = LocalContext.current
    val language by vm.language.collectAsState()
    val coords by vm.coordinates.collectAsState()
    val facilities by vm.nearbyFacilities.collectAsState()
    val loading by vm.locationLoading.collectAsState()
    val error by vm.locationError.collectAsState()

    var selectedCategory by remember {
        mutableStateOf(if (isProfessionalDirectory) "clinics" else "hospitals")
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            vm.detectLocationAndSearch(selectedCategory)
        } else {
            vm.setLocationError(
                if (language == "fr") {
                    "Autorisation de localisation refusée. Activez le GPS dans les paramètres du téléphone."
                } else {
                    "Location permission denied. Please enable GPS permissions in settings."
                }
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = if (isProfessionalDirectory) {
                if (language == "fr") "Annuaire Professionnels de Santé" else "Healthcare Professional Directory"
            } else {
                if (language == "fr") "GPS & Structures de Santé Proches" else "GPS & Nearby Healthcare Facilities"
            },
            style = MaterialTheme.typography.titleLarge
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                "hospitals" to if (language == "fr") "Hôpitaux" else "Hospitals",
                "clinics" to if (language == "fr") "Cliniques" else "Clinics",
                "pharmacies" to "Pharmacies",
                "all" to if (language == "fr") "Tous" else "All"
            ).forEach { (id, label) ->
                FilterChip(
                    selected = selectedCategory == id,
                    onClick = {
                        selectedCategory = id
                        coords?.let { vm.searchNearbyWithCoords(it.latitude, it.longitude, id) }
                    },
                    label = { Text(label) }
                )
            }
        }

        Card(
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        if (vm.locationManager.hasLocationPermission()) {
                            vm.detectLocationAndSearch(selectedCategory)
                        } else {
                            locationPermissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        }
                    },
                    enabled = !loading,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (loading) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                        Text(if (language == "fr") " Localisation GPS..." else " Locating...")
                    } else {
                        Icon(Icons.Outlined.MyLocation, contentDescription = null)
                        Text(if (language == "fr") " Obtenir ma position & rechercher" else " Detect GPS & Find Nearby")
                    }
                }

                coords?.let { c ->
                    Text(
                        text = if (language == "fr") {
                            "Position actuelle : ${"%.5f".format(c.latitude)}, ${"%.5f".format(c.longitude)} (${c.providerLabel}, ±${c.accuracyMeters.toInt()}m)"
                        } else {
                            "Current GPS: ${"%.5f".format(c.latitude)}, ${"%.5f".format(c.longitude)} (${c.providerLabel}, ±${c.accuracyMeters.toInt()}m)"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MediraTurquoise,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                error?.let { err ->
                    Text(err, color = MediraDanger, style = MaterialTheme.typography.bodySmall)
                    if (!vm.locationManager.isGpsEnabled()) {
                        OutlinedButton(
                            onClick = {
                                context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (language == "fr") "Activer le GPS du téléphone" else "Open GPS Settings")
                        }
                    }
                }

                OutlinedButton(
                    onClick = {
                        val query = when (selectedCategory) {
                            "pharmacies" -> "pharmacy near me"
                            "clinics" -> "clinic doctor near me"
                            "hospitals" -> "hospital emergency near me"
                            else -> "hospital clinic pharmacy near me"
                        }
                        val uri = Uri.parse("geo:${coords?.latitude ?: 0.0},${coords?.longitude ?: 0.0}?q=${Uri.encode(query)}")
                        context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (language == "fr") "Ouvrir la carte interactive (Maps)" else "Open Interactive Map")
                }
            }
        }

        facilities.forEach { place ->
            Card(
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            place.name,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = if (place.distanceKm < 1.0) "${(place.distanceKm * 1000).toInt()} m" else "${place.distanceKm} km",
                            color = MediraCyan,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Text(
                        "${place.category}${if (place.address.isNotBlank()) " · ${place.address}" else ""}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                val navUri = Uri.parse("geo:${place.latitude},${place.longitude}?q=${place.latitude},${place.longitude}(${Uri.encode(place.name)})")
                                context.startActivity(Intent(Intent.ACTION_VIEW, navUri))
                            },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Outlined.Directions, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text(if (language == "fr") " Itinéraire" else " Directions")
                        }
                        if (place.phone.isNotBlank()) {
                            OutlinedButton(
                                onClick = {
                                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${place.phone}")))
                                },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Outlined.Phone, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text(if (language == "fr") " Appeler" else " Call")
                            }
                        }
                    }
                }
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = MediraDanger.copy(alpha = 0.08f)),
            border = BorderStroke(1.dp, MediraDanger.copy(alpha = 0.4f)),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    if (language == "fr") "Urgences : 112 / 15 / 18 / 1515 / 911" else "Emergency Dial: 112 / 15 / 911",
                    color = MediraDanger,
                    fontWeight = FontWeight.Bold
                )
                Button(
                    onClick = {
                        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:112")))
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MediraDanger),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Outlined.Phone, contentDescription = null, tint = Color.White)
                    Text(if (language == "fr") " Appeler le 112" else " Dial 112", color = Color.White)
                }
            }
        }
    }
}

@Composable
fun NotificationsScreen(vm: MediraAppViewModel) {
    val language by vm.language.collectAsState()
    val items by vm.notifications.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(if (language == "fr") "Notifications" else "Notifications", style = MaterialTheme.typography.titleLarge)
            OutlinedButton(onClick = { vm.markAllNotificationsRead() }) {
                Text(if (language == "fr") "Tout lire" else "Mark Read")
            }
        }
        items.forEach { n ->
            Card(
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(n.title, fontWeight = FontWeight.Bold)
                    Text(n.body, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
fun PremiumScreen(language: String) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            if (language == "fr") "MEDIRA Essentiel & Premium" else "MEDIRA Free & Premium",
            style = MaterialTheme.typography.titleLarge
        )
        Card(
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("MEDIRA Free — $0", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("• Consultation IA & sécurité urgence\n• Coach quotidien & rappels médicaments")
            }
        }
        Card(
            colors = CardDefaults.cardColors(containerColor = MediraNavy),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("MEDIRA Premium", style = MaterialTheme.typography.titleMedium, color = MediraCyan, fontWeight = FontWeight.Bold)
                Text(
                    "• Consultations IA avancées & historique complet\n• Analyses illimitées d'ordonnances, bilans & peau\n• Assistant vocal étendu & 6 profils famille",
                    color = Color.White,
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    if (language == "fr") {
                        "Paiement non activé : Google Play Billing et la validation serveur sont requis avant toute facturation."
                    } else {
                        "Billing disabled until Google Play Billing and backend verification are configured."
                    },
                    color = Color.White.copy(alpha = 0.75f),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
fun SettingsPrivacyScreen(
    vm: MediraAppViewModel,
    onOpenRoute: (String) -> Unit,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val language by vm.language.collectAsState()
    val darkTheme by vm.darkTheme.collectAsState()
    val profile by vm.profile.collectAsState()
    val safetyLogs by vm.safetyLogs.collectAsState()
    val backendUrl by vm.backendUrl.collectAsState()
    val backendStatus by vm.backendStatus.collectAsState()
    var urlDraft by remember(backendUrl) { mutableStateOf(backendUrl) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            if (language == "fr") "Profil, Paramètres & Confidentialité" else "Profile, Settings & Privacy",
            style = MaterialTheme.typography.titleLarge
        )
        Text("${profile.displayName} · ${profile.planTier}", style = MaterialTheme.typography.bodySmall, color = MediraCyan)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(if (language == "fr") "Langue (Français / English)" else "Language (English / Français)")
            OutlinedButton(onClick = { vm.setLanguage(if (language == "en") "fr" else "en") }) {
                Text(language.uppercase())
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(if (language == "fr") "Thème sombre" else "Dark Theme")
            Switch(checked = darkTheme, onCheckedChange = { vm.toggleTheme() })
        }

        Card(
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    if (language == "fr") "Serveur IA HTTPS Sécurisé (sans clé dans l'APK)" else "Secure HTTPS AI Backend",
                    style = MaterialTheme.typography.titleMedium
                )
                OutlinedTextField(
                    value = urlDraft,
                    onValueChange = { urlDraft = it },
                    label = { Text("HTTPS Backend URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            vm.updateBackendUrl(urlDraft)
                            vm.testBackendConnection()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (language == "fr") "Enregistrer & Tester" else "Save & Test")
                    }
                }
                backendStatus?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MediraCyan)
                }
            }
        }

        OutlinedButton(onClick = { onOpenRoute("health_profile") }, modifier = Modifier.fillMaxWidth()) {
            Text(if (language == "fr") "Modifier le Profil Santé" else "Edit Personal Health Profile")
        }
        OutlinedButton(onClick = { onOpenRoute("family_profiles") }, modifier = Modifier.fillMaxWidth()) {
            Text(if (language == "fr") "Gérer les Profils Familiaux" else "Manage Family Profiles")
        }
        OutlinedButton(onClick = { onOpenRoute("notifications") }, modifier = Modifier.fillMaxWidth()) {
            Text("Notifications")
        }
        OutlinedButton(onClick = { onOpenRoute("premium") }, modifier = Modifier.fillMaxWidth()) {
            Text("MEDIRA Premium")
        }
        OutlinedButton(
            onClick = {
                val json = vm.buildExportJson()
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, "MEDIRA Health Records Export")
                    putExtra(Intent.EXTRA_TEXT, json)
                }
                context.startActivity(Intent.createChooser(sendIntent, "Export MEDIRA Data"))
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (language == "fr") "Exporter mes données (JSON)" else "Export Health Data (JSON)")
        }

        Text(
            if (language == "fr") "Journal Sécurité (${safetyLogs.size})" else "Safety Audit Logs (${safetyLogs.size})",
            style = MaterialTheme.typography.titleMedium
        )
        safetyLogs.take(5).forEach { log ->
            Text("${log.matchedRule} — ${log.actionTaken}", style = MaterialTheme.typography.bodySmall)
        }

        Button(
            onClick = {
                vm.signOut()
                onSignedOut()
            },
            colors = ButtonDefaults.buttonColors(containerColor = MediraDanger),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (language == "fr") "Déconnexion / Quitter" else "Sign Out", color = Color.White)
        }
    }
}
