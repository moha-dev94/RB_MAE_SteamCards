package com.ludotheque.ui.duel

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ludotheque.R
import com.ludotheque.domain.model.DuelOutcome
import com.ludotheque.domain.model.GameCard
import com.ludotheque.domain.model.Question
import com.ludotheque.domain.model.Rarity
import com.ludotheque.domain.rules.DuelEngine
import com.ludotheque.ui.components.LoadingState
import com.ludotheque.ui.theme.CorrectGreen
import com.ludotheque.ui.theme.CorrectGreenLight
import com.ludotheque.ui.theme.LudothequeTheme

@Composable
fun DuelRoute(
    onBack: () -> Unit,
    viewModel: DuelViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    DuelScreen(
        uiState = uiState,
        onAnswer = viewModel::onAnswer,
        onReplay = viewModel::onReplay,
        onBack = onBack,
    )
}

/** Écran du duel sans état : scores en haut, question au centre, boîte de dialogue à la fin. */
@Composable
fun DuelScreen(
    uiState: DuelUiState,
    onAnswer: (String) -> Unit,
    onReplay: () -> Unit,
    onBack: () -> Unit,
) {
    when {
        uiState.isLoading -> LoadingState()
        uiState.isTeamInvalid -> Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.duel_invalid_team), textAlign = TextAlign.Center)
        }
        else -> Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            ScoreBoard(uiState)
            uiState.question?.let { question ->
                QuestionCard(question)
                AnswerButtons(question = question, chosenAnswer = uiState.chosenAnswer, onAnswer = onAnswer)
            }
        }
    }
    uiState.finalResult?.let { result ->
        DuelResultDialog(
            result = result,
            playerScore = uiState.playerScore,
            computerScore = uiState.computerScore,
            onReplay = onReplay,
            onBack = onBack,
        )
    }
}

@Composable
private fun ScoreBoard(uiState: DuelUiState) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = stringResource(R.string.duel_question_number, uiState.questionNumber, DuelEngine.QUESTION_COUNT),
            style = MaterialTheme.typography.labelLarge,
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(stringResource(R.string.duel_player_score, uiState.playerScore), style = MaterialTheme.typography.titleLarge)
            Text(stringResource(R.string.duel_computer_score, uiState.computerScore), style = MaterialTheme.typography.titleLarge)
        }
    }
}

/** La description à deviner, présentée comme une fiche. */
@Composable
private fun QuestionCard(question: Question) {
    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.duel_question_prompt), style = MaterialTheme.typography.titleMedium)
            Text(
                text = question.maskedDescription.ifBlank { stringResource(R.string.duel_no_description) },
                style = MaterialTheme.typography.bodyLarge,
            )
        }
    }
}

/** Les 4 propositions. Après une réponse : la bonne passe en vert, la mauvaise choisie en rouge. */
@Composable
private fun AnswerButtons(question: Question, chosenAnswer: String?, onAnswer: (String) -> Unit) {
    val hasAnswered = chosenAnswer != null
    val correctColor = if (isSystemInDarkTheme()) CorrectGreenLight else CorrectGreen
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        question.choices.forEach { choice ->
            val isCorrect = choice == question.correctAnswer
            val isWrongChoice = choice == chosenAnswer && !isCorrect
            when {
                hasAnswered && isCorrect -> FeedbackButton(choice, containerColor = correctColor)
                hasAnswered && isWrongChoice -> FeedbackButton(choice, containerColor = MaterialTheme.colorScheme.error)
                else -> OutlinedButton(
                    onClick = { onAnswer(choice) },
                    enabled = !hasAnswered,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(choice)
                }
            }
        }
    }
}

/** Bouton coloré qui montre le résultat ; il ne fait rien si on appuie dessus. */
@Composable
private fun FeedbackButton(text: String, containerColor: Color) {
    Button(
        onClick = {},
        colors = ButtonDefaults.buttonColors(containerColor = containerColor, contentColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(text)
    }
}

@Composable
private fun DuelResultDialog(
    result: DuelFinalResult,
    playerScore: Int,
    computerScore: Int,
    onReplay: () -> Unit,
    onBack: () -> Unit,
) {
    val titleRes = when (result.outcome) {
        DuelOutcome.WIN -> R.string.duel_win
        DuelOutcome.LOSS -> R.string.duel_loss
        DuelOutcome.DRAW -> R.string.duel_draw
    }
    AlertDialog(
        onDismissRequest = onBack, // toucher à côté de la boîte = « Retour »
        title = { Text(stringResource(titleRes)) },
        text = { Text(stringResource(R.string.duel_result_message, playerScore, computerScore, result.coinsEarned)) },
        confirmButton = { TextButton(onClick = onReplay) { Text(stringResource(R.string.duel_replay)) } },
        dismissButton = { TextButton(onClick = onBack) { Text(stringResource(R.string.duel_back)) } },
    )
}

@PreviewLightDark
@Composable
private fun DuelScreenPreview() {
    val card = GameCard(413150, "Stardew Valley", "ConcernedApe", "", 40, Rarity.EPIC, 98, null, null)
    LudothequeTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            DuelScreen(
                uiState = DuelUiState(
                    isLoading = false,
                    question = Question(
                        card = card,
                        maskedDescription = "Vous héritez de l'ancienne ferme de votre grand-père dans _____.",
                        choices = listOf("Terraria", "Stardew Valley", "Hades", "Celeste"),
                    ),
                    questionNumber = 2,
                    playerScore = 98,
                    computerScore = 75,
                    chosenAnswer = "Terraria",
                ),
                onAnswer = {},
                onReplay = {},
                onBack = {},
            )
        }
    }
}
