package com.steamcards.ui.duel

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.HighlightOff
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.steamcards.R
import com.steamcards.domain.model.DuelOutcome
import com.steamcards.domain.model.GameCard
import com.steamcards.domain.model.Question
import com.steamcards.domain.model.Rarity
import com.steamcards.domain.rules.DuelEngine
import com.steamcards.ui.components.CoinIcon
import com.steamcards.ui.components.InfoCard
import com.steamcards.ui.components.LoadingState
import com.steamcards.ui.components.SectionLabel
import com.steamcards.ui.components.StockBar
import com.steamcards.ui.theme.AnswerBlue
import com.steamcards.ui.theme.AnswerGreen
import com.steamcards.ui.theme.AnswerOchre
import com.steamcards.ui.theme.AnswerRed
import com.steamcards.ui.theme.SteamCardsTheme

/** Triangle pointe en haut, dessiné à la taille de la boîte. */
private val TriangleShape = GenericShape { size, _ ->
    moveTo(size.width / 2f, 0f)
    lineTo(size.width, size.height)
    lineTo(0f, size.height)
    close()
}

/** Losange : un carré posé sur sa pointe. */
private val DiamondShape = GenericShape { size, _ ->
    moveTo(size.width / 2f, 0f)
    lineTo(size.width, size.height / 2f)
    lineTo(size.width / 2f, size.height)
    lineTo(0f, size.height / 2f)
    close()
}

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

/** Écran du duel sans état : la question en cours, ou l'écran de résultat une fois les 5 questions jouées. */
@Composable
fun DuelScreen(
    uiState: DuelUiState,
    onAnswer: (String) -> Unit,
    onReplay: () -> Unit,
    onBack: () -> Unit,
) {
    val question = uiState.question
    val finalResult = uiState.finalResult
    if (uiState.isLoading) {
        LoadingState()
    } else if (uiState.isTeamInvalid) {
        Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.duel_invalid_team), textAlign = TextAlign.Center)
        }
    } else if (finalResult != null) {
        ResultScreen(
            result = finalResult,
            playerScore = uiState.playerScore,
            computerScore = uiState.computerScore,
            onReplay = onReplay,
            onBack = onBack,
        )
    } else if (question != null) {
        QuestionScreen(uiState = uiState, question = question, onAnswer = onAnswer)
    }
}

/**
 * En haut : l'avancement, les scores, le bandeau de réponse et la question.
 * En bas : les 4 tuiles de réponse. Même technique que l'accueil pour pousser les tuiles en bas
 * tout en gardant le défilement sur les petits écrans.
 */
@Composable
private fun QuestionScreen(uiState: DuelUiState, question: Question, onAnswer: (String) -> Unit) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight)
                .padding(horizontal = 20.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Progress(questionNumber = uiState.questionNumber)
                ScoreBoard(playerScore = uiState.playerScore, computerScore = uiState.computerScore)
                val chosenAnswer = uiState.chosenAnswer
                if (chosenAnswer != null) {
                    AnswerBanner(isCorrect = chosenAnswer == question.correctAnswer, points = question.card.power)
                }
                QuestionCard(question)
            }
            AnswerTiles(
                question = question,
                chosenAnswer = uiState.chosenAnswer,
                onAnswer = onAnswer,
                modifier = Modifier.padding(top = 16.dp),
            )
        }
    }
}

/** « QUESTION 2 / 5 » et 5 barres, dont les 2 premières sont foncées. */
@Composable
private fun Progress(questionNumber: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionLabel(text = stringResource(R.string.duel_question_number, questionNumber, DuelEngine.NB_QUESTIONS))
        StockBar(filled = questionNumber, total = DuelEngine.NB_QUESTIONS, color = MaterialTheme.colorScheme.onSurface)
    }
}

