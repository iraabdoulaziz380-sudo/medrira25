package com.medira.app.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.medira.app.domain.model.UserProfile
import com.medira.app.ui.components.MediraLogoMark
import com.medira.app.ui.theme.MediraCyan
import com.medira.app.ui.theme.MediraDeepNavy
import com.medira.app.ui.theme.MediraNavy
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(language: String, onFinished: () -> Unit) {
    var visible by remember { mutableStateOf(false) }
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(650),
        label = "splashAlpha"
    )
    LaunchedEffect(Unit) {
        visible = true
        delay(1400)
        onFinished()
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(MediraDeepNavy, MediraNavy))
            )
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.alpha(alpha),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MediraLogoMark(size = 84.dp, lightOnDark = true)
            Text("MEDIRA", style = MaterialTheme.typography.headlineMedium, color = Color.White)
            Text(
                text = if (language == "fr") "Votre santé, notre expertise." else "Your health, our expertise.",
                style = MaterialTheme.typography.bodyMedium,
                color = MediraCyan,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun OnboardingScreen(
    language: String,
    onLanguageChange: (String) -> Unit,
    onLoginClick: () -> Unit,
    onRegisterClick: () -> Unit,
    onDemoClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MediraLogoMark(size = 38.dp)
                Text("MEDIRA", style = MaterialTheme.typography.titleLarge)
            }
            TextButton(onClick = { onLanguageChange(if (language == "en") "fr" else "en") }) {
                Text(if (language == "en") "Français" else "English")
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = MediraNavy),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (language == "fr") "Votre santé, notre expertise." else "Your health, our expertise.",
                    color = MediraCyan,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = if (language == "fr") {
                        "Un compagnon médical IA sûr, bilingue et conçu pour l'Afrique et le monde."
                    } else {
                        "Intelligent healthcare guidance built for safety, clarity, and families worldwide."
                    },
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White
                )
                Text(
                    text = if (language == "fr") {
                        "Triage structuré des symptômes, assistant vocal, lecture d'analyses, nutrition locale et dossier familial chiffré."
                    } else {
                        "Structured symptom triage, voice assistant, document & skin explanations, local nutrition, and private family records."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.82f)
                )
            }
        }

        Button(
            onClick = onLoginClick,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) {
            Text(if (language == "fr") "Se connecter" else "Sign In")
        }

        OutlinedButton(
            onClick = onRegisterClick,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) {
            Text(if (language == "fr") "Créer un compte" else "Create Account")
        }

        OutlinedButton(
            onClick = onDemoClick,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, MediraCyan),
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) {
            Text(
                if (language == "fr") "Explorer le Mode Démonstration" else "Explore Safe Demonstration Mode",
                color = MediraCyan
            )
        }

        Text(
            text = if (language == "fr") {
                "MEDIRA offre une orientation éducative et d'aide à la décision. Il ne remplace jamais un médecin ni les urgences."
            } else {
                "MEDIRA provides health education and clinical decision-support only. It never replaces a licensed doctor or emergency care."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.65f)
        )
    }
}

