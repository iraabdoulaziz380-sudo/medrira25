package com.medira.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.BookmarkAdded
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MicOff
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.VolumeUp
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.medira.app.ui.components.AnimatedAudioWaveform
import com.medira.app.ui.components.EmergencySafetyBanner
import com.medira.app.ui.theme.MediraCyan
import com.medira.app.ui.theme.MediraDanger
import com.medira.app.ui.theme.MediraDeepNavy
import com.medira.app.ui.theme.MediraNavy
import com.medira.app.ui.theme.MediraTurquoise
import com.medira.app.ui.viewmodel.MediraAppViewModel
import java.io.File

@Composable
fun AiConsultationScreen(
    vm: MediraAppViewModel,
    onOpenVoice: () -> Unit,
    onOpenDocs: () -> Unit,
    onOpenResults: () -> Unit
) {
    val language by vm.language.collectAsState()
    val messages by vm.chatMessages.collectAsState()
    val result by vm.latestConsultResult.collectAsState()
    val safety by vm.latestSafety.collectAsState()
    val loading by vm.consultLoading.collectAsState()
    val error by vm.consultError.collectAsState()
    val isSpeaking by vm.voiceManager.isSpeaking.collectAsState()

    var input by remember { mutableStateOf("") }
    var duration by remember { mutableStateOf("2 days") }
    var severity by remember { mutableStateOf("moderate") }
    var savedBanner by remember { mutableStateOf(false) }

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
                text = if (language == "fr") "Consultation Médicale IA" else "AI Medical Consultation",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                if (messages.isNotEmpty()) {
                    TextButton(onClick = {
                        vm.newConversation()
                        savedBanner = false
                    }) {
                        Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(if (language == "fr") " Nouveau" else " New")
                    }
                }
                TextButton(onClick = onOpenVoice) { Text(if (language == "fr") "Vocal" else "Voice") }
                TextButton(onClick = onOpenDocs) { Text("Docs") }
            }
        }

        safety?.takeIf { it.isEmergency }?.let {
            EmergencySafetyBanner(safety = it, language = language)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("mild", "moderate", "severe").forEach { sev ->
                val label = when (sev) {
                    "mild" -> if (language == "fr") "Léger" else "Mild"
                    "severe" -> if (language == "fr") "Sévère" else "Severe"
                    else -> if (language == "fr") "Modéré" else "Moderate"
                }
                FilterChip(
                    selected = severity == sev,
                    onClick = { severity = sev },
                    label = { Text(label) }
                )
            }
        }

        if (messages.isEmpty()) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (language == "fr") {
                        "Posez librement votre question médicale ou décrivez vos symptômes (ex. fièvre, toux, douleur, médicament, résultat d'analyse). Vous pouvez poursuivre la conversation sur plusieurs questions."
                    } else {
                        "Ask a health question or describe your symptoms freely. You can continue a multi-turn clinical conversation."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }

        messages.forEach { msg ->
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (msg.isUser) MediraNavy else MaterialTheme.colorScheme.surface
                ),
                border = if (msg.isUser) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = if (msg.isUser) (if (language == "fr") "Vous" else "You") else "MEDIRA",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = if (msg.isUser) MediraCyan else MediraTurquoise
                    )
                    Text(
                        text = msg.text,
                        color = if (msg.isUser) Color.White else MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        if (loading) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.5.dp, color = MediraCyan)
                    Text(
                        text = if (language == "fr") "MEDIRA prépare sa réponse médicale..." else "MEDIRA is analyzing your message...",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        error?.let { errMsg ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MediraDanger.copy(alpha = 0.08f)),
                border = BorderStroke(1.dp, MediraDanger.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(errMsg, color = MediraDanger, style = MaterialTheme.typography.bodySmall)
                    OutlinedButton(
                        onClick = { vm.retryLastConsultation() },
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(if (language == "fr") " Réessayer" else " Retry")
                    }
                }
            }
        }

        result?.let { res ->
            if (res.followUpQuestions.isNotEmpty()) {
                Text(
                    text = if (language == "fr") "Questions complémentaires suggérées :" else "Suggested follow-up:",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    res.followUpQuestions.forEach { q ->
                        OutlinedButton(
                            onClick = { input = q },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(q, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (language == "fr") "Orientation : ${res.triageLevel}" else "Triage: ${res.triageLevel}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MediraCyan
                    )
                    if (res.possibleCauses.isNotBlank()) {
                        Text(res.possibleCauses, style = MaterialTheme.typography.bodySmall)
                    }
                    if (res.uncertaintyNote.isNotBlank()) {
                        Text(res.uncertaintyNote, style = MaterialTheme.typography.bodySmall)
                    }
                    if (res.recommendedNextSteps.isNotBlank()) {
                        Text(res.recommendedNextSteps, style = MaterialTheme.typography.bodyMedium)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                vm.saveCurrentConsultation(duration, severity)
                                savedBanner = true
                                onOpenResults()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MediraTurquoise),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Outlined.BookmarkAdded, contentDescription = null)
                            Text(if (language == "fr") " Enregistrer" else " Save")
                        }
                        OutlinedButton(
                            onClick = {
                                if (isSpeaking) vm.voiceManager.stopSpeaking()
                                else vm.voiceManager.speak(res.reply, language)
                            },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(if (isSpeaking) Icons.Outlined.Stop else Icons.Outlined.VolumeUp, contentDescription = null)
                            Text(if (isSpeaking) " Stop" else if (language == "fr") " Écouter" else " Speak")
                        }
                    }
                    if (savedBanner) {
                        Text(
                            if (language == "fr") "Consultation enregistrée dans votre historique." else "Saved to history.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MediraTurquoise
                        )
                    }
                }
            }
        }

        OutlinedTextField(
            value = input,
            onValueChange = { input = it },
            label = {
                Text(
                    if (language == "fr") "Écrivez votre message ou question de suivi..." else "Describe your symptoms or ask a follow-up..."
                )
            },
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
        )

        Button(
            onClick = {
                val text = input
                input = ""
                savedBanner = false
                vm.submitConsultation(text, duration, severity)
            },
            enabled = input.isNotBlank() && !loading,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = null)
            Text(
                if (loading) {
                    if (language == "fr") " Analyse en cours..." else " Analyzing..."
                } else {
                    if (language == "fr") " Envoyer à MEDIRA" else " Send to MEDIRA"
                }
            )
        }

        Text(
            text = if (language == "fr") {
                "Information médicale éducative uniquement — ne remplace jamais un médecin ni ne pose un diagnostic certain."
            } else {
                "Educational & decision-support only — never a diagnosis or prescription."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
        )
    }
}