/** Les deux scores côte à côte, en grand. */
@Composable
private fun ScoreBoard(playerScore: Int, computerScore: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        ScoreTile(
            label = stringResource(R.string.duel_player_label),
            labelColor = MaterialTheme.colorScheme.primary,
            score = playerScore,
            modifier = Modifier.weight(1f),
        )
        ScoreTile(
            label = stringResource(R.string.duel_computer_label),
            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
            score = computerScore,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun ScoreTile(label: String, labelColor: Color, score: Int, modifier: Modifier = Modifier) {
    InfoCard(modifier = modifier) {
        Column {
            Text(text = label, color = labelColor, style = MaterialTheme.typography.labelMedium)
            Text(
                text = score.toString(),
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 30.sp,
            )
        }
    }
}

/** Le bandeau qui apparaît après la réponse : vert « Bonne réponse ! +98 » ou rouge « Raté ! ». */
@Composable
private fun AnswerBanner(isCorrect: Boolean, points: Int) {
    var background = MaterialTheme.colorScheme.error
    var textColor = MaterialTheme.colorScheme.onError
    var icon = Icons.Outlined.Close
    var message = stringResource(R.string.duel_wrong)
    if (isCorrect) {
        background = AnswerGreen
        textColor = Color.White
        icon = Icons.Outlined.Check
        message = stringResource(R.string.duel_correct)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(background, RoundedCornerShape(12.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(icon, contentDescription = null, tint = textColor)
        Text(
            text = message,
            color = textColor,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            modifier = Modifier.weight(1f),
        )
        if (isCorrect) {
            Text(
                text = stringResource(R.string.duel_points, points),
                color = textColor,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
            )
        }
    }
}

/** La question et la description du jeu (son nom est remplacé par « _____ »). */
@Composable
private fun QuestionCard(question: Question) {
    var description = question.maskedDescription
    if (description.isBlank()) {
        description = stringResource(R.string.duel_no_description)
    }
    InfoCard(modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.duel_question_prompt), style = MaterialTheme.typography.titleMedium)
        Text(text = description, style = MaterialTheme.typography.bodyLarge)
    }
}

/** Les 4 réponses en grille 2 × 2, comme dans Kahoot : une couleur et une forme par réponse. */
@Composable
private fun AnswerTiles(
    question: Question,
    chosenAnswer: String?,
    onAnswer: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 2 lignes de 2 tuiles : la ligne 0 contient les réponses 0 et 1, la ligne 1 les réponses 2 et 3.
        for (row in 0 until 2) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                for (column in 0 until 2) {
                    val index = row * 2 + column
                    if (index < question.choices.size) {
                        AnswerTile(
                            text = question.choices[index],
                            index = index,
                            isCorrect = question.choices[index] == question.correctAnswer,
                            chosenAnswer = chosenAnswer,
                            onAnswer = onAnswer,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Une tuile de réponse. Avant la réponse : un gros bouton coloré.
 * Après : la bonne réponse reste allumée avec une coche, la réponse choisie (si elle est fausse) garde une croix,
 * les autres s'estompent.
 */
@Composable
private fun AnswerTile(
    text: String,
    index: Int,
    isCorrect: Boolean,
    chosenAnswer: String?,
    onAnswer: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val hasAnswered = chosenAnswer != null
    val isChosen = chosenAnswer == text

    var tileAlpha = 1f
    if (hasAnswered && !isCorrect && !isChosen) {
        tileAlpha = 0.35f
    }
    var borderColor = Color.Transparent
    if (hasAnswered && isCorrect) {
        borderColor = AnswerGreen
    }

    Box(
        modifier = modifier
            .alpha(tileAlpha)
            .border(BorderStroke(4.dp, borderColor), RoundedCornerShape(16.dp)),
    ) {
        Button(
            onClick = { onAnswer(text) },
            enabled = !hasAnswered, // une seule réponse par question
            shape = RoundedCornerShape(16.dp),
            // Même couleur une fois désactivé : sinon Material griserait toutes les tuiles après la réponse.
            colors = ButtonDefaults.buttonColors(
                containerColor = answerColor(index),
                contentColor = Color.White,
                disabledContainerColor = answerColor(index),
                disabledContentColor = Color.White,
            ),
            contentPadding = PaddingValues(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .background(Color.White, answerShape(index)),
                )
                Text(
                    text = text,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 22.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (hasAnswered && isCorrect) {
            ResultBadge(icon = Icons.Outlined.Check, color = AnswerGreen, modifier = Modifier.align(Alignment.TopEnd))
        } else if (isChosen) {
            ResultBadge(icon = Icons.Outlined.Close, color = MaterialTheme.colorScheme.error, modifier = Modifier.align(Alignment.TopEnd))
        }
    }
}

/** Petit rond blanc avec une coche ou une croix, dans le coin de la tuile. */
@Composable
private fun ResultBadge(icon: ImageVector, color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .padding(12.dp)
            .size(32.dp)
            .background(Color.White, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
    }
}

/** Rouge, bleu, ocre, vert : la couleur de chaque tuile, dans l'ordre. */
private fun answerColor(index: Int): Color {
    if (index == 0) {
        return AnswerRed
    }
    if (index == 1) {
        return AnswerBlue
    }
    if (index == 2) {
        return AnswerOchre
    }
    return AnswerGreen
}

/** Triangle, losange, cercle, carré : la forme de chaque tuile (pour la reconnaître même sans les couleurs). */
private fun answerShape(index: Int): Shape {
    if (index == 0) {
        return TriangleShape
    }
    if (index == 1) {
        return DiamondShape
    }
    if (index == 2) {
        return CircleShape
    }
    return RectangleShape
}

/** Fin du duel : le résultat en grand, les deux scores, les pièces gagnées, puis « Rejouer » et « Retour ». */
@Composable
private fun ResultScreen(
    result: DuelFinalResult,
    playerScore: Int,
    computerScore: Int,
    onReplay: () -> Unit,
    onBack: () -> Unit,
) {
    var titleRes = R.string.duel_draw
    var icon = Icons.Outlined.SportsEsports
    if (result.outcome == DuelOutcome.WIN) {
        titleRes = R.string.duel_win
        icon = Icons.Outlined.EmojiEvents
    } else if (result.outcome == DuelOutcome.LOSS) {
        titleRes = R.string.duel_loss
        icon = Icons.Outlined.HighlightOff
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // weight : le résultat occupe tout l'espace au-dessus des deux boutons, centré.
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(104.dp)
                    .background(MaterialTheme.colorScheme.primary, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(52.dp))
            }
            Text(stringResource(titleRes), style = MaterialTheme.typography.displaySmall)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ScoreTile(
                    label = stringResource(R.string.duel_player_label),
                    labelColor = MaterialTheme.colorScheme.primary,
                    score = playerScore,
                    modifier = Modifier.weight(1f),
                )
                ScoreTile(
                    label = stringResource(R.string.duel_computer_label),
                    labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    score = computerScore,
                    modifier = Modifier.weight(1f),
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CoinIcon(size = 30.dp)
                Text(
                    text = stringResource(R.string.duel_coins_earned, result.coinsEarned),
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                )
            }
        }
        Button(
            onClick = onReplay,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
        ) {
            Text(stringResource(R.string.duel_replay))
        }
        OutlinedButton(
            onClick = onBack,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
        ) {
            Text(stringResource(R.string.duel_back))
        }
    }
}

@PreviewLightDark
@Composable
private fun DuelScreenPreview() {
    val card = GameCard(413150, "Stardew Valley", "ConcernedApe", "", 40, Rarity.EPIC, 98, null, null)
    SteamCardsTheme {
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
                    chosenAnswer = "Stardew Valley",
                ),
                onAnswer = {},
                onReplay = {},
                onBack = {},
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun DuelResultPreview() {
    SteamCardsTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            DuelScreen(
                uiState = DuelUiState(
                    isLoading = false,
                    playerScore = 294,
                    computerScore = 160,
                    finalResult = DuelFinalResult(DuelOutcome.WIN, coinsEarned = 150),
                ),
                onAnswer = {},
                onReplay = {},
                onBack = {},
            )
        }
    }
}