@Composable
fun AuthFormScreen(
    mode: String, // "login", "register", "recover"
    language: String,
    loading: Boolean,
    message: String?,
    onSubmit: (name: String, email: String, pass: String) -> Unit,
    onSwitchMode: (String) -> Unit,
    onDemoClick: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MediraLogoMark(size = 36.dp)
            Text(
                text = when (mode) {
                    "register" -> if (language == "fr") "Créer un compte MEDIRA" else "Create MEDIRA Account"
                    "recover" -> if (language == "fr") "Récupérer le mot de passe" else "Password Recovery"
                    else -> if (language == "fr") "Connexion MEDIRA" else "Sign In to MEDIRA"
                },
                style = MaterialTheme.typography.titleLarge
            )
        }

        if (mode == "register") {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(if (language == "fr") "Nom complet" else "Full Name") },
                modifier = Modifier.fillMaxWidth()
            )
        }

        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("Email") },
            modifier = Modifier.fillMaxWidth()
        )

        if (mode != "recover") {
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text(if (language == "fr") "Mot de passe" else "Password") },
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )
        }

        message?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }

        Button(
            onClick = { onSubmit(name, email, password) },
            enabled = !loading && email.isNotBlank(),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) {
            Text(
                if (loading) "..." else when (mode) {
                    "register" -> if (language == "fr") "Créer mon compte" else "Create Account"
                    "recover" -> if (language == "fr") "Envoyer le lien" else "Send Recovery Email"
                    else -> if (language == "fr") "Se connecter" else "Sign In"
                }
            )
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = { onSwitchMode(if (mode == "register") "login" else "register") }) {
                Text(
                    if (mode == "register") {
                        if (language == "fr") "Déjà inscrit ?" else "Have an account?"
                    } else {
                        if (language == "fr") "Créer un compte" else "Register"
                    }
                )
            }
            if (mode != "recover") {
                TextButton(onClick = { onSwitchMode("recover") }) {
                    Text(if (language == "fr") "Mot de passe oublié ?" else "Forgot password?")
                }
            }
        }

        OutlinedButton(
            onClick = onDemoClick,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            Text(if (language == "fr") "Continuer en Mode Démo" else "Continue in Safe Demo Mode")
        }
    }
}

@Composable
fun HealthProfileScreen(
    language: String,
    profile: UserProfile,
    onSave: (UserProfile) -> Unit,
    onDone: () -> Unit
) {
    var name by remember { mutableStateOf(profile.displayName) }
    var region by remember { mutableStateOf(profile.region) }
    var bloodGroup by remember { mutableStateOf(profile.bloodGroup) }
    var birthYear by remember { mutableStateOf(profile.birthYear.toString()) }
    var heightCm by remember { mutableStateOf(profile.heightCm.toInt().toString()) }
    var weightKg by remember { mutableStateOf(profile.weightKg.toInt().toString()) }
    var emergencyContact by remember { mutableStateOf(profile.emergencyContact) }
    var consent by remember { mutableStateOf(profile.consentAccepted) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            if (language == "fr") "Profil Santé Personnel" else "Personal Health Profile",
            style = MaterialTheme.typography.titleLarge
        )
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(if (language == "fr") "Nom" else "Full Name") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = region, onValueChange = { region = it }, label = { Text(if (language == "fr") "Ville / Pays" else "City / Country") }, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(value = bloodGroup, onValueChange = { bloodGroup = it }, label = { Text(if (language == "fr") "Groupe" else "Blood") }, modifier = Modifier.weight(1f))
            OutlinedTextField(value = birthYear, onValueChange = { birthYear = it }, label = { Text(if (language == "fr") "Année" else "Birth Year") }, modifier = Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(value = heightCm, onValueChange = { heightCm = it }, label = { Text("cm") }, modifier = Modifier.weight(1f))
            OutlinedTextField(value = weightKg, onValueChange = { weightKg = it }, label = { Text("kg") }, modifier = Modifier.weight(1f))
        }
        OutlinedTextField(value = emergencyContact, onValueChange = { emergencyContact = it }, label = { Text(if (language == "fr") "Contact d'urgence" else "Emergency Contact") }, modifier = Modifier.fillMaxWidth())

        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = consent, onCheckedChange = { consent = it })
            Text(
                text = if (language == "fr") "J'accepte le cadre éducatif de MEDIRA." else "I accept MEDIRA's clinical education disclaimer.",
                style = MaterialTheme.typography.bodySmall
            )
        }

        Button(
            onClick = {
                onSave(
                    profile.copy(
                        displayName = name.ifBlank { "MEDIRA Member" },
                        region = region,
                        bloodGroup = bloodGroup,
                        birthYear = birthYear.toIntOrNull() ?: 1994,
                        heightCm = heightCm.toDoubleOrNull() ?: 172.0,
                        weightKg = weightKg.toDoubleOrNull() ?: 68.0,
                        emergencyContact = emergencyContact,
                        consentAccepted = consent
                    )
                )
                onDone()
            },
            colors = ButtonDefaults.buttonColors(containerColor = MediraNavy),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) {
            Text(if (language == "fr") "Enregistrer le profil" else "Save Profile", color = Color.White)
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}
