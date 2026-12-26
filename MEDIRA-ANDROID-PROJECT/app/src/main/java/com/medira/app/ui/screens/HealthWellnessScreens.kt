package com.medira.app.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.medira.app.ui.theme.MediraCyan
import com.medira.app.ui.viewmodel.MediraAppViewModel

@Composable
fun NutritionScreen(vm: MediraAppViewModel) {
    val language by vm.language.collectAsState()
    val plan by vm.nutritionPlan.collectAsState()
    val loading by vm.nutritionLoading.collectAsState()
    val error by vm.moduleError.collectAsState()

    var goal by remember { mutableStateOf("Balanced daily energy & heart health") }
    var region by remember { mutableStateOf("West & Central Africa / International") }
    var budget by remember { mutableStateOf("budget") }
    var restrictions by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            if (language == "fr") "Assistant Nutrition & Aliments Locaux" else "Nutrition & Local Foods",
            style = MaterialTheme.typography.titleLarge
        )
        OutlinedTextField(value = goal, onValueChange = { goal = it }, label = { Text("Goal") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = region, onValueChange = { region = it }, label = { Text("Region") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = restrictions, onValueChange = { restrictions = it }, label = { Text("Allergies / Restrictions") }, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("budget", "moderate", "flexible").forEach { b ->
                FilterChip(selected = budget == b, onClick = { budget = b }, label = { Text(b) })
            }
        }
        Button(
            onClick = { vm.generateNutritionPlan(goal, region, budget, restrictions) },
            enabled = !loading,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (loading) "Generating..." else if (language == "fr") "Générer le plan repas" else "Generate Meal Plan")
        }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }

        plan?.let { p ->
            Card(
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(p.hydrationTarget, color = MediraCyan, fontWeight = FontWeight.SemiBold)
                    Text(p.nutritionSummary, style = MaterialTheme.typography.bodyMedium)
                    p.meals.forEach { meal ->
                        Text("${meal.mealTime}: ${meal.dishName}", fontWeight = FontWeight.Bold)
                        Text("${meal.localIngredients.joinToString(", ")} · ${meal.budgetTip}", style = MaterialTheme.typography.bodySmall)
                    }
                    Text(p.restrictionNotice, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
fun DailyCoachScreen(vm: MediraAppViewModel) {
    val language by vm.language.collectAsState()
    val logs by vm.wellnessLogs.collectAsState()

    var waterMl by remember { mutableStateOf("1800") }
    var sleepHours by remember { mutableStateOf("7.5") }
    var activityMin by remember { mutableStateOf("30") }
    var stress by remember { mutableFloatStateOf(2f) }
    var note by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            if (language == "fr") "Coach Bien-être Quotidien" else "Daily Health Coach",
            style = MaterialTheme.typography.titleLarge
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = waterMl, onValueChange = { waterMl = it }, label = { Text("Water (ml)") }, modifier = Modifier.weight(1f))
            OutlinedTextField(value = sleepHours, onValueChange = { sleepHours = it }, label = { Text("Sleep (h)") }, modifier = Modifier.weight(1f))
            OutlinedTextField(value = activityMin, onValueChange = { activityMin = it }, label = { Text("Move (min)") }, modifier = Modifier.weight(1f))
        }
        Text("Stress level: ${stress.toInt()} / 5", style = MaterialTheme.typography.bodySmall)
        Slider(value = stress, onValueChange = { stress = it }, valueRange = 1f..5f, steps = 3)
        OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Daily habit goal") }, modifier = Modifier.fillMaxWidth())

        Button(
            onClick = {
                vm.saveWellnessLog(
                    waterMl = waterMl.toIntOrNull() ?: 1500,
                    sleepHours = sleepHours.toDoubleOrNull() ?: 7.0,
                    activityMinutes = activityMin.toIntOrNull() ?: 20,
                    stressLevel = stress.toInt(),
                    moodNote = note
                )
                note = ""
            },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (language == "fr") "Enregistrer le suivi" else "Save Wellness Check-In")
        }

        logs.forEach { l ->
            Card(
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "${l.dateKey} · ${l.waterMl} ml · ${l.sleepHours}h · ${l.activityMinutes} min · Stress ${l.stressLevel}/5",
                    modifier = Modifier.padding(12.dp),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
fun MedicationInfoScreen(vm: MediraAppViewModel) {
    val language by vm.language.collectAsState()
    val info by vm.medicationInfo.collectAsState()
    val loading by vm.medLoading.collectAsState()
    val error by vm.moduleError.collectAsState()
    val reminders by vm.reminders.collectAsState()

    var query by remember { mutableStateOf("") }
    var remName by remember { mutableStateOf("") }
    var remTime by remember { mutableStateOf("08:00") }
    var remDose by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            if (language == "fr") "Information Médicaments & Rappels" else "Medication Information & Reminders",
            style = MaterialTheme.typography.titleLarge
        )
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text(if (language == "fr") "Nom du médicament" else "Medication name") },
            modifier = Modifier.fillMaxWidth()
        )
        Button(
            onClick = { vm.lookupMedication(query) },
            enabled = query.isNotBlank() && !loading,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (loading) "Checking..." else if (language == "fr") "Consulter la fiche" else "Look Up Medication")
        }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }

        info?.let { med ->
            Card(
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(med.medicationName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(med.pharmacologicalClass, color = MediraCyan, style = MaterialTheme.typography.bodySmall)
                    Text(med.purpose, style = MaterialTheme.typography.bodyMedium)
                    Text("Precautions: ${med.commonPrecautions.joinToString("; ")}", style = MaterialTheme.typography.bodySmall)
                    Text("Contraindications: ${med.contraindications.joinToString("; ")}", style = MaterialTheme.typography.bodySmall)
                    Text("Interactions: ${med.knownInteractions.joinToString("; ")}", style = MaterialTheme.typography.bodySmall)
                    Text(med.pharmacistNote, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        Text(if (language == "fr") "Rappels" else "Medication Reminders", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = remName, onValueChange = { remName = it }, label = { Text("Name") }, modifier = Modifier.weight(1f))
            OutlinedTextField(value = remTime, onValueChange = { remTime = it }, label = { Text("Time") }, modifier = Modifier.weight(0.6f))
        }
        OutlinedTextField(value = remDose, onValueChange = { remDose = it }, label = { Text("Note (e.g. after meal)") }, modifier = Modifier.fillMaxWidth())
        OutlinedButton(
            onClick = {
                if (remName.isNotBlank()) {
                    vm.addMedicationReminder(remName, remDose, remTime, "Daily")
                    remName = ""
                    remDose = ""
                }
            },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (language == "fr") "Ajouter un rappel" else "Add Reminder")
        }

        reminders.forEach { rem ->
            Card(
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(rem.medicationName, fontWeight = FontWeight.SemiBold)
                        Text("${rem.scheduleTime} · ${rem.dosageNote}", style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(checked = rem.active, onCheckedChange = { vm.toggleReminder(rem) })
                    IconButton(onClick = { vm.deleteReminder(rem.id) }) {
                        Icon(Icons.Outlined.Delete, contentDescription = "Delete")
                    }
                }
            }
        }
    }
}

