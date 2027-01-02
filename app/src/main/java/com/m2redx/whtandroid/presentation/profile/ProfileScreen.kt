package com.m2redx.whtandroid.presentation.profile

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.m2redx.whtandroid.R
import com.m2redx.whtandroid.core.designsystem.component.CardSection
import com.m2redx.whtandroid.core.designsystem.component.SymbolBox
import com.m2redx.whtandroid.core.designsystem.component.screenBackground
import com.m2redx.whtandroid.core.designsystem.theme.WhtTheme
import com.m2redx.whtandroid.domain.model.BodyInfo
import com.m2redx.whtandroid.domain.model.Medicine
import com.m2redx.whtandroid.domain.model.NutritionGoal
import com.m2redx.whtandroid.domain.model.PersonalDetails
import com.m2redx.whtandroid.domain.model.Pet
import com.m2redx.whtandroid.domain.model.PetKind
import com.m2redx.whtandroid.domain.model.Profile
import com.m2redx.whtandroid.presentation.DetailHeader
import com.m2redx.whtandroid.presentation.ProfilePicture
import com.m2redx.whtandroid.presentation.pet.PetDialog
import com.m2redx.whtandroid.presentation.pet.label

@Composable
fun ProfileRoute(
    onBack: () -> Unit,
    onPetClick: (Pet) -> Unit,
    onMedicinesClick: () -> Unit,
    onCycleClick: () -> Unit,
    onRhythmClick: () -> Unit,
    onEmergencyCardClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ProfileViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    // The system shows the photos and only hands over the chosen one, so no permission is needed.
    val photoRequest = rememberLauncherForActivityResult(PickVisualMedia()) { uri ->
        if (uri != null) viewModel.setPhoto(uri.toString())
    }
    uiState?.let {
        ProfileScreen(
            uiState = it,
            actions = ProfileActions(
                onNameChange = viewModel::setName,
                onPickPhoto = { photoRequest.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) },
                onRemovePhoto = { viewModel.setPhoto(null) },
                onBodyChange = viewModel::setBody,
                onAddPet = viewModel::addPet,
                onPetClick = onPetClick,
                onMedicinesClick = onMedicinesClick,
                onCycleClick = onCycleClick,
                onRhythmClick = onRhythmClick,
                onEmergencyCardClick = onEmergencyCardClick,
                onDetailsChange = viewModel::setDetails,
                onUseGoal = viewModel::setNutritionGoal,
                onFailureShown = viewModel::onFailureShown,
                onBack = onBack,
            ),
            modifier = modifier,
        )
    }
}

class ProfileActions(
    val onNameChange: (String) -> Unit = {},
    val onPickPhoto: () -> Unit = {},
    val onRemovePhoto: () -> Unit = {},
    val onBodyChange: (BodyInfo) -> Unit = {},
    val onAddPet: (String, PetKind) -> Unit = { _, _ -> },
    val onPetClick: (Pet) -> Unit = {},
    val onMedicinesClick: () -> Unit = {},
    val onCycleClick: () -> Unit = {},
    val onRhythmClick: () -> Unit = {},
    val onEmergencyCardClick: () -> Unit = {},
    val onDetailsChange: (PersonalDetails) -> Unit = {},
    /** Takes over the estimate as the goal for food. */
    val onUseGoal: (NutritionGoal) -> Unit = {},
    val onFailureShown: () -> Unit = {},
    val onBack: () -> Unit = {},
)