@Composable
fun SymptomAssessmentScreen(vm: MediraAppViewModel, onSubmitted: () -> Unit) {
    val language by vm.language.collectAsState()
    var complaint by remember { mutableStateOf("") }
    var duration by remember { mutableStateOf("1 to 3 days") }
    var severity by remember { mutableStateOf("moderate") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            if (language == "fr") "Vérification Structurée des Symptômes" else "Structured Symptom Assessment",
            style = MaterialTheme.typography.titleLarge
        )
        OutlinedTextField(
            value = complaint,
            onValueChange = { complaint = it },
            label = { Text(if (language == "fr") "Symptôme principal et contexte" else "Chief Complaint") },
            minLines = 3,
            modifier = Modifier.fillMaxWidth()
        )
        Text(if (language == "fr") "Durée" else "Duration", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("<24h", "1-3d", "1w+").forEach { d ->
                FilterChip(selected = duration == d, onClick = { duration = d }, label = { Text(d) })
            }
        }
        Text(if (language == "fr") "Intensité" else "Severity", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("mild", "moderate", "severe").forEach { s ->
                FilterChip(selected = severity == s, onClick = { severity = s }, label = { Text(s) })
            }
        }
        Button(
            onClick = {
                vm.submitConsultation(complaint, duration, severity)
                onSubmitted()
            },
            enabled = complaint.isNotBlank(),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (language == "fr") "Lancer l'évaluation IA" else "Run AI Safety Assessment")
        }
    }
}

@Composable
fun ConsultationResultsScreen(vm: MediraAppViewModel) {
    val language by vm.language.collectAsState()
    val selected by vm.selectedConsultation.collectAsState()
    val latest by vm.latestConsultResult.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            if (language == "fr") "Résultats de Consultation" else "Consultation Results",
            style = MaterialTheme.typography.titleLarge
        )
        Card(
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    selected?.chiefComplaint ?: if (language == "fr") "Synthèse actuelle" else "Current Consultation",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Orientation : ${selected?.triageLevel ?: latest?.triageLevel ?: "N/A"}",
                    color = MediraCyan,
                    fontWeight = FontWeight.SemiBold
                )
                Text(selected?.summary ?: latest?.consultationSummary ?: (if (language == "fr") "Aucun résumé sélectionné." else "No summary selected."))
                Text(
                    selected?.possibleCauses ?: latest?.possibleCauses ?: "",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    selected?.nextSteps ?: latest?.recommendedNextSteps ?: "",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    selected?.uncertaintyNote ?: latest?.uncertaintyNote ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                )
            }
        }
    }
}

