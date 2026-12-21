package com.example.ui.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.cloud.UserProfile

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RegistrationScreen(
    initialProfile: UserProfile?,
    defaultFullName: String,
    isBusy: Boolean,
    errorMessage: String?,
    onSubmit: (
        fullName: String,
        age: Int,
        city: String,
        neighborhood: String,
        employmentStatus: String,
        profession: String?,
        maritalStatus: String,
        role: String,
        itTrack: String,
        mathLevel: String,
        physicsLevel: String,
        privacyConsentAccepted: Boolean,
    ) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var fullName by remember(initialProfile, defaultFullName) {
        mutableStateOf(initialProfile?.fullName?.ifBlank { defaultFullName } ?: defaultFullName)
    }
    var ageText by remember(initialProfile) {
        mutableStateOf(initialProfile?.age?.takeIf { it > 0L }?.toString() ?: "")
    }
    var city by remember(initialProfile) {
        mutableStateOf(initialProfile?.city ?: "")
    }
    var neighborhood by remember(initialProfile) {
        mutableStateOf(initialProfile?.neighborhood ?: "")
    }
    var employmentStatus by remember(initialProfile) {
        mutableStateOf(initialProfile?.employmentStatus ?: UserProfile.EMPLOYMENT_NOT_WORKING)
    }
    var profession by remember(initialProfile) {
        mutableStateOf(initialProfile?.profession ?: "")
    }
    var maritalStatus by remember(initialProfile) {
        mutableStateOf(
            initialProfile?.maritalStatus?.takeIf { it in UserProfile.MARITAL_STATUS_OPTIONS }
                ?: UserProfile.MARITAL_SINGLE
        )
    }
    var role by remember(initialProfile) {
        mutableStateOf(initialProfile?.role ?: UserProfile.ROLE_STUDENT)
    }
    var itTrack by remember(initialProfile) {
        mutableStateOf(
            initialProfile?.itTrack?.takeIf { it in UserProfile.IT_TRACK_OPTIONS }
                ?: UserProfile.IT_TRACK_PROGRAMMATION
        )
    }
    var mathLevel by remember(initialProfile) {
        mutableStateOf(
            initialProfile?.mathLevel?.takeIf { it in UserProfile.LEVEL_OPTIONS }
                ?: UserProfile.LEVEL_BEGINNER
        )
    }
    var physicsLevel by remember(initialProfile) {
        mutableStateOf(
            initialProfile?.physicsLevel?.takeIf { it in UserProfile.LEVEL_OPTIONS }
                ?: UserProfile.LEVEL_BEGINNER
        )
    }
    var privacyConsentAccepted by remember(initialProfile) {
        mutableStateOf(initialProfile?.privacyConsentAccepted ?: false)
    }
    var localValidationError by remember { mutableStateOf<String?>(null) }

    val parsedAge = ageText.trim().toIntOrNull()
    val isEmployed = employmentStatus == UserProfile.EMPLOYMENT_EMPLOYED

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter,
    ) {
        val isTwoColumn = maxWidth >= 560.dp
        Column(
            modifier = Modifier
                .widthIn(max = if (isTwoColumn) 780.dp else 520.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = if (isTwoColumn) 28.dp else 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Top header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Inscription participant",
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "Informatique · Mathématiques · Physique",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                IconButton(
                    onClick = onSignOut,
                    modifier = Modifier.testTag("registration_sign_out_btn"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = "Se déconnecter",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Privacy badge
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "Vos informations personnelles restent privées dans votre espace sécurisé. Seul votre nom et votre rôle apparaissent en classe.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }

            // Form card
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // Role selection
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SectionLabel(icon = Icons.Rounded.School, text = "Votre rôle *")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = role == UserProfile.ROLE_STUDENT,
                                onClick = { role = UserProfile.ROLE_STUDENT },
                                label = { Text("Élève") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                ),
                                modifier = Modifier.testTag("reg_role_student"),
                            )
                            FilterChip(
                                selected = role == UserProfile.ROLE_TEACHER,
                                onClick = { role = UserProfile.ROLE_TEACHER },
                                label = { Text("Enseignant") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.secondary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onSecondary,
                                ),
                                modifier = Modifier.testTag("reg_role_teacher"),
                            )
                        }
                    }

                    if (isTwoColumn) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            OutlinedTextField(
                                value = fullName,
                                onValueChange = {
                                    fullName = it
                                    localValidationError = null
                                },
                                label = { Text("Nom complet *") },
                                placeholder = { Text("Ex. Amadou Diallo") },
                                leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(2f)
                                    .testTag("reg_full_name_input"),
                            )
                            OutlinedTextField(
                                value = ageText,
                                onValueChange = { value ->
                                    if (value.all { it.isDigit() } && value.length <= 3) {
                                        ageText = value
                                        localValidationError = null
                                    }
                                },
                                label = { Text("Âge *") },
                                placeholder = { Text("Ex. 22") },
                                leadingIcon = { Icon(Icons.Rounded.Badge, contentDescription = null) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("reg_age_input"),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            OutlinedTextField(
                                value = city,
                                onValueChange = {
                                    city = it
                                    localValidationError = null
                                },
                                label = { Text("Lieu (ville / commune) *") },
                                placeholder = { Text("Ex. Dakar, Lyon, Abidjan…") },
                                leadingIcon = { Icon(Icons.Rounded.LocationCity, contentDescription = null) },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("reg_city_input"),
                            )
                            OutlinedTextField(
                                value = neighborhood,
                                onValueChange = {
                                    neighborhood = it
                                    localValidationError = null
                                },
                                label = { Text("Quartier *") },
                                placeholder = { Text("Ex. Mermoz, Bellecour, Cocody…") },
                                leadingIcon = { Icon(Icons.Rounded.LocationCity, contentDescription = null) },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("reg_neighborhood_input"),
                            )
                        }
                    } else {
                        // Full name
                        OutlinedTextField(
                            value = fullName,
                            onValueChange = {
                                fullName = it
                                localValidationError = null
                            },
                            label = { Text("Nom complet *") },
                            placeholder = { Text("Ex. Amadou Diallo") },
                            leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("reg_full_name_input"),
                        )

                        // Age
                        OutlinedTextField(
                            value = ageText,
                            onValueChange = { value ->
                                if (value.all { it.isDigit() } && value.length <= 3) {
                                    ageText = value
                                    localValidationError = null
                                }
                            },
                            label = { Text("Âge *") },
                            placeholder = { Text("Ex. 22") },
                            leadingIcon = { Icon(Icons.Rounded.Badge, contentDescription = null) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("reg_age_input"),
                        )

                        // City / Location
                        OutlinedTextField(
                            value = city,
                            onValueChange = {
                                city = it
                                localValidationError = null
                            },
                            label = { Text("Lieu (ville / commune) *") },
                            placeholder = { Text("Ex. Dakar, Lyon, Abidjan…") },
                            leadingIcon = { Icon(Icons.Rounded.LocationCity, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("reg_city_input"),
                        )

                        // Neighborhood
                        OutlinedTextField(
                            value = neighborhood,
                            onValueChange = {
                                neighborhood = it
                                localValidationError = null
                            },
                            label = { Text("Quartier *") },
                            placeholder = { Text("Ex. Mermoz, Bellecour, Cocody…") },
                            leadingIcon = { Icon(Icons.Rounded.LocationCity, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("reg_neighborhood_input"),
                        )
                    }

                    // Employment status & conditional profession
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionLabel(icon = Icons.Rounded.WorkOutline, text = "Situation professionnelle *")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = !isEmployed,
                                onClick = {
                                    employmentStatus = UserProfile.EMPLOYMENT_NOT_WORKING
                                    localValidationError = null
                                },
                                label = { Text("Sans emploi / Étudiant") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                ),
                                modifier = Modifier.testTag("reg_not_working_chip"),
                            )
                            FilterChip(
                                selected = isEmployed,
                                onClick = {
                                    employmentStatus = UserProfile.EMPLOYMENT_EMPLOYED
                                    localValidationError = null
                                },
                                label = { Text("Je travaille") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                ),
                                modifier = Modifier.testTag("reg_employed_chip"),
                            )
                        }

                        if (isEmployed) {
                            OutlinedTextField(
                                value = profession,
                                onValueChange = {
                                    profession = it
                                    localValidationError = null
                                },
                                label = { Text("Profession *") },
                                placeholder = { Text("Ex. Technicien réseau, Comptable…") },
                                leadingIcon = { Icon(Icons.Rounded.WorkOutline, contentDescription = null) },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("reg_profession_input"),
                            )
                        }
                    }

                    // Marital status
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SectionLabel(icon = Icons.Rounded.FavoriteBorder, text = "Situation matrimoniale *")
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            UserProfile.MARITAL_STATUS_OPTIONS.forEach { option ->
                                FilterChip(
                                    selected = maritalStatus == option,
                                    onClick = { maritalStatus = option },
                                    label = { Text(option) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                    ),
                                    modifier = Modifier.testTag("reg_marital_$option"),
                                )
                            }
                        }
                    }

                    // IT Specialization Track
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SectionLabel(icon = Icons.Rounded.Security, text = "Spécialité Informatique *")
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            UserProfile.IT_TRACK_OPTIONS.forEach { option ->
                                FilterChip(
                                    selected = itTrack == option,
                                    onClick = { itTrack = option },
                                    label = { Text(option) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    ),
                                    modifier = Modifier.testTag("reg_it_track_$option"),
                                )
                            }
                        }
                    }

                    // Math level
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SectionLabel(icon = Icons.Rounded.School, text = "Niveau en Mathématiques *")
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            UserProfile.LEVEL_OPTIONS.forEach { option ->
                                FilterChip(
                                    selected = mathLevel == option,
                                    onClick = { mathLevel = option },
                                    label = { Text(option) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                    ),
                                    modifier = Modifier.testTag("reg_math_level_$option"),
                                )
                            }
                        }
                    }

                    // Physics level
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SectionLabel(icon = Icons.Rounded.School, text = "Niveau en Physique *")
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            UserProfile.LEVEL_OPTIONS.forEach { option ->
                                FilterChip(
                                    selected = physicsLevel == option,
                                    onClick = { physicsLevel = option },
                                    label = { Text(option) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.secondary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onSecondary,
                                    ),
                                    modifier = Modifier.testTag("reg_physics_level_$option"),
                                )
                            }
                        }
                    }
                    // Privacy consent
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        ) {
                            Checkbox(
                                checked = privacyConsentAccepted,
                                onCheckedChange = {
                                    privacyConsentAccepted = it
                                    localValidationError = null
                                },
                                modifier = Modifier.testTag("reg_privacy_checkbox"),
                            )
                            Text(
                                text = "J’accepte que mes informations personnelles (nom, âge, lieu, quartier, profession, situation matrimoniale et niveaux) soient enregistrées de manière sécurisée pour la gestion pédagogique Savoir.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }

            // Errors
            val visibleError = localValidationError ?: errorMessage
            if (!visibleError.isNullOrBlank()) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = visibleError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            Button(
                onClick = {
                    val trimmedName = fullName.trim()
                    val trimmedCity = city.trim()
                    val trimmedNeighborhood = neighborhood.trim()
                    val trimmedProf = profession.trim()
                    when {
                        trimmedName.length < 2 ->
                            localValidationError = "Veuillez renseigner votre nom complet (min. 2 caractères)."
                        parsedAge == null || parsedAge !in 10..110 ->
                            localValidationError = "Veuillez saisir un âge valide (entre 10 et 110 ans)."
                        trimmedCity.length < 2 ->
                            localValidationError = "Veuillez indiquer votre lieu (ville / commune)."
                        trimmedNeighborhood.length < 2 ->
                            localValidationError = "Veuillez indiquer votre quartier."
                        isEmployed && trimmedProf.length < 2 ->
                            localValidationError = "Veuillez renseigner votre profession puisque vous travaillez."
                        !privacyConsentAccepted ->
                            localValidationError = "Veuillez accepter la politique de confidentialité pour finaliser votre inscription."
                        else -> {
                            localValidationError = null
                            onSubmit(
                                trimmedName,
                                parsedAge,
                                trimmedCity,
                                trimmedNeighborhood,
                                employmentStatus,
                                if (isEmployed) trimmedProf else null,
                                maritalStatus,
                                role,
                                itTrack,
                                mathLevel,
                                physicsLevel,
                                privacyConsentAccepted,
                            )
                        }
                    }
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("reg_submit_btn"),
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.5.dp,
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Enregistrement…", style = MaterialTheme.typography.labelLarge)
                } else {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Valider mon inscription", style = MaterialTheme.typography.labelLarge)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun SectionLabel(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
