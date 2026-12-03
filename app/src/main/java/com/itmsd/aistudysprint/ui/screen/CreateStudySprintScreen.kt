package com.itmsd.aistudysprint.ui.screen

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.itmsd.aistudysprint.R
import com.itmsd.aistudysprint.ui.theme.AIStudySprintTheme
import com.itmsd.aistudysprint.ui.viewmodel.StudySprintUiState
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class DifficultyLevel(@StringRes val labelRes: Int) {
    EASY(R.string.difficulty_easy),
    MEDIUM(R.string.difficulty_medium),
    HARD(R.string.difficulty_hard)
}

/**
 * Validated user input collected from CreateStudySprintScreen.
 */
data class StudySprintFormInput(
    val subjectName: String,
    val examDateMillis: Long,
    val topicsToReview: String,
    val availableHoursPerDay: Double,
    val difficultyLevel: DifficultyLevel
)

/**
 * Screen for configuring a new exam study sprint before AI plan generation.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateStudySprintScreen(
    modifier: Modifier = Modifier,
    uiState: StudySprintUiState = StudySprintUiState.Idle,
    onBackClick: () -> Unit = {},
    onGenerateStudyPlan: (StudySprintFormInput) -> Unit = {},
    onRetryClick: () -> Unit = {},
    onClearError: () -> Unit = {}
) {
    var subjectName by rememberSaveable { mutableStateOf("") }
    var selectedExamDateMillis by rememberSaveable { mutableStateOf<Long?>(null) }
    var topicsToReview by rememberSaveable { mutableStateOf("") }
    var availableHoursInput by rememberSaveable { mutableStateOf("") }
    var selectedDifficulty by rememberSaveable { mutableStateOf<DifficultyLevel?>(null) }

    var hasAttemptedSubmit by rememberSaveable { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var difficultyMenuExpanded by remember { mutableStateOf(false) }

    val isLoading = uiState is StudySprintUiState.Loading

    val parsedHours = availableHoursInput.trim().toDoubleOrNull()

    val subjectErrorRes = if (hasAttemptedSubmit && subjectName.isBlank()) {
        R.string.error_subject_required
    } else {
        null
    }
    val examDateErrorRes = if (hasAttemptedSubmit && selectedExamDateMillis == null) {
        R.string.error_exam_date_required
    } else {
        null
    }
    val topicsErrorRes = if (hasAttemptedSubmit && topicsToReview.isBlank()) {
        R.string.error_topics_required
    } else {
        null
    }
    val hoursErrorRes = if (hasAttemptedSubmit) {
        when {
            availableHoursInput.isBlank() -> R.string.error_hours_required
            parsedHours == null || parsedHours <= 0.0 || parsedHours > 24.0 ->
                R.string.error_hours_invalid
            else -> null
        }
    } else {
        null
    }
    val difficultyErrorRes = if (hasAttemptedSubmit && selectedDifficulty == null) {
        R.string.error_difficulty_required
    } else {
        null
    }

    val hasAnyError = subjectErrorRes != null ||
        examDateErrorRes != null ||
        topicsErrorRes != null ||
        hoursErrorRes != null ||
        difficultyErrorRes != null

    val formattedExamDate = remember(selectedExamDateMillis) {
        selectedExamDateMillis?.let { formatUtcMillisToDisplayDate(it) }.orEmpty()
    }

    if (showDatePicker) {
        ExamDatePickerDialog(
            initialSelectedDateMillis = selectedExamDateMillis,
            onDateSelected = { millis ->
                selectedExamDateMillis = millis
                onClearError()
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false }
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CreateStudySprintTopBar(onBackClick = onBackClick)
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                SprintSetupIntroCard()

                ExamDetailsCard(
                    subjectName = subjectName,
                    onSubjectNameChange = {
                        subjectName = it
                        onClearError()
                    },
                    subjectErrorRes = subjectErrorRes,
                    formattedExamDate = formattedExamDate,
                    onOpenDatePicker = { if (!isLoading) showDatePicker = true },
                    examDateErrorRes = examDateErrorRes,
                    topicsToReview = topicsToReview,
                    onTopicsToReviewChange = {
                        topicsToReview = it
                        onClearError()
                    },
                    topicsErrorRes = topicsErrorRes
                )

                StudyPreferencesCard(
                    availableHoursInput = availableHoursInput,
                    onAvailableHoursChange = { raw ->
                        availableHoursInput = sanitizeDecimalInput(raw)
                        onClearError()
                    },
                    hoursErrorRes = hoursErrorRes,
                    selectedDifficulty = selectedDifficulty,
                    difficultyMenuExpanded = difficultyMenuExpanded,
                    onExpandedChange = { if (!isLoading) difficultyMenuExpanded = it },
                    onDifficultySelected = { level ->
                        selectedDifficulty = level
                        difficultyMenuExpanded = false
                        onClearError()
                    },
                    difficultyErrorRes = difficultyErrorRes
                )

                if (hasAttemptedSubmit && hasAnyError) {
                    ValidationFeedbackCard(
                        message = stringResource(R.string.validation_summary_missing),
                        isError = true
                    )
                }

                when (uiState) {
                    is StudySprintUiState.Loading -> {
                        GeneratingLoadingCard()
                    }
                    is StudySprintUiState.Error -> {
                        GenerationErrorCard(
                            message = uiState.message,
                            onRetryClick = onRetryClick
                        )
                    }
                    else -> Unit
                }

                Button(
                    onClick = {
                        hasAttemptedSubmit = true
                        val validHours = availableHoursInput.trim().toDoubleOrNull()
                        val dateMillis = selectedExamDateMillis
                        val difficulty = selectedDifficulty
                        val allValid = subjectName.isNotBlank() &&
                            dateMillis != null &&
                            topicsToReview.isNotBlank() &&
                            validHours != null &&
                            validHours > 0.0 &&
                            validHours <= 24.0 &&
                            difficulty != null

                        if (allValid) {
                            onGenerateStudyPlan(
                                StudySprintFormInput(
                                    subjectName = subjectName.trim(),
                                    examDateMillis = dateMillis,
                                    topicsToReview = topicsToReview.trim(),
                                    availableHoursPerDay = validHours,
                                    difficultyLevel = difficulty
                                )
                            )
                        }
                    },
                    enabled = !isLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp),
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.generating_study_plan),
                            style = MaterialTheme.typography.labelLarge
                        )
                    } else {
                        Icon(
                            painter = painterResource(R.drawable.ic_academic_cap),
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.cta_generate_study_plan),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateStudySprintTopBar(onBackClick: () -> Unit) {
    TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            titleContentColor = MaterialTheme.colorScheme.onBackground,
            navigationIconContentColor = MaterialTheme.colorScheme.primary
        ),
        navigationIcon = {
            IconButton(
                onClick = onBackClick,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_back),
                    contentDescription = stringResource(R.string.cd_navigate_back),
                    modifier = Modifier.size(24.dp)
                )
            }
        },
        title = {
            Text(
                text = stringResource(R.string.create_sprint_title),
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    )
}

@Composable
private fun SprintSetupIntroCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(R.drawable.ic_study_plans),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = stringResource(R.string.create_sprint_intro_title),
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = stringResource(R.string.create_sprint_intro_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                )
            }
        }
    }
}

@Composable
private fun ExamDetailsCard(
    subjectName: String,
    onSubjectNameChange: (String) -> Unit,
    @StringRes subjectErrorRes: Int?,
    formattedExamDate: String,
    onOpenDatePicker: () -> Unit,
    @StringRes examDateErrorRes: Int?,
    topicsToReview: String,
    onTopicsToReviewChange: (String) -> Unit,
    @StringRes topicsErrorRes: Int?
) {
    val dateFieldInteractionSource = remember { MutableInteractionSource() }
    LaunchedEffect(dateFieldInteractionSource) {
        dateFieldInteractionSource.interactions.collect { interaction ->
            if (interaction is PressInteraction.Release) {
                onOpenDatePicker()
            }
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = stringResource(R.string.section_exam_details),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )

            OutlinedTextField(
                value = subjectName,
                onValueChange = onSubjectNameChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.label_subject_name)) },
                placeholder = { Text(stringResource(R.string.placeholder_subject_name)) },
                singleLine = true,
                isError = subjectErrorRes != null,
                supportingText = subjectErrorRes?.let { resId ->
                    { Text(text = stringResource(resId)) }
                },
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next
                ),
                shape = RoundedCornerShape(14.dp),
                colors = sprintTextFieldColors()
            )

            OutlinedTextField(
                value = formattedExamDate,
                onValueChange = {},
                modifier = Modifier.fillMaxWidth(),
                readOnly = true,
                singleLine = true,
                interactionSource = dateFieldInteractionSource,
                label = { Text(stringResource(R.string.label_exam_date)) },
                placeholder = { Text(stringResource(R.string.placeholder_exam_date)) },
                trailingIcon = {
                    IconButton(
                        onClick = onOpenDatePicker,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_calendar),
                            contentDescription = stringResource(R.string.cd_select_exam_date),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                },
                isError = examDateErrorRes != null,
                supportingText = examDateErrorRes?.let { resId ->
                    { Text(text = stringResource(resId)) }
                },
                shape = RoundedCornerShape(14.dp),
                colors = sprintTextFieldColors()
            )

            OutlinedTextField(
                value = topicsToReview,
                onValueChange = onTopicsToReviewChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.label_topics_to_review)) },
                placeholder = { Text(stringResource(R.string.placeholder_topics_to_review)) },
                singleLine = false,
                minLines = 3,
                maxLines = 6,
                isError = topicsErrorRes != null,
                supportingText = topicsErrorRes?.let { resId ->
                    { Text(text = stringResource(resId)) }
                },
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences
                ),
                shape = RoundedCornerShape(14.dp),
                colors = sprintTextFieldColors()
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StudyPreferencesCard(
    availableHoursInput: String,
    onAvailableHoursChange: (String) -> Unit,
    @StringRes hoursErrorRes: Int?,
    selectedDifficulty: DifficultyLevel?,
    difficultyMenuExpanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onDifficultySelected: (DifficultyLevel) -> Unit,
    @StringRes difficultyErrorRes: Int?
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = stringResource(R.string.section_study_preferences),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )

            OutlinedTextField(
                value = availableHoursInput,
                onValueChange = onAvailableHoursChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.label_available_hours)) },
                placeholder = { Text(stringResource(R.string.placeholder_available_hours)) },
                suffix = { Text(stringResource(R.string.suffix_hours_per_day)) },
                singleLine = true,
                isError = hoursErrorRes != null,
                supportingText = hoursErrorRes?.let { resId ->
                    { Text(text = stringResource(resId)) }
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Done
                ),
                shape = RoundedCornerShape(14.dp),
                colors = sprintTextFieldColors()
            )

            ExposedDropdownMenuBox(
                expanded = difficultyMenuExpanded,
                onExpandedChange = onExpandedChange,
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = selectedDifficulty?.let { stringResource(it.labelRes) }.orEmpty(),
                    onValueChange = {},
                    modifier = Modifier
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        .fillMaxWidth(),
                    readOnly = true,
                    singleLine = true,
                    label = { Text(stringResource(R.string.label_difficulty_level)) },
                    placeholder = { Text(stringResource(R.string.placeholder_difficulty_level)) },
                    trailingIcon = {
                        ExposedDropdownMenuDefaults.TrailingIcon(
                            expanded = difficultyMenuExpanded
                        )
                    },
                    isError = difficultyErrorRes != null,
                    supportingText = difficultyErrorRes?.let { resId ->
                        { Text(text = stringResource(resId)) }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = sprintTextFieldColors()
                )

                ExposedDropdownMenu(
                    expanded = difficultyMenuExpanded,
                    onDismissRequest = { onExpandedChange(false) }
                ) {
                    DifficultyLevel.entries.forEach { level ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = stringResource(level.labelRes),
                                    style = MaterialTheme.typography.bodyLarge
                                )
                            },
                            onClick = { onDifficultySelected(level) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ValidationFeedbackCard(
    message: String,
    isError: Boolean
) {
    val containerColor = if (isError) {
        MaterialTheme.colorScheme.errorContainer
    } else {
        MaterialTheme.colorScheme.primaryContainer
    }
    val contentColor = if (isError) {
        MaterialTheme.colorScheme.onErrorContainer
    } else {
        MaterialTheme.colorScheme.onPrimaryContainer
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = containerColor,
            contentColor = contentColor
        )
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
        )
    }
}

@Composable
private fun GeneratingLoadingCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(28.dp),
                strokeWidth = 3.dp,
                color = MaterialTheme.colorScheme.primary
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = stringResource(R.string.generating_study_plan),
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = stringResource(R.string.generating_study_plan_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                )
            }
        }
    }
}

@Composable
private fun GenerationErrorCard(
    message: String,
    onRetryClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(R.string.error_generation_title),
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium
            )
            Button(
                onClick = onRetryClick,
                modifier = Modifier.heightIn(min = 48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                )
            ) {
                Text(
                    text = stringResource(R.string.action_retry),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExamDatePickerDialog(
    initialSelectedDateMillis: Long?,
    onDateSelected: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val todayStartUtcMillis = remember {
        LocalDate.now().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    }
    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = initialSelectedDateMillis ?: todayStartUtcMillis,
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                return utcTimeMillis >= todayStartUtcMillis
            }
        }
    )

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    datePickerState.selectedDateMillis?.let(onDateSelected)
                },
                enabled = datePickerState.selectedDateMillis != null,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(stringResource(R.string.date_picker_confirm))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(stringResource(R.string.date_picker_cancel))
            }
        }
    ) {
        DatePicker(state = datePickerState)
    }
}

@Composable
private fun sprintTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = MaterialTheme.colorScheme.primary,
    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
    focusedLabelColor = MaterialTheme.colorScheme.primary,
    unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
    focusedContainerColor = MaterialTheme.colorScheme.surface,
    unfocusedContainerColor = MaterialTheme.colorScheme.surface
)

private fun sanitizeDecimalInput(input: String): String {
    var hasDecimalPoint = false
    val builder = StringBuilder()
    for (ch in input) {
        when {
            ch.isDigit() -> builder.append(ch)
            ch == '.' && !hasDecimalPoint -> {
                if (builder.isEmpty()) {
                    builder.append('0')
                }
                builder.append('.')
                hasDecimalPoint = true
            }
        }
    }
    return builder.toString()
}

private fun formatUtcMillisToDisplayDate(utcMillis: Long): String {
    val date = Instant.ofEpochMilli(utcMillis).atZone(ZoneOffset.UTC).toLocalDate()
    return date.format(DateTimeFormatter.ofPattern("MMM dd, yyyy", Locale.getDefault()))
}

@Preview(showBackground = true)
@Composable
private fun CreateStudySprintScreenPreview() {
    AIStudySprintTheme {
        CreateStudySprintScreen()
    }
}