@Composable
fun MedicalRecordsScreen(vm: MediraAppViewModel) {
    val context = LocalContext.current
    val language by vm.language.collectAsState()
    val records by vm.healthRecords.collectAsState()

    var category by remember { mutableStateOf("allergy") }
    var title by remember { mutableStateOf("") }
    var details by remember { mutableStateOf("") }
    var dose by remember { mutableStateOf("") }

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
            Text(
                if (language == "fr") "Dossier Médical Personnel" else "Personal Medical Records",
                style = MaterialTheme.typography.titleLarge
            )
            IconButton(onClick = {
                val json = vm.buildExportJson()
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, "MEDIRA Health Records Export")
                    putExtra(Intent.EXTRA_TEXT, json)
                }
                context.startActivity(Intent.createChooser(sendIntent, "Export MEDIRA Records"))
            }) {
                Icon(Icons.Outlined.Share, contentDescription = "Export")
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("allergy", "condition", "medication", "observation").forEach { cat ->
                FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
            }
        }
        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = dose, onValueChange = { dose = it }, label = { Text("Severity / Value") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = details, onValueChange = { details = it }, label = { Text("Details") }, modifier = Modifier.fillMaxWidth())

        Button(
            onClick = {
                if (title.isNotBlank()) {
                    vm.addHealthRecord(category, title, details, dose)
                    title = ""
                    details = ""
                    dose = ""
                }
            },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (language == "fr") "Ajouter au dossier" else "Save Record")
        }

        records.forEach { rec ->
            Card(
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${rec.category} · ${rec.recordedDate}", color = MediraCyan, style = MaterialTheme.typography.bodySmall)
                        Text(rec.title, fontWeight = FontWeight.Bold)
                        if (rec.details.isNotBlank()) Text(rec.details, style = MaterialTheme.typography.bodySmall)
                    }
                    IconButton(onClick = { vm.deleteHealthRecord(rec.id) }) {
                        Icon(Icons.Outlined.Delete, contentDescription = "Delete")
                    }
                }
            }
        }
    }
}

