package pl.michakrzycha.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pl.michakrzycha.app.data.DailyGoals

private val Forest = Color(0xFF17251F)
private val ForestCard = Color(0xFF263B31)
private val Mint = Color(0xFF65D69A)
private val Pale = Color(0xFFD1E6D8)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Forest
                ) {
                    MichaKrzychaHome()
                }
            }
        }
    }
}

@Composable
private fun MichaKrzychaHome() {
    var goals by remember { mutableStateOf(DailyGoals()) }
    var showGoalEditor by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Forest)
            .verticalScroll(rememberScrollState())
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = "🥗 Micha Krzycha",
                color = Color.White,
                fontSize = 27.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Twoje jedzenie. Twoje cele. Twoja kontrola.",
                color = Pale,
                fontSize = 13.sp
            )
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = ForestCard),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(Modifier.padding(18.dp)) {
                Text("Dzisiejsze kalorie", color = Pale, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(8.dp))
                Text("0 / ${goals.caloriesKcal} kcal", color = Color.White, fontSize = 29.sp, fontWeight = FontWeight.Bold)
                Text("Pozostało ${goals.caloriesKcal} kcal · 100% celu", color = Mint, fontSize = 13.sp)
            }
        }

        Text("Dzienne cele", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            GoalCard("Białko", "${goals.proteinGrams.toInt()} g", Modifier.weight(1f))
            GoalCard("Tłuszcze", "${goals.fatGrams.toInt()} g", Modifier.weight(1f))
            GoalCard("Węgle", "${goals.carbohydratesGrams.toInt()} g", Modifier.weight(1f))
        }

        Button(
            onClick = { showGoalEditor = !showGoalEditor },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (showGoalEditor) "Zamknij ustawienia celów" else "Ustaw własne cele")
        }

        if (showGoalEditor) {
            GoalEditor(goals = goals, onSave = { goals = it; showGoalEditor = false })
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = ForestCard),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Dzisiejsze posiłki", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                MealLine("🍳", "Śniadanie")
                MealLine("🍗", "Obiad")
                MealLine("🥗", "Kolacja")
                MealLine("🥛", "Przekąski")
                Text(
                    "Dodawanie produktów i wyliczanie spożycia – kolejne etapy rozwoju.",
                    color = Pale,
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
private fun GoalCard(title: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = ForestCard),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(Modifier.padding(11.dp)) {
            Text(title, color = Pale, fontSize = 11.sp)
            Text(value, color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun MealLine(emoji: String, title: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("$emoji  $title", color = Pale)
        Text("0 kcal", color = Color.White)
    }
}

@Composable
private fun GoalEditor(goals: DailyGoals, onSave: (DailyGoals) -> Unit) {
    var calories by remember(goals) { mutableStateOf(goals.caloriesKcal.toString()) }
    var protein by remember(goals) { mutableStateOf(goals.proteinGrams.toString()) }
    var fat by remember(goals) { mutableStateOf(goals.fatGrams.toString()) }
    var carbs by remember(goals) { mutableStateOf(goals.carbohydratesGrams.toString()) }
    var error by remember { mutableStateOf<String?>(null) }

    Card(
        colors = CardDefaults.cardColors(containerColor = ForestCard),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Text("Twoje dzienne limity", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            GoalInput("Kalorie (kcal)", calories) { calories = it }
            GoalInput("Białko (g)", protein) { protein = it }
            GoalInput("Tłuszcze (g)", fat) { fat = it }
            GoalInput("Węglowodany (g)", carbs) { carbs = it }
            error?.let { Text(it, color = Color(0xFFFF8A80), fontSize = 12.sp) }
            Button(
                onClick = {
                    val c = calories.toIntOrNull()
                    val p = protein.replace(',', '.').toDoubleOrNull()
                    val f = fat.replace(',', '.').toDoubleOrNull()
                    val h = carbs.replace(',', '.').toDoubleOrNull()
                    if (c == null || p == null || f == null || h == null ||
                        c <= 0 || p <= 0 || f <= 0 || h <= 0
                    ) {
                        error = "Wpisz poprawne wartości większe od zera."
                    } else {
                        onSave(DailyGoals(c, p, f, h))
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Zapisz cele")
            }
        }
    }
}

@Composable
private fun GoalInput(label: String, value: String, onValueChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true
    )
}