@Composable
fun ConsultationHistoryScreen(vm: MediraAppViewModel, onOpenResult: () -> Unit) {
    val language by vm.language.collectAsState()
    val list by vm.consultations.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            if (language == "fr") "Historique des Consultations" else "Consultation History",
            style = MaterialTheme.typography.titleLarge
        )
        if (list.isEmpty()) {
            Text(
                if (language == "fr") "Aucune consultation enregistrée." else "No saved consultations yet.",
                style = MaterialTheme.typography.bodyMedium
            )
        } else {
            list.forEach { item ->
                Card(
                    onClick = {
                        vm.selectConsultation(item)
                        onOpenResult()
                    },
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(item.chiefComplaint, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${item.memberName} · ${item.triageLevel} · ${item.severity}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MediraCyan
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MediaAnalysisScreen(vm: MediraAppViewModel, isSkin: Boolean) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val language by vm.language.collectAsState()
    val result by vm.mediaResult.collectAsState()
    val loading by vm.mediaLoading.collectAsState()
    val error by vm.mediaError.collectAsState()

    var docType by remember { mutableStateOf(if (isSkin) "skin_photo" else "lab_result") }
    var notes by remember { mutableStateOf("") }
    var pickedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var cameraOpen by remember { mutableStateOf(false) }
    var cameraPermissionMessage by remember { mutableStateOf<String?>(null) }
    var imageCaptureRef by remember { mutableStateOf<ImageCapture?>(null) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            cameraPermissionMessage = null
            cameraOpen = true
        } else {
            cameraPermissionMessage = if (language == "fr") {
                "Autorisation caméra refusée. Activez-la dans les paramètres ou importez depuis la galerie."
            } else {
                "Camera permission denied. Enable it in settings or pick from gallery."
            }
        }
    }

    val pickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val raw = BitmapFactory.decodeStream(stream)
                    if (raw != null) {
                        pickedBitmap = scaleBitmapMax(raw, 1024)
                        cameraOpen = false
                        vm.clearMediaAnalysis()
                    }
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = if (isSkin) {
                if (language == "fr") "Analyse Visuelle Cutanée" else "Skin Image Analysis"
            } else {
                if (language == "fr") "Caméra & Analyse Documentaire" else "Camera & Medical Document Analysis"
            },
            style = MaterialTheme.typography.titleLarge
        )
        Text(
            text = if (isSkin) {
                if (language == "fr") "Une photo ne confirme jamais un diagnostic dermatologique." else "A photo alone never confirms a skin disease."
            } else {
                if (language == "fr") "Prenez une photo ou importez une ordonnance, un bilan sanguin ou un compte-rendu." else "Take a photo or import lab sheets, prescriptions, or medical reports."
            },
            style = MaterialTheme.typography.bodySmall
        )

        if (!isSkin) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("lab_result", "prescription", "medical_report").forEach { kind ->
                    val label = when (kind) {
                        "lab_result" -> if (language == "fr") "Analyses" else "Lab"
                        "prescription" -> if (language == "fr") "Ordonnance" else "Rx"
                        else -> if (language == "fr") "Rapport" else "Report"
                    }
                    FilterChip(
                        selected = docType == kind,
                        onClick = { docType = kind },
                        label = { Text(label) }
                    )
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = {
                    val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                    if (granted) {
                        cameraPermissionMessage = null
                        cameraOpen = !cameraOpen
                    } else {
                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                    }
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Outlined.CameraAlt, contentDescription = null)
                Text(
                    if (cameraOpen) {
                        if (language == "fr") " Fermer" else " Close"
                    } else {
                        if (language == "fr") " Caméra" else " Camera"
                    }
                )
            }
            OutlinedButton(
                onClick = { pickerLauncher.launch("image/*") },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Outlined.PhotoLibrary, contentDescription = null)
                Text(if (language == "fr") " Galerie" else " Gallery")
            }
        }

        cameraPermissionMessage?.let {
            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }

        if (cameraOpen) {
            Card(
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MediraCyan),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(280.dp)
                            .clip(RoundedCornerShape(14.dp))
                    ) {
                        val previewView = remember { PreviewView(context) }
                        AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())

                        DisposableEffect(lifecycleOwner) {
                            val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
                            val executor = ContextCompat.getMainExecutor(context)
                            cameraProviderFuture.addListener({
                                runCatching {
                                    val cameraProvider = cameraProviderFuture.get()
                                    val preview = Preview.Builder().build().also {
                                        it.surfaceProvider = previewView.surfaceProvider
                                    }
                                    val capture = ImageCapture.Builder()
                                        .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                                        .build()
                                    imageCaptureRef = capture
                                    cameraProvider.unbindAll()
                                    cameraProvider.bindToLifecycle(
                                        lifecycleOwner,
                                        CameraSelector.DEFAULT_BACK_CAMERA,
                                        preview,
                                        capture
                                    )
                                }
                            }, executor)
                            onDispose {
                                runCatching { cameraProviderFuture.get().unbindAll() }
                            }
                        }
                    }

                    Button(
                        onClick = {
                            val capture = imageCaptureRef ?: return@Button
                            val photoFile = File(context.cacheDir, "medira_capture_${System.currentTimeMillis()}.jpg")
                            val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()
                            capture.takePicture(
                                outputOptions,
                                ContextCompat.getMainExecutor(context),
                                object : ImageCapture.OnImageSavedCallback {
                                    override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                                        runCatching {
                                            val decoded = decodeOrientedBitmap(photoFile)
                                            if (decoded != null) {
                                                pickedBitmap = scaleBitmapMax(decoded, 1024)
                                                cameraOpen = false
                                                vm.clearMediaAnalysis()
                                            }
                                            photoFile.delete()
                                        }
                                    }

                                    override fun onError(exception: ImageCaptureException) {
                                        cameraPermissionMessage = exception.message ?: "Capture photo échouée."
                                    }
                                }
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MediraCyan),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Outlined.CameraAlt, contentDescription = null, tint = MediraDeepNavy)
                        Text(
                            if (language == "fr") " Prendre la photo" else " Capture Photo",
                            color = MediraDeepNavy,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        pickedBitmap?.let { bmp ->
            Card(
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Aperçu image médicale",
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 240.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                cameraOpen = true
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text(if (language == "fr") " Reprendre" else " Retake")
                        }
                        OutlinedButton(
                            onClick = {
                                pickedBitmap = null
                                vm.clearMediaAnalysis()
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.Delete, contentDescription = null, modifier = Modifier.size(16.dp), tint = MediraDanger)
                            Text(if (language == "fr") " Supprimer" else " Delete", color = MediraDanger)
                        }
                    }
                }
            }
        }

        OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            label = { Text(if (language == "fr") "Contexte (optionnel)" else "Context Notes") },
            modifier = Modifier.fillMaxWidth()
        )

        Button(
            onClick = {
                pickedBitmap?.let { bmp ->
                    vm.analyzeMediaBitmap(bmp, if (isSkin) "skin_photo" else docType, notes)
                }
            },
            enabled = pickedBitmap != null && !loading,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            if (loading) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                Text(if (language == "fr") " Analyse IA en cours..." else " Analyzing...")
            } else {
                Text(if (language == "fr") "Envoyer à l'IA pour analyse" else "Send Image to MEDIRA AI")
            }
        }

        error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }

        result?.let { res ->
            Card(
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(res.overview, style = MaterialTheme.typography.bodyMedium)
                    res.findings.forEach { f ->
                        Text(
                            "• ${f.label}: ${f.observedValue} (Ref: ${f.referenceRange}) [${f.status}] — ${f.explanation}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    if (res.questionsForDoctor.isNotEmpty()) {
                        Text(
                            if (language == "fr") "Questions pour votre médecin :" else "Questions for your doctor:",
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.bodySmall
                        )
                        res.questionsForDoctor.forEach { q ->
                            Text("• $q", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Text(res.safetyLimitation, style = MaterialTheme.typography.bodySmall, color = MediraCyan)
                }
            }
        }
    }
}

@Composable
fun VoiceAssistantScreen(vm: MediraAppViewModel) {
    val context = LocalContext.current
    val language by vm.language.collectAsState()
    val isListening by vm.voiceManager.isListening.collectAsState()
    val isSpeaking by vm.voiceManager.isSpeaking.collectAsState()
    val rms by vm.voiceManager.rmsLevel.collectAsState()
    val transcript by vm.voiceManager.transcript.collectAsState()
    val voiceError by vm.voiceManager.voiceError.collectAsState()
    val consultLoading by vm.consultLoading.collectAsState()
    val consultError by vm.consultError.collectAsState()
    val latest by vm.latestConsultResult.collectAsState()

    var permissionDeniedMsg by remember { mutableStateOf<String?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            permissionDeniedMsg = null
            vm.voiceManager.startListening(language)
        } else {
            permissionDeniedMsg = if (language == "fr") {
                "Autorisation microphone refusée. Activez-la dans les paramètres Android ou écrivez votre message."
            } else {
                "Microphone permission denied. Enable it in settings or type your message below."
            }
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
            if (language == "fr") "Assistant Vocal MEDIRA" else "MEDIRA Voice Assistant",
            style = MaterialTheme.typography.titleLarge
        )

        Card(
            colors = CardDefaults.cardColors(containerColor = MediraDeepNavy),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                AnimatedAudioWaveform(active = isListening || isSpeaking, level = rms)
                Button(
                    onClick = {
                        if (isListening) {
                            vm.voiceManager.stopListening()
                        } else {
                            val hasMic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                            if (hasMic) {
                                permissionDeniedMsg = null
                                vm.voiceManager.startListening(language)
                            } else {
                                permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isListening) Color(0xFFDC2626) else MediraCyan
                    ),
                    modifier = Modifier.size(72.dp)
                ) {
                    Icon(
                        imageVector = if (isListening) Icons.Outlined.MicOff else Icons.Outlined.Mic,
                        contentDescription = "Microphone",
                        tint = if (isListening) Color.White else MediraDeepNavy
                    )
                }
                Text(
                    text = when {
                        isListening -> if (language == "fr") "MEDIRA vous écoute — parlez..." else "MEDIRA is listening..."
                        isSpeaking -> if (language == "fr") "Lecture vocale en cours..." else "Speaking response..."
                        else -> if (language == "fr") "Touchez le micro pour parler (français / anglais)" else "Tap microphone to speak"
                    },
                    color = Color.White
                )
            }
        }

        permissionDeniedMsg?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
        voiceError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
        consultError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }

        OutlinedTextField(
            value = transcript,
            onValueChange = { vm.voiceManager.updateTranscriptDraft(it) },
            label = { Text(if (language == "fr") "Texte reconnu / message" else "Recognized Speech / Message") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
        )

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = { vm.submitConsultation(transcript, "Today", "moderate") },
                enabled = transcript.isNotBlank() && !consultLoading,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    if (consultLoading) {
                        if (language == "fr") "Analyse..." else "Analyzing..."
                    } else {
                        if (language == "fr") "Envoyer à l'IA" else "Send to AI"
                    }
                )
            }
            latest?.reply?.let { reply ->
                OutlinedButton(
                    onClick = {
                        if (isSpeaking) vm.voiceManager.stopSpeaking()
                        else vm.voiceManager.speak(reply, language)
                    },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(if (isSpeaking) Icons.Outlined.Stop else Icons.Outlined.VolumeUp, contentDescription = null)
                    Text(if (isSpeaking) " Stop" else if (language == "fr") " Écouter" else " Speak")
                }
            }
        }

        latest?.let { res ->
            Card(
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(res.reply, modifier = Modifier.padding(16.dp), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

private fun scaleBitmapMax(raw: Bitmap, maxDim: Int): Bitmap {
    if (raw.width <= maxDim && raw.height <= maxDim) return raw
    val ratio = minOf(maxDim.toFloat() / raw.width, maxDim.toFloat() / raw.height)
    val targetW = (raw.width * ratio).toInt().coerceAtLeast(1)
    val targetH = (raw.height * ratio).toInt().coerceAtLeast(1)
    return Bitmap.createScaledBitmap(raw, targetW, targetH, true).also {
        if (it != raw) raw.recycle()
    }
}

private fun decodeOrientedBitmap(file: File): Bitmap? {
    val bmp = BitmapFactory.decodeFile(file.absolutePath) ?: return null
    val exif = runCatching { ExifInterface(file.absolutePath) }.getOrNull() ?: return bmp
    val orientation = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
    val degrees = when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
        else -> 0f
    }
    if (degrees == 0f) return bmp
    val matrix = Matrix().apply { postRotate(degrees) }
    return Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, matrix, true).also {
        if (it != bmp) bmp.recycle()
    }
}