@Composable
internal fun ProfileScreen(uiState: ProfileUiState, actions: ProfileActions, modifier: Modifier = Modifier) {
    var isNaming by rememberSaveable { mutableStateOf(false) }
    var isEditingBody by rememberSaveable { mutableStateOf(false) }
    var editing by rememberSaveable { mutableStateOf<DetailsPart?>(null) }
    var isAddingPet by rememberSaveable { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val failedMessage = stringResource(R.string.form_failed)
    LaunchedEffect(uiState.hasFailed) {
        if (uiState.hasFailed) {
            snackbarHostState.showSnackbar(failedMessage)
            actions.onFailureShown()
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .screenBackground(),
        topBar = { DetailHeader(stringResource(R.string.profile_title), details = emptyList(), actions.onBack) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        contentWindowInsets = WindowInsets.safeDrawing,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(22.dp),
            ) {
                CardSection(title = stringResource(R.string.profile_you)) {
                    You(uiState.profile, onNameClick = { isNaming = true }, actions)
                }
                CardSection(title = stringResource(R.string.body_title)) {
                    Body(uiState.body, onEdit = { isEditingBody = true })
                    // Until then every line offers to be filled in.
                    if (uiState.body != BodyInfo()) {
                        TextButton(onClick = { isEditingBody = true }, modifier = Modifier.align(Alignment.End)) {
                            Text(stringResource(R.string.action_edit))
                        }
                    }
                }
                val details = uiState.details
                GoalSection(
                    goal = details.goal,
                    need = uiState.need,
                    current = uiState.nutritionGoal,
                    onEdit = { editing = DetailsPart.GOAL },
                    onUse = actions.onUseGoal,
                )
                EatingSection(details.eating, onEdit = { editing = DetailsPart.EATING })
                RhythmSection(uiState.rhythm, onEdit = actions.onRhythmClick)
                HealthSection(
                    health = details.health,
                    onEdit = { editing = DetailsPart.HEALTH },
                    onShowCard = actions.onEmergencyCardClick,
                )
                CardSection(title = stringResource(R.string.medicine_title)) {
                    LinkRow(medicinesText(uiState.medicines), actions.onMedicinesClick)
                }
                if (uiState.offersCycle) {
                    CardSection(title = stringResource(R.string.cycle_title)) {
                        LinkRow(stringResource(R.string.cycle_profile_body), actions.onCycleClick)
                    }
                }
                CardSection(title = stringResource(R.string.profile_pets)) {
                    if (uiState.pets.isEmpty()) {
                        Text(
                            text = stringResource(R.string.profile_no_pets),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    uiState.pets.forEach { PetRow(it, onClick = { actions.onPetClick(it) }) }
                    TextButton(onClick = { isAddingPet = true }, modifier = Modifier.align(Alignment.End)) {
                        Text(stringResource(R.string.pet_add))
                    }
                }
                Text(
                    text = stringResource(R.string.profile_privacy),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    if (isNaming) {
        NameDialog(
            initial = uiState.profile?.name.orEmpty(),
            onSave = {
                isNaming = false
                actions.onNameChange(it)
            },
            onDismiss = { isNaming = false },
        )
    }
    if (isEditingBody) {
        BodyDialog(
            body = uiState.body,
            onSave = {
                isEditingBody = false
                actions.onBodyChange(it)
            },
            onDismiss = { isEditingBody = false },
        )
    }
    editing?.let { part ->
        val details = uiState.details
        val onDismiss = { editing = null }
        val onSave = { changed: PersonalDetails ->
            editing = null
            actions.onDetailsChange(changed)
        }
        when (part) {
            DetailsPart.GOAL -> BodyGoalDialog(details.goal, { onSave(details.copy(goal = it)) }, onDismiss)
            DetailsPart.EATING -> EatingDialog(details.eating, { onSave(details.copy(eating = it)) }, onDismiss)
            DetailsPart.HEALTH -> HealthInfoDialog(details.health, { onSave(details.copy(health = it)) }, onDismiss)
        }
    }
    if (isAddingPet) {
        PetDialog(
            pet = null,
            onSave = { name, kind ->
                isAddingPet = false
                actions.onAddPet(name, kind)
            },
            onDismiss = { isAddingPet = false },
        )
    }
}

private enum class DetailsPart { GOAL, EATING, HEALTH }

@Composable
private fun You(profile: Profile?, onNameClick: () -> Unit, actions: ProfileActions) {
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
        ProfilePicture(profile?.photoPath, Modifier.size(80.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = profile?.name ?: stringResource(R.string.profile_no_name),
                style = MaterialTheme.typography.titleLarge,
            )
            profile?.email?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        TextButton(onClick = onNameClick) { Text(stringResource(R.string.profile_change_name)) }
        TextButton(onClick = actions.onPickPhoto) { Text(stringResource(R.string.profile_pick_photo)) }
        if (profile?.isOwnPhoto == true) {
            TextButton(onClick = actions.onRemovePhoto) { Text(stringResource(R.string.profile_remove_photo)) }
        }
    }
}

/** What is not known keeps its line, so that it can be filled in later. */
@Composable
private fun Body(body: BodyInfo, onEdit: () -> Unit) {
    if (body == BodyInfo()) {
        Text(
            text = stringResource(R.string.body_none),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    Column {
        InfoRow(R.string.body_gender, body.gender?.let { stringResource(it.label) }, onEdit)
        InfoRow(R.string.body_birth_date, body.birthDate?.toBirthDateText(), onEdit)
        InfoRow(R.string.body_height_label, body.heightCm?.let { stringResource(R.string.body_cm, it) }, onEdit)
        InfoRow(R.string.body_weight_label, body.weightKg?.let { stringResource(R.string.body_kg, it.toWeightText()) }, onEdit)
    }
}

@Composable
private fun LinkRow(text: String, onClick: () -> Unit) = Row(
    modifier = Modifier
        .fillMaxWidth()
        .clip(MaterialTheme.shapes.small)
        .clickable(role = Role.Button, onClick = onClick)
        .heightIn(min = 48.dp),
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    Text(
        text = text,
        modifier = Modifier.weight(1f),
        style = MaterialTheme.typography.bodyLarge,
    )
    Icon(painterResource(R.drawable.ic_next), contentDescription = null)
}

@Composable
private fun medicinesText(medicines: List<Medicine>): String {
    val low = medicines.filter { it.isRunningLow }
    return when {
        medicines.isEmpty() -> stringResource(R.string.medicine_profile_body)
        low.isEmpty() -> medicines.joinToString { it.name }
        else -> stringResource(R.string.medicine_low_names, low.joinToString { it.name })
    }
}

@Composable
private fun PetRow(pet: Pet, onClick: () -> Unit) = Row(
    modifier = Modifier
        .fillMaxWidth()
        .clip(MaterialTheme.shapes.small)
        .clickable(role = Role.Button, onClick = onClick)
        .heightIn(min = 52.dp),
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    SymbolBox(pet.kind.symbol)
    Column(modifier = Modifier.weight(1f)) {
        Text(text = pet.name, style = MaterialTheme.typography.titleMedium)
        Text(
            text = stringResource(pet.kind.label),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    Icon(
        painter = painterResource(R.drawable.ic_next),
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun NameDialog(initial: String, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    var name by rememberSaveable { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.profile_change_name)) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(MAX_NAME_LENGTH) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.profile_field_name)) },
                supportingText = { Text(stringResource(R.string.profile_name_hint)) },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
            )
        },
        confirmButton = { TextButton(onClick = { onSave(name) }) { Text(stringResource(R.string.action_save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

private const val MAX_NAME_LENGTH = 50

@PreviewLightDark
@Composable
private fun ProfilePreview() {
    WhtTheme {
        ProfileScreen(
            uiState = ProfileUiState(
                profile = Profile("Ada Yılmaz", "Ada", email = null, photoPath = null),
                pets = listOf(Pet("p", "Pamuk", PetKind.CAT)),
            ),
            actions = ProfileActions(),
        )
    }
}