@Composable
fun FamilyProfilesScreen(vm: MediraAppViewModel) {
    val language by vm.language.collectAsState()
    val members by vm.familyMembers.collectAsState()

    var fullName by remember { mutableStateOf("") }
    var relationship by remember { mutableStateOf("Child") }
    var ageGroup by remember { mutableStateOf("child") }
    var bloodGroup by remember { mutableStateOf("O+") }
    var allergies by remember { mutableStateOf("") }
    var consent by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            if (language == "fr") "Profils Familiaux Protégés" else "Family Profiles",
            style = MaterialTheme.typography.titleLarge
        )
        OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Full Name") }, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = relationship, onValueChange = { relationship = it }, label = { Text("Relation") }, modifier = Modifier.weight(1f))
            OutlinedTextField(value = bloodGroup, onValueChange = { bloodGroup = it }, label = { Text("Blood") }, modifier = Modifier.weight(0.7f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("infant", "child", "adolescent", "adult", "senior").forEach { ag ->
                FilterChip(selected = ageGroup == ag, onClick = { ageGroup = ag }, label = { Text(ag) })
            }
        }
        OutlinedTextField(value = allergies, onValueChange = { allergies = it }, label = { Text("Allergies summary") }, modifier = Modifier.fillMaxWidth())
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = consent, onCheckedChange = { consent = it })
            Text(
                if (language == "fr") "Consentement parental et séparation des dossiers confirmés." else "Parental consent & child data protection confirmed.",
                style = MaterialTheme.typography.bodySmall
            )
        }
        Button(
            onClick = {
                val isMinor = ageGroup in listOf("infant", "child", "adolescent")
                if (fullName.isNotBlank() && (!isMinor || consent)) {
                    vm.addFamilyMember(fullName, relationship, ageGroup, bloodGroup, allergies, consent || !isMinor)
                    fullName = ""
                    allergies = ""
                    consent = false
                }
            },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (language == "fr") "Ajouter un profil famille" else "Add Family Member")
        }

        members.forEach { m ->
            Card(
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(m.fullName, fontWeight = FontWeight.Bold)
                        Text("${m.relationship} · ${m.ageGroup} · ${m.bloodGroup}", style = MaterialTheme.typography.bodySmall, color = MediraCyan)
                    }
                    IconButton(onClick = { vm.deleteFamilyMember(m.id) }) {
                        Icon(Icons.Outlined.Delete, contentDescription = "Delete")
                    }
                }
            }
        }
    }
}
