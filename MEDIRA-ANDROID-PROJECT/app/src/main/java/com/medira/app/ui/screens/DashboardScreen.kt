package com.medira.app.ui.screens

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
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.medira.app.domain.model.UserProfile
import com.medira.app.ui.components.MediraActionRow
import com.medira.app.ui.components.MediraLogoMark
import com.medira.app.ui.theme.MediraCyan
import com.medira.app.ui.theme.MediraNavy
import com.medira.app.ui.theme.MediraTurquoise

@Composable
fun DashboardScreen(
    language: String,
    profile: UserProfile,
    consultationsCount: Int,
    recordsCount: Int,
    latestWaterMl: Int,
    familyCount: Int,
    onNavigate: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MediraLogoMark(size = 34.dp)
                Column {
                    Text("MEDIRA", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = profile.displayName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
                    )
                }
            }
            Icon(Icons.Outlined.Shield, contentDescription = null, tint = MediraTurquoise)
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = MediraNavy),
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (language == "fr") "Comment vous sentez-vous aujourd'hui ?" else "How are you feeling today?",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )
                Text(
                    text = if (language == "fr") {
                        "Démarrez une évaluation de symptômes, parlez à l'assistant vocal ou analysez un document médical."
                    } else {
                        "Start a clinical symptom triage, speak via voice assistant, or explain a lab document."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.8f)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { onNavigate("consultation") },
                        colors = ButtonDefaults.buttonColors(containerColor = MediraCyan),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            if (language == "fr") "Consulter" else "AI Consult",
                            color = Color(0xFF07162B),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    OutlinedButton(
                        onClick = { onNavigate("voice_assistant") },
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Outlined.Mic, contentDescription = null, tint = MediraTurquoise)
                        Text(
                            if (language == "fr") " Vocal" else " Voice",
                            color = Color.White
                        )
                    }
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard(
                label = if (language == "fr") "Consultations" else "Consults",
                value = consultationsCount.toString(),
                modifier = Modifier.weight(1f),
                onClick = { onNavigate("consultation_history") }
            )
            StatCard(
                label = if (language == "fr") "Dossiers" else "Records",
                value = recordsCount.toString(),
                modifier = Modifier.weight(1f),
                onClick = { onNavigate("medical_records") }
            )
            StatCard(
                label = if (language == "fr") "Eau (ml)" else "Water",
                value = "$latestWaterMl",
                modifier = Modifier.weight(1f),
                onClick = { onNavigate("daily_coach") }
            )
            StatCard(
                label = if (language == "fr") "Famille" else "Family",
                value = "${familyCount + 1}",
                modifier = Modifier.weight(1f),
                onClick = { onNavigate("family_profiles") }
            )
        }

        Text(
            text = if (language == "fr") "Outils de soins et d'intelligence" else "Care & Intelligence Tools",
            style = MaterialTheme.typography.titleMedium
        )

        MediraActionRow(
            title = if (language == "fr") "Évaluation des Symptômes" else "Symptom Assessment",
            subtitle = if (language == "fr") "Durée, intensité et signes d'alerte" else "Duration, severity & red-flag screening",
            icon = Icons.Outlined.FavoriteBorder,
            onClick = { onNavigate("symptom_assessment") }
        )
        MediraActionRow(
            title = if (language == "fr") "Documents & Analyses Labo" else "Lab & Document Analysis",
            subtitle = if (language == "fr") "Ordonnances, bilans et comptes-rendus" else "Reference ranges, Rx & medical reports",
            icon = Icons.Outlined.Description,
            onClick = { onNavigate("document_analysis") }
        )
        MediraActionRow(
            title = if (language == "fr") "Analyse Visuelle Cutanée" else "Skin Image Analysis",
            subtitle = if (language == "fr") "Explication éducative non diagnostique" else "Educational visual guide & warning signs",
            icon = Icons.Outlined.Description,
            onClick = { onNavigate("skin_analysis") }
        )
        MediraActionRow(
            title = if (language == "fr") "Information Médicaments" else "Medication Information",
            subtitle = if (language == "fr") "Précautions, interactions et rappels" else "Precautions, interactions & reminders",
            icon = Icons.Outlined.Medication,
            onClick = { onNavigate("medication_info") }
        )
        MediraActionRow(
            title = if (language == "fr") "Nutrition Africaine & Mondiale" else "Nutrition Assistant",
            subtitle = if (language == "fr") "Repas équilibrés et économiques" else "Balanced local & global meal guidance",
            icon = Icons.Outlined.Restaurant,
            onClick = { onNavigate("nutrition") }
        )
        MediraActionRow(
            title = if (language == "fr") "Coach Bien-être Quotidien" else "Daily Health Coach",
            subtitle = if (language == "fr") "Sommeil, hydratation, activité & stress" else "Sleep, hydration, movement & stress",
            icon = Icons.Outlined.Spa,
            onClick = { onNavigate("daily_coach") }
        )
        MediraActionRow(
            title = if (language == "fr") "Structures & Urgences" else "Healthcare Facilities",
            subtitle = if (language == "fr") "Hôpitaux, pharmacies et numéros d'urgence" else "Hospitals, pharmacies & emergency dial",
            icon = Icons.Outlined.LocalHospital,
            onClick = { onNavigate("facility_locator") }
        )
        MediraActionRow(
            title = if (language == "fr") "Professionnels de Santé" else "Healthcare Professionals",
            subtitle = if (language == "fr") "Rechercher médecins et spécialistes vérifiés" else "Find verified doctors & specialists",
            icon = Icons.Outlined.LocalHospital,
            onClick = { onNavigate("professional_directory") }
        )
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(
                label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
            )
        }
    }
}
