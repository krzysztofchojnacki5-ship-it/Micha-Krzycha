package pl.michakrzycha.app

import android.os.Bundle
import android.graphics.BitmapFactory
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pl.michakrzycha.app.data.DraftMealOperations
import pl.michakrzycha.app.data.HistoryProductSummary
import pl.michakrzycha.app.data.HistoryProductSummaryCalculator
import pl.michakrzycha.app.data.MealServingScaler
import pl.michakrzycha.app.data.QuickAddAmountResolver
import pl.michakrzycha.app.data.QuickAmountPresetCatalog
import pl.michakrzycha.app.data.QuickProductSuggestionPolicy
import pl.michakrzycha.app.data.QuickMealSuggestionRows
import pl.michakrzycha.app.data.PopularMealTemplateRanker
import pl.michakrzycha.app.data.ProductSearchPolicy
import pl.michakrzycha.app.data.SandwichAddOnCatalog
import pl.michakrzycha.app.data.MealQuantityAdjustmentPolicy
import pl.michakrzycha.app.data.RecentAmountCache
import pl.michakrzycha.app.data.HouseholdMeasureCatalog
import pl.michakrzycha.app.data.DailyGoals
import pl.michakrzycha.app.data.DailyNutritionCalculator
import pl.michakrzycha.app.data.DailyMineralCalculator
import pl.michakrzycha.app.data.MealNutritionBreakdown
import pl.michakrzycha.app.data.NutrientStatus
import pl.michakrzycha.app.data.FoodCatalogSeeder
import pl.michakrzycha.app.data.FoodCatalogGroup
import pl.michakrzycha.app.data.FoodCatalogGroups
import pl.michakrzycha.app.data.FoodRetailer
import pl.michakrzycha.app.data.FoodDatabaseHelper
import pl.michakrzycha.app.data.FoodEntry
import pl.michakrzycha.app.data.FoodProduct
import pl.michakrzycha.app.data.FoodBenefitCategory
import pl.michakrzycha.app.data.FoodBenefitCategories
import pl.michakrzycha.app.data.FoodNutrientProfile
import pl.michakrzycha.app.data.FoodPortionCalculator
import pl.michakrzycha.app.data.FoodCsvImporter
import pl.michakrzycha.app.data.NutritionBasis
import pl.michakrzycha.app.data.MealType
import pl.michakrzycha.app.data.NutritionTotals
import pl.michakrzycha.app.data.NutritionHistoryCalculator
import pl.michakrzycha.app.data.NutritionHistorySummary
import pl.michakrzycha.app.data.DailyHistoryPoint
import pl.michakrzycha.app.data.SavedFoodPortion
import pl.michakrzycha.app.data.SavedMealTemplate
import pl.michakrzycha.app.data.MealTemplateCsvTransfer
import pl.michakrzycha.app.data.MealIngredientSuggestionEngine
import pl.michakrzycha.app.data.OpenFoodFactsClient
import pl.michakrzycha.app.data.FoodSearchCache
import pl.michakrzycha.app.data.FoodBarcodeValidator
import pl.michakrzycha.app.data.FoodProductSearchRanking
import pl.michakrzycha.app.data.MealPhotoInputProcessor
import pl.michakrzycha.app.data.MealPhotoOnDeviceLabeler
import pl.michakrzycha.app.data.MealPhotoVisualLabel
import pl.michakrzycha.app.data.MealPhotoPreparationResult
import pl.michakrzycha.app.data.PreparedMealPhoto
import pl.michakrzycha.app.data.UserProfile
import pl.michakrzycha.app.data.BodyWeightEntry
import pl.michakrzycha.app.data.BodyWeightTrendCalculator
import pl.michakrzycha.app.data.BiologicalSex
import pl.michakrzycha.app.data.ActivityLevel
import pl.michakrzycha.app.data.NutritionGoal
import java.util.UUID
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning

private val Forest = Color(0xFF17251F)
private val ForestCard = Color(0xFF263B31)
private val Mint = Color(0xFF65D69A)
private val Pale = Color(0xFFD1E6D8)

class MainActivity : ComponentActivity() {
    private lateinit var foodDatabase: FoodDatabaseHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        FoodSearchCache.attach(applicationContext)
        foodDatabase = FoodDatabaseHelper(this)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Mint,
                    onPrimary = Forest,
                    background = Forest,
                    surface = ForestCard,
                    onSurface = Color.White,
                    onSurfaceVariant = Pale,
                    outline = Pale
                )
            ) {
                Surface(Modifier.fillMaxSize(), color = Forest) {
                    MichaKrzychaHome(foodDatabase)
                }
            }
        }
    }

    override fun onDestroy() {
        if (::foodDatabase.isInitialized) foodDatabase.close()
        super.onDestroy()
    }
}

private data class InitialScreenData(
    val goals: DailyGoals,
    val profile: UserProfile,
    val hasSavedProfile: Boolean,
    val bodyWeightEntries: List<BodyWeightEntry>,
    val products: List<FoodProduct>,
    val mealTemplates: List<SavedMealTemplate>
)

@Composable
private fun MichaKrzychaHome(database: FoodDatabaseHelper) {
    var goals by remember { mutableStateOf(DailyGoals()) }
    var userProfile by remember { mutableStateOf(UserProfile()) }
    var hasSavedProfile by remember { mutableStateOf(false) }
    var bodyWeightEntries by remember { mutableStateOf<List<BodyWeightEntry>>(emptyList()) }
    var isInitialDataLoading by remember { mutableStateOf(true) }
    var pendingBodyWeightCsv by remember { mutableStateOf("") }
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }
    var previousDayEntriesCount by remember { mutableIntStateOf(0) }
    var copyDayMessage by remember { mutableStateOf<String?>(null) }
    var isCopyingPreviousDay by remember { mutableStateOf(false) }
    var showGoalEditor by remember { mutableStateOf(false) }
    var products by remember { mutableStateOf<List<FoodProduct>>(emptyList()) }
    val entries = remember { mutableStateListOf<FoodEntry>() }
    var selectedMeal by remember { mutableStateOf(MealType.BREAKFAST) }
    var historyDays by remember { mutableIntStateOf(7) }
    var historyRefresh by remember { mutableIntStateOf(0) }
    var historySummary by remember { mutableStateOf<NutritionHistorySummary?>(null) }
    var foodAddFeedback by remember { mutableStateOf<String?>(null) }
    var templateName by remember { mutableStateOf("") }
    var mealTemplates by remember { mutableStateOf<List<SavedMealTemplate>>(emptyList()) }
    var isSavingMealTemplate by remember { mutableStateOf(false) }
    var isDeletingMealTemplateId by remember { mutableStateOf<String?>(null) }
    var isApplyingMealTemplateId by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(database) {
        try {
            // Load the four startup data groups away from the Compose/UI thread.
            val initialData = withContext(Dispatchers.IO) {
                // Seeding performs a transactional catalogue import. Never run it in onCreate
                // on the Android main thread: larger catalogues can trigger an ANR dialog.
                FoodCatalogSeeder.seedIfEmpty(database)
                val profile = database.getUserProfile()
                InitialScreenData(
                    goals = if (database.hasSavedDailyGoals()) database.getDailyGoals() else (profile ?: UserProfile()).recommendedDailyGoals(),
                    profile = profile ?: UserProfile(),
                    hasSavedProfile = profile != null,
                    bodyWeightEntries = database.getBodyWeightEntries(
                        LocalDate.of(1, 1, 1).toString(), LocalDate.now().toString()
                    ),
                    products = database.getAllProducts(),
                    mealTemplates = database.getMealTemplates()
                )
            }
            goals = initialData.goals
            userProfile = initialData.profile
            hasSavedProfile = initialData.hasSavedProfile
            bodyWeightEntries = initialData.bodyWeightEntries
            products = initialData.products
            mealTemplates = initialData.mealTemplates
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            foodAddFeedback = "Nie udało się wczytać danych aplikacji: ${error.message ?: "błąd odczytu"}"
        } finally {
            isInitialDataLoading = false
        }
    }

    var templatePendingRename by remember { mutableStateOf<SavedMealTemplate?>(null) }
    var templateRenameInput by remember { mutableStateOf("") }
    var templateRenameMessage by remember { mutableStateOf<String?>(null) }
    var selectedEntryForEdit by remember { mutableStateOf<FoodEntry?>(null) }
    var isSavingEntryEdit by remember { mutableStateOf(false) }
    var updatingEntryAmountId by remember { mutableStateOf<String?>(null) }
    var entryPendingDelete by remember { mutableStateOf<FoodEntry?>(null) }
    var isDeletingEntry by remember { mutableStateOf(false) }
    var recentlyDeletedEntry by remember { mutableStateOf<Pair<FoodEntry, LocalDate>?>(null) }
    var isRestoringDeletedEntry by remember { mutableStateOf(false) }
    var editAmount by remember { mutableStateOf("") }
    var editAmountError by remember { mutableStateOf<String?>(null) }
    var pendingExportRows by remember { mutableStateOf<List<Pair<String, FoodEntry>>>(emptyList()) }
    var isExportingJournalHistory by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use { writer ->
                    writer.write(buildJournalCsvRows(pendingExportRows))
                } ?: error("Nie udało się otworzyć pliku.")
            }
        }
    }

    // Dedicated launcher for the body-weight export; keep its payload separate from journal CSV.
    val bodyWeightExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use { writer ->
                    writer.write(pendingBodyWeightCsv)
                } ?: error("Nie udało się zapisać historii masy ciała.")
            }
        }
    }

    var pendingMealTemplateCsv by remember { mutableStateOf("") }
    var mealTemplateTransferMessage by remember { mutableStateOf<String?>(null) }
    var replaceMealTemplateConflicts by remember { mutableStateOf(false) }
    val templateScope = rememberCoroutineScope()
    val mealTemplateExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) runCatching {
            context.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use { it.write(pendingMealTemplateCsv) }
                ?: error("Nie udało się zapisać pliku szablonów.")
        }
    }
    val mealTemplateImportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) templateScope.launch {
            mealTemplateTransferMessage = "Importowanie szablonów…"
            try {
                val csv = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                        ?: error("Nie udało się otworzyć pliku.")
                }
                val parsed = withContext(Dispatchers.Default) { MealTemplateCsvTransfer.parse(csv) }
                if (parsed.templates.isEmpty()) {
                    mealTemplateTransferMessage = parsed.errors.firstOrNull() ?: "Plik nie zawiera poprawnych szablonów."
                } else {
                    val result = withContext(Dispatchers.IO) {
                        database.importMealTemplates(parsed.templates, replaceMealTemplateConflicts)
                    }
                    mealTemplates = withContext(Dispatchers.IO) { database.getMealTemplates() }
                    mealTemplateTransferMessage = "Zaimportowano: ${result.first}, pominięto konflikty: ${result.second}. Błędy wierszy: ${parsed.errors.size}."
                }
            } catch (error: Exception) {
                mealTemplateTransferMessage = "Import nieudany: ${error.message ?: "błąd pliku"}"
            }
        }
    }



    LaunchedEffect(historyDays, goals, historyRefresh) {
        val through = LocalDate.now()
        val from = through.minusDays((historyDays - 1).toLong())
        try {
            // Read the journal on the IO dispatcher; aggregate the result away from the UI thread.
            val grouped = withContext(Dispatchers.IO) {
                database.getEntriesBetweenDates(from.toString(), through.toString())
                    .mapKeys { (date, _) -> LocalDate.parse(date) }
            }
            val calculated = withContext(Dispatchers.Default) {
                NutritionHistoryCalculator.summarize(grouped, from, through, goals)
            }
            historySummary = calculated
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            foodAddFeedback = "Nie udało się odświeżyć historii: ${error.message ?: "błąd odczytu"}"
        }
    }

    LaunchedEffect(selectedDate) {
        val requestedDate = selectedDate
        entries.clear()
        copyDayMessage = null
        try {
            // Both date queries run together off the main thread. LaunchedEffect cancellation
            // prevents an older date request from replacing the currently selected day.
            val dayData = withContext(Dispatchers.IO) {
                database.getEntriesForDate(requestedDate.toString()) to
                    database.getEntriesForDate(requestedDate.minusDays(1).toString()).size
            }
            entries.clear()
            entries.addAll(dayData.first)
            previousDayEntriesCount = dayData.second
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            foodAddFeedback = "Nie udało się wczytać dziennika: ${error.message ?: "błąd odczytu"}"
        }
    }

    LaunchedEffect(recentlyDeletedEntry) {
        val pendingUndo = recentlyDeletedEntry
        if (pendingUndo != null) {
            delay(5000)
            if (recentlyDeletedEntry == pendingUndo && !isRestoringDeletedEntry) recentlyDeletedEntry = null
        }
    }
    val summary = DailyNutritionCalculator.calculate(entries, goals)
    val mineralSummary = DailyMineralCalculator.calculate(entries)
    val totals = summary.totals
    fun adjustEntryAmount(entry: FoodEntry, delta: Double) {
        if (updatingEntryAmountId != null) return
        val nextAmount = entry.amountGrams + delta
        if (!nextAmount.isFinite() || nextAmount !in 0.000001..100000.0) {
            foodAddFeedback = "Ilość musi mieścić się w zakresie 0,000001–100 000 ${if (entry.product.nutritionBasis == NutritionBasis.MILLILITERS) "ml" else "g"}."
            return
        }
        val targetDate = selectedDate
        updatingEntryAmountId = entry.id
        templateScope.launch {
            try {
                val updated = withContext(Dispatchers.IO) { database.updateEntryAmount(entry.id, nextAmount) }
                if (updated) {
                    val index = entries.indexOfFirst { it.id == entry.id }
                    if (selectedDate == targetDate && index >= 0) entries[index] = entry.copy(amountGrams = nextAmount)
                    historyRefresh++
                    foodAddFeedback = "Zmieniono ilość ${entry.product.name} na ${formatAmount(nextAmount)} ${if (entry.product.nutritionBasis == NutritionBasis.MILLILITERS) "ml" else "g"}."
                } else foodAddFeedback = "Nie udało się zmienić ilości ${entry.product.name}."
            } catch (error: Exception) {
                foodAddFeedback = "Błąd zmiany ilości: ${error.message ?: "błąd zapisu"}"
            } finally { updatingEntryAmountId = null }
        }
    }

    var selectedTab by rememberSaveable { mutableStateOf("DZIENNIK") }
    val tabContentScrollState = rememberScrollState()
    LaunchedEffect(selectedTab) { tabContentScrollState.scrollTo(0) }

    Column(Modifier.fillMaxSize().background(Forest).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Card(colors = CardDefaults.cardColors(containerColor = ForestCard), shape = RoundedCornerShape(22.dp)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("🥗 MICHA KRZYCHA", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold)
                    Text("Jedz świadomie. Trzymaj swój kurs.", color = Pale, fontSize = 11.sp)
                }
                Text("v${BuildConfig.VERSION_NAME}", color = Mint, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }
        if (isInitialDataLoading) {
            Row(
                Modifier.fillMaxWidth().padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    color = Mint,
                    strokeWidth = 2.dp
                )
                Text("  Wczytywanie danych…", color = Pale, fontSize = 11.sp)
            }
        }
        val navigationTabs = listOf(
            "DZIENNIK" to "📒 Dziennik",
            "PRODUKTY" to "🍎 Produkty",
            "WAGA" to "⚖️ Waga",
            "PROFIL" to "👤 Profil",
            "CELE" to "🎯 Cele",
            "HISTORIA" to "📈 Historia",
            "NARZĘDZIA" to "🧰 Narzędzia"
        )
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            navigationTabs.forEach { (tab, label) ->
                if (selectedTab == tab) Button(onClick = { selectedTab = tab }) { Text(label, fontSize = 11.sp) }
                else OutlinedButton(onClick = { selectedTab = tab }) { Text(label, fontSize = 11.sp) }
            }
        }
        Card(
            colors = CardDefaults.cardColors(containerColor = ForestCard),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    val balanceDateLabel = when (selectedDate) {
                        LocalDate.now() -> "DZISIAJ"
                        LocalDate.now().minusDays(1) -> "WCZORAJ"
                        else -> selectedDate.format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale("pl", "PL")))
                    }
                    Text("SPOŻYCIE · $balanceDateLabel", color = Pale, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    Text("${totals.caloriesKcal.toInt()} kcal", color = Mint, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                }
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text("Cel: ${goals.caloriesKcal} kcal", color = Pale, fontSize = 10.sp)
                    Text(
                        if (summary.calories.isOverTarget) "Nadwyżka: ${kotlin.math.abs(summary.calories.remaining).toInt()} kcal"
                        else "Pozostało: ${summary.calories.remaining.toInt()} kcal",
                        color = if (summary.calories.isOverTarget) Color(0xFFFFB36B) else Mint,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        foodAddFeedback?.let { feedback ->
            val isFeedbackError = feedback.startsWith("Nie udało") || feedback.startsWith("Nie można") ||
                feedback.startsWith("Błąd") || feedback.contains("nie udało się", ignoreCase = true)
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (isFeedbackError) Color(0xFF572D2D) else Color(0xFF214C3A)
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        if (isFeedbackError) "!" else "✓",
                        color = if (isFeedbackError) Color(0xFFFFB4AB) else Mint,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(feedback, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    TextButton(onClick = { foodAddFeedback = null }) { Text("OK", color = Color.White) }
                }
            }
        }
        val tabDescriptions = mapOf(
            "DZIENNIK" to "Bilans dnia, makroskładniki, BMI i Twoje posiłki.",
            "PRODUKTY" to "Wyszukuj produkty i wybieraj je do dziennika.",
            "WAGA" to "Dodawaj pomiary i obserwuj zmianę masy ciała.",
            "PROFIL" to "Dane potrzebne do obliczeń i szacowania zapotrzebowania.",
            "CELE" to "Ustaw własne dzienne limity kalorii i makroskładników.",
            "HISTORIA" to "Analizuj wcześniejsze dni i swoje postępy.",
            "NARZĘDZIA" to "Szablony posiłków oraz import i eksport danych."
        )
        if (selectedTab != "DZIENNIK") {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(navigationTabs.first { it.first == selectedTab }.second.substringAfter(' '), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text(tabDescriptions[selectedTab].orEmpty(), color = Pale, fontSize = 11.sp)
            }
        }
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(tabContentScrollState), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            when (selectedTab) {
                "DZIENNIK" -> {
                    Card(colors = CardDefaults.cardColors(containerColor = ForestCard), shape = RoundedCornerShape(18.dp)) {
                        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                OutlinedButton(onClick = { selectedDate = selectedDate.minusDays(1) }) { Text("‹ Wstecz") }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    val today = LocalDate.now()
                                    val polishDate = selectedDate.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale("pl", "PL")))
                                        .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale("pl", "PL")) else it.toString() }
                                    Text(when (selectedDate) { today -> "DZISIAJ"; today.minusDays(1) -> "WCZORAJ"; else -> polishDate }, color = Color.White, fontWeight = FontWeight.Bold)
                                    if (selectedDate != today) TextButton(onClick = { selectedDate = today }) { Text("Wróć do dziś") }
                                }
                                OutlinedButton(onClick = { selectedDate = selectedDate.plusDays(1) }, enabled = selectedDate.isBefore(LocalDate.now())) { Text("Dalej ›") }
                            }
                            if (previousDayEntriesCount > 0) {
                                OutlinedButton(
                                    onClick = {
                                        if (isCopyingPreviousDay) return@OutlinedButton
                                        isCopyingPreviousDay = true
                                        copyDayMessage = null
                                        templateScope.launch {
                                            try {
                                                val targetDate = selectedDate
                                                val copied = withContext(Dispatchers.IO) {
                                                    database.copyEntriesToDate(targetDate.minusDays(1).toString(), targetDate.toString())
                                                }
                                                val refreshedEntries = withContext(Dispatchers.IO) {
                                                    database.getEntriesForDate(targetDate.toString())
                                                }
                                                if (selectedDate == targetDate) {
                                                    entries.clear()
                                                    entries.addAll(refreshedEntries)
                                                }
                                                historyRefresh++
                                                copyDayMessage = if (copied > 0) "Skopiowano $copied ${if (copied == 1) "wpis" else "wpisów"}." else "Wszystkie pozycje z poprzedniego dnia są już w tym dzienniku."
                                            } catch (error: Exception) {
                                                copyDayMessage = "Nie udało się skopiować posiłków: ${error.message ?: "błąd bazy danych"}"
                                            } finally {
                                                isCopyingPreviousDay = false
                                            }
                                        }
                                    },
                                    enabled = !isCopyingPreviousDay,
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text(if (isCopyingPreviousDay) "Kopiowanie…" else "⧉ Kopiuj posiłki z poprzedniego dnia ($previousDayEntriesCount)") }
                            }
                            copyDayMessage?.let { Text(it, color = Mint, fontSize = 11.sp) }
                        }
                    }
        Card(colors = CardDefaults.cardColors(containerColor = ForestCard), shape = RoundedCornerShape(24.dp)) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("BILANS KALORII", color = Pale, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Text("${summary.calories.consumedPercent}% celu", color = Mint, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
                Text("${totals.caloriesKcal.toInt()}", color = Color.White, fontSize = 42.sp, fontWeight = FontWeight.ExtraBold)
                Text("z ${goals.caloriesKcal} kcal", color = Pale, fontSize = 13.sp)
                ProgressBar(summary.calories.consumedPercent / 100.0)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text(if (summary.calories.isOverTarget) "Nadwyżka" else "Pozostało", color = Pale, fontSize = 11.sp)
                        Text("${kotlin.math.abs(summary.calories.remaining).toInt()} kcal", color = if (summary.calories.isOverTarget) Color(0xFFFFB36B) else Mint, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                    Text(if (summary.calories.isOverTarget) "CEL PRZEKROCZONY" else "DOBRY KIERUNEK", color = if (summary.calories.isOverTarget) Color(0xFFFFB36B) else Mint, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Text("MAKROSKŁADNIKI", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MacroCard("BIAŁKO", summary.protein, Modifier.weight(1f))
                MacroCard("TŁUSZCZE", summary.fat, Modifier.weight(1f))
                MacroCard("WĘGLOWODANY", summary.carbohydrates, Modifier.weight(1f))
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text("POTAS I SÓD", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
            Card(colors = CardDefaults.cardColors(containerColor = ForestCard), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val potassiumText = mineralSummary.potassiumMg?.let { "${it.toInt()} / 3510 mg" } ?: "Brak danych w produktach"
                    val sodiumText = mineralSummary.sodiumMg?.let { "${it.toInt()} / 2000 mg" } ?: "Brak danych w produktach"
                    Text("Potas: $potassiumText", color = Color.White, fontSize = 12.sp)
                    Text("Sód: $sodiumText", color = Color.White, fontSize = 12.sp)
                    Text(
                        "Sól z sodu: ${mineralSummary.saltEquivalentGrams?.let { String.format(Locale("pl", "PL"), "%.2f g", it) } ?: "brak danych"} / 5 g",
                        color = Pale, fontSize = 11.sp
                    )
                    Text(
                        "Potas:sód (stosunek masy): ${mineralSummary.potassiumToSodiumMassRatio?.let { String.format(Locale("pl", "PL"), "%.2f : 1", it) } ?: "nie można obliczyć"}",
                        color = Mint, fontSize = 11.sp, fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Sód:potas (stosunek molowy): ${mineralSummary.sodiumToPotassiumMolarRatio?.let { String.format(Locale("pl", "PL"), "%.2f : 1", it) } ?: "nie można obliczyć"}",
                        color = Mint, fontSize = 11.sp, fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Jak czytać? Patrz jednocześnie na ilości: potas – orientacyjny cel 3510 mg, sód – maksymalnie 2000 mg (ok. 5 g soli). Sam stosunek nie jest osobnym celem ani diagnozą.",
                        color = Pale, fontSize = 10.sp
                    )
                    Text(
                        "Pokrycie danych: potas ${mineralSummary.potassiumCoveragePercent}% · sód ${mineralSummary.sodiumCoveragePercent}%. Przy niepełnych danych wynik i proporcja mogą być zaniżone; braków nie liczymy jako zero.",
                        color = Pale, fontSize = 10.sp
                    )
                }
            }
        }
                    Card(colors = CardDefaults.cardColors(containerColor = ForestCard), shape = RoundedCornerShape(18.dp)) {
                        val latestWeight = bodyWeightEntries.maxByOrNull { it.date }
                        val bmiProfile = userProfile.copy(weightKg = latestWeight?.weightKg ?: userProfile.weightKg)
                        Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("TWOJE BMI", color = Pale, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            if (bmiProfile.isValid()) {
                                Text(String.format(java.util.Locale.US, "%.1f", bmiProfile.bmi), color = Mint, fontSize = 27.sp, fontWeight = FontWeight.ExtraBold)
                                Text(bmiProfile.bmiCategory, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                Text("Masa ciała: ${String.format(java.util.Locale("pl", "PL"), "%.1f", bmiProfile.weightKg)} kg", color = Pale, fontSize = 11.sp)
                                if (bmiProfile.usesAdultBmiReference) {
                                    Text(
                                        "Orientacyjny zakres masy dla BMI 18,5–24,9: ${String.format(java.util.Locale("pl", "PL"), "%.1f", bmiProfile.healthyWeightRangeKg.start)}–${String.format(java.util.Locale("pl", "PL"), "%.1f", bmiProfile.healthyWeightRangeKg.endInclusive)} kg",
                                        color = Pale,
                                        fontSize = 10.sp
                                    )
                                } else {
                                    Text("U osób poniżej 18 lat BMI ocenia się na siatkach centylowych zależnych od wieku i płci.", color = Pale, fontSize = 10.sp)
                                }
                                Text("Wynik na podstawie wzrostu z profilu i " + if (latestWeight != null) "ostatniego zapisanego pomiaru." else "masy ciała z profilu.", color = Pale, fontSize = 10.sp)
                            } else {
                                Text("Uzupełnij wzrost i masę ciała w zakładce Profil, aby obliczyć BMI.", color = Pale, fontSize = 11.sp)
                            }
                        }
                    }
        Button(onClick = { selectedTab = "PRODUKTY" }, modifier = Modifier.fillMaxWidth()) {
            Text("+ DODAJ PRODUKT")
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("TWOJE POSIŁKI", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                Text("${entries.size} produktów", color = Pale, fontSize = 11.sp)
            }
            MealType.values().forEach { meal ->
                val mealEntries = entries.filter { it.meal == meal }
                val mealTotals = DailyNutritionCalculator.sum(mealEntries)
                val mealGoalPercent = if (goals.caloriesKcal > 0) (mealTotals.caloriesKcal / goals.caloriesKcal * 100.0).toInt() else 0
                var expandedMeal by remember(meal, selectedMeal) { mutableStateOf(meal == selectedMeal) }
                Card(colors = CardDefaults.cardColors(containerColor = ForestCard), shape = RoundedCornerShape(18.dp)) {
                    Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(meal.label, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Text("${mealEntries.size} produktów · B ${formatAmount(mealTotals.proteinGrams)} g · T ${formatAmount(mealTotals.fatGrams)} g · W ${formatAmount(mealTotals.carbohydratesGrams)} g", color = Pale, fontSize = 10.sp)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("${mealTotals.caloriesKcal.toInt()} kcal", color = Mint, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                Text("$mealGoalPercent% dziennego celu", color = Pale, fontSize = 9.sp)
                                ProgressBar(mealGoalPercent / 100.0)
                                TextButton(onClick = { expandedMeal = !expandedMeal }) { Text(if (expandedMeal) "Zwiń⌃" else "Rozwiń⌄") }
                            }
                        }
                        if (expandedMeal && mealEntries.isNotEmpty()) {
                            Text("B ${formatAmount(mealTotals.proteinGrams)} g · T ${formatAmount(mealTotals.fatGrams)} g · W ${formatAmount(mealTotals.carbohydratesGrams)} g", color = Pale, fontSize = 10.sp)
                            mealEntries.forEach { entry ->
                                Card(colors = CardDefaults.cardColors(containerColor = Forest), shape = RoundedCornerShape(12.dp)) {
                                    Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(entry.product.name, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                        Text("${formatAmount(entry.amountGrams)} ${if (entry.product.nutritionBasis == NutritionBasis.MILLILITERS) "ml" else "g"} · ${entry.caloriesKcal.toInt()} kcal", color = Mint, fontSize = 11.sp)
                                        Text("B ${formatAmount(entry.proteinGrams)} g · T ${formatAmount(entry.fatGrams)} g · W ${formatAmount(entry.carbohydratesGrams)} g", color = Pale, fontSize = 10.sp)
                                        val adjustmentStep = MealQuantityAdjustmentPolicy.steps(entry.product).getOrElse(1) { 10.0 }
                                        val adjustmentUnit = if (entry.product.nutritionBasis == NutritionBasis.MILLILITERS) "ml" else "g"
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                            OutlinedButton(onClick = { selectedEntryForEdit = entry; editAmount = formatAmount(entry.amountGrams); editAmountError = null }, modifier = Modifier.weight(1f)) { Text("Edytuj") }
                                            OutlinedButton(onClick = { adjustEntryAmount(entry, -adjustmentStep) }, enabled = entry.amountGrams > adjustmentStep && updatingEntryAmountId == null, modifier = Modifier.weight(0.7f)) { Text(if (updatingEntryAmountId == entry.id) "…" else "−${formatAmount(adjustmentStep)}$adjustmentUnit") }
                                            OutlinedButton(onClick = { adjustEntryAmount(entry, adjustmentStep) }, enabled = updatingEntryAmountId == null, modifier = Modifier.weight(0.7f)) { Text(if (updatingEntryAmountId == entry.id) "…" else "+${formatAmount(adjustmentStep)}$adjustmentUnit") }
                                            OutlinedButton(onClick = { entryPendingDelete = entry }, modifier = Modifier.weight(0.7f)) { Text("Usuń") }
                                        }
                                        Row(Modifier.fillMaxWidth()) {
                                            OutlinedButton(
                                                onClick = {
                                                    val duplicate = entry.copy(id = UUID.randomUUID().toString())
                                                    val targetDate = selectedDate
                                                    templateScope.launch {
                                                        try {
                                                            val saved = withContext(Dispatchers.IO) {
                                                                database.insertEntry(duplicate, targetDate.toString())
                                                            }
                                                            if (saved) {
                                                                if (selectedDate == targetDate) entries.add(duplicate)
                                                                historyRefresh++
                                                                foodAddFeedback = "Powielono ${entry.product.name}: +${duplicate.caloriesKcal.toInt()} kcal."
                                                            } else {
                                                                foodAddFeedback = "Nie udało się powielić ${entry.product.name}."
                                                            }
                                                        } catch (error: Exception) {
                                                            foodAddFeedback = "Nie udało się powielić ${entry.product.name}: ${error.message ?: "błąd zapisu"}"
                                                        }
                                                    }
                                                },
                                                modifier = Modifier.fillMaxWidth()
                                            ) { Text("⧉ Powiel ten produkt") }
                                        }
                                    }
                                }
                            }
                        } else if (expandedMeal) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Jeszcze nic tu nie ma. Dodaj produkt do tego posiłku.", color = Pale, fontSize = 11.sp)
                                OutlinedButton(
                                    onClick = { selectedMeal = meal; selectedTab = "PRODUKTY" },
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text("+ Dodaj do: ${meal.label}") }
                            }
                        }
                    }
                }
            }
        }
                }
                "PRODUKTY" -> {
                    FoodCatalog(
                        products = products,
                        database = database,
                        historyRefresh = historyRefresh,
                        selectedMeal = selectedMeal,
                        onMealChange = { selectedMeal = it },
                        onProductsChanged = { products = withContext(Dispatchers.IO) { database.getAllProducts() } },
                        onAddEntry = { product, amount, keepCatalogOpen ->
                            val targetDate = selectedDate
                            val targetMeal = selectedMeal
                            if (!amount.isFinite() || amount <= 0.0) {
                                foodAddFeedback = "Nie dodano ${product.name}: ilość musi być większa od zera."
                                false
                            } else {
                                val entry = FoodEntry(UUID.randomUUID().toString(), product, amount, targetMeal)
                                val saved = withContext(Dispatchers.IO) {
                                    database.insertEntry(entry, targetDate.toString())
                                }
                                if (saved) {
                                    if (selectedDate == targetDate) entries.add(entry)
                                    historyRefresh++
                                    foodAddFeedback = "Dodano ${product.name}: +${entry.caloriesKcal.toInt()} kcal. Bilans dnia został zaktualizowany."
                                    // The product catalogue is unchanged; reloading it after every journal insert only delays feedback.
                                    if (!keepCatalogOpen) selectedTab = "DZIENNIK"
                                } else {
                                    foodAddFeedback = "Nie udało się dodać ${product.name}. Wpis nie został zapisany."
                                }
                                saved
                            }
                        },
                        onAddMeal = { mealEntries ->
                            if (mealEntries.isEmpty()) {
                                foodAddFeedback = "Nie dodano dania: lista składników jest pusta."
                                false
                            } else {
                                val targetDate = selectedDate
                                val saved = withContext(Dispatchers.IO) {
                                    database.insertEntriesAtomically(mealEntries, targetDate.toString())
                                }
                                if (saved) {
                                    if (selectedDate == targetDate) entries.addAll(mealEntries)
                                    historyRefresh++
                                    val mealCalories = mealEntries.sumOf { it.caloriesKcal }.toInt()
                                    foodAddFeedback = "Dodano danie (${mealEntries.size} składników): +$mealCalories kcal."
                                    // Return to the diary immediately so the user can see the updated daily balance.
                                    selectedTab = "DZIENNIK"
                                } else {
                                    foodAddFeedback = "Nie udało się zapisać dania. Żaden składnik nie został dodany."
                                }
                                saved
                            }
                        }
                    )
                }
                "WAGA" -> {
        BodyWeightCard(
            entries = bodyWeightEntries,
            onSave = { date, weight ->
                val today = LocalDate.now()
                if (database.saveBodyWeight(date.toString(), weight)) {
                    bodyWeightEntries = database.getBodyWeightEntries(LocalDate.of(1, 1, 1).toString(), today.toString())
                    true
                } else false
            },
            onDelete = { id ->
                if (database.deleteBodyWeightEntry(id)) {
                    val today = LocalDate.now()
                    bodyWeightEntries = database.getBodyWeightEntries(LocalDate.of(1, 1, 1).toString(), today.toString())
                    true
                } else false
            },
            onRestore = { entry ->
                val restored = database.restoreBodyWeightEntry(entry)
                if (restored) {
                    val today = LocalDate.now()
                    bodyWeightEntries = database.getBodyWeightEntries(LocalDate.of(1, 1, 1).toString(), today.toString())
                }
                restored
            },
            onExport = {
                pendingBodyWeightCsv = buildString {
                    append("\uFEFFdata;waga_kg\n")
                    bodyWeightEntries.sortedBy { it.date }.forEach { append("${it.date};${String.format(java.util.Locale.US, "%.2f", it.weightKg)}\n") }
                }
                bodyWeightExportLauncher.launch("historia_masy_ciala.csv")
            }
        )
                }
                "PROFIL" -> {
        UserProfileCard(
            profile = userProfile,
            initiallyExpanded = !hasSavedProfile,
            onSave = { updated ->
                if (database.saveUserProfile(updated)) {
                    userProfile = updated
                    hasSavedProfile = true
                    val calculatedGoals = updated.recommendedDailyGoals()
                    database.saveDailyGoals(calculatedGoals)
                    goals = calculatedGoals
                }
            }
        )
                }
                "CELE" -> {
        Button(onClick = { showGoalEditor = !showGoalEditor }, modifier = Modifier.fillMaxWidth()) {
            Text(if (showGoalEditor) "Zamknij ustawienia celów" else "Ustaw własne cele")
        }
        if (showGoalEditor) GoalEditor(goals) {
            database.saveDailyGoals(it)
            goals = it
            showGoalEditor = false
        }
                }
                "HISTORIA" -> {
        NutritionHistoryCard(
            database = database,
            referenceDate = selectedDate,
            days = historyDays,
            onDaysChange = { historyDays = it },
            summary = historySummary,
            calorieTarget = goals.caloriesKcal.toDouble()
        )
                }
                "NARZĘDZIA" -> {
        Card(colors = CardDefaults.cardColors(containerColor = ForestCard), shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Szablony posiłków", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Text("Zapisz często powtarzany zestaw i dodawaj go jednym dotknięciem.", color = Pale, fontSize = 11.sp)
                OutlinedButton(onClick = {
                    pendingMealTemplateCsv = MealTemplateCsvTransfer.export(mealTemplates)
                    mealTemplateExportLauncher.launch("szablony_posilkow.csv")
                }, enabled = mealTemplates.isNotEmpty(), modifier = Modifier.fillMaxWidth()) { Text("Eksportuj szablony do CSV") }
                OutlinedButton(onClick = { mealTemplateImportLauncher.launch(arrayOf("text/*", "text/csv", "application/vnd.ms-excel")) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Importuj szablony z CSV")
                }
                OutlinedButton(onClick = {
                    pendingMealTemplateCsv = MealTemplateCsvTransfer.templateCsv()
                    mealTemplateExportLauncher.launch("szablon_importu_posilkow.csv")
                }, modifier = Modifier.fillMaxWidth()) { Text("Pobierz pusty szablon CSV") }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Przy konflikcie nazw:", color = Pale, fontSize = 11.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        OutlinedButton(onClick = { replaceMealTemplateConflicts = false }) { Text(if (!replaceMealTemplateConflicts) "✓ Pomiń" else "Pomiń") }
                        OutlinedButton(onClick = { replaceMealTemplateConflicts = true }) { Text(if (replaceMealTemplateConflicts) "✓ Nadpisz" else "Nadpisz") }
                    }
                }
                mealTemplateTransferMessage?.let { Text(it, color = Mint, fontSize = 11.sp) }
                OutlinedTextField(templateName, { templateName = it }, label = { Text("Nazwa zestawu") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Button(
                    onClick = {
                        val mealEntries = entries.filter { it.meal == selectedMeal }
                        val name = templateName.trim()
                        val meal = selectedMeal
                        templateScope.launch {
                            isSavingMealTemplate = true
                            try {
                                val saved = withContext(Dispatchers.IO) {
                                    database.saveMealTemplate(name, meal, mealEntries)
                                }
                                if (saved) {
                                    templateName = ""
                                    mealTemplates = withContext(Dispatchers.IO) { database.getMealTemplates() }
                                    mealTemplateTransferMessage = "Zapisano szablon „$name”."
                                } else {
                                    mealTemplateTransferMessage = "Nie udało się zapisać szablonu. Sprawdź nazwę i spróbuj ponownie."
                                }
                            } catch (error: Exception) {
                                mealTemplateTransferMessage = "Błąd zapisu szablonu: ${error.message ?: "błąd bazy"}"
                            } finally {
                                isSavingMealTemplate = false
                            }
                        }
                    },
                    enabled = !isSavingMealTemplate && templateName.isNotBlank() && entries.any { it.meal == selectedMeal },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isSavingMealTemplate) "Zapisywanie…" else "Zapisz aktualny posiłek jako szablon")
                }
                mealTemplates.forEach { template ->
                    var servings by remember(template.id) { mutableStateOf(1.0) }
                    var showIngredients by remember(template.id) { mutableStateOf(false) }
                    val totals = template.nutritionForServings(servings) ?: template.nutritionTotals
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(template.name, color = Color.White, fontWeight = FontWeight.Medium)
                            Text("${template.meal.label} · ${template.items.size} produktów", color = Pale, fontSize = 10.sp)
                            Text(
                                "${totals.caloriesKcal.toInt()} kcal · B ${formatAmount(totals.proteinGrams)} g · T ${formatAmount(totals.fatGrams)} g · W ${formatAmount(totals.carbohydratesGrams)} g",
                                color = Mint, fontSize = 10.sp
                            )
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                OutlinedButton(onClick = { servings = (servings - 0.5).coerceAtLeast(0.5) }, enabled = servings > 0.5) { Text("−") }
                                Text("${formatAmount(servings)} porcji", color = Pale, fontSize = 10.sp)
                                OutlinedButton(onClick = { servings = (servings + 0.5).coerceAtMost(10.0) }, enabled = servings < 10.0) { Text("+") }
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                if (isApplyingMealTemplateId == null) {
                                    val targetDate = selectedDate
                                    val targetMeal = selectedMeal
                                    val selectedServings = servings
                                    templateScope.launch {
                                        isApplyingMealTemplateId = template.id
                                        try {
                                            val result = withContext(Dispatchers.IO) {
                                                val inserted = database.applyMealTemplate(
                                                    template, targetDate.toString(), selectedServings, targetMeal
                                                )
                                                val refreshedEntries = if (inserted > 0) {
                                                    database.getEntriesForDate(targetDate.toString())
                                                } else emptyList()
                                                inserted to refreshedEntries
                                            }
                                            if (result.first > 0) {
                                                if (selectedDate == targetDate) {
                                                    entries.clear()
                                                    entries.addAll(result.second)
                                                }
                                                historyRefresh++
                                                foodAddFeedback = "Dodano szablon „${template.name}”: ${result.first} składników. Bilans został zaktualizowany."
                                                selectedTab = "DZIENNIK"
                                            } else {
                                                foodAddFeedback = "Nie udało się dodać szablonu „${template.name}”."
                                            }
                                        } catch (error: Exception) {
                                            foodAddFeedback = "Błąd dodawania szablonu: ${error.message ?: "błąd zapisu"}"
                                        } finally {
                                            isApplyingMealTemplateId = null
                                        }
                                    }
                                }
                            },
                            enabled = isApplyingMealTemplateId == null,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (isApplyingMealTemplateId == template.id) "Dodawanie…" else "Dodaj do: ${selectedMeal.label}")
                        }
                        TextButton(onClick = {
                            templateRenameInput = template.name
                            templateRenameMessage = null
                            templatePendingRename = template
                        }) { Text("Nazwa") }
                        OutlinedButton(
                            onClick = {
                                templateScope.launch {
                                    isDeletingMealTemplateId = template.id
                                    try {
                                        val deleted = withContext(Dispatchers.IO) {
                                            database.deleteMealTemplate(template.id)
                                        }
                                        if (deleted) {
                                            mealTemplates = withContext(Dispatchers.IO) { database.getMealTemplates() }
                                            mealTemplateTransferMessage = "Usunięto szablon „${template.name}”."
                                        } else {
                                            mealTemplateTransferMessage = "Nie udało się usunąć szablonu."
                                        }
                                    } catch (error: Exception) {
                                        mealTemplateTransferMessage = "Błąd usuwania szablonu: ${error.message ?: "błąd bazy"}"
                                    } finally {
                                        isDeletingMealTemplateId = null
                                    }
                                }
                            },
                            enabled = isDeletingMealTemplateId == null
                        ) { Text(if (isDeletingMealTemplateId == template.id) "Usuwanie…" else "Usuń") }
                    }
                    TextButton(onClick = { showIngredients = !showIngredients }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (showIngredients) "Ukryj skład szablonu" else "Pokaż skład szablonu")
                    }
                    if (showIngredients) {
                        Card(colors = CardDefaults.cardColors(containerColor = Forest), shape = RoundedCornerShape(12.dp)) {
                            Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                template.items.forEach { item ->
                                    val amount = item.amountGrams * servings
                                    val factor = amount / 100.0
                                    val unit = if (item.product.nutritionBasis == NutritionBasis.MILLILITERS) "ml" else "g"
                                    Text(item.product.name, color = Color.White, fontWeight = FontWeight.Medium, fontSize = 11.sp)
                                    Text(
                                        "${formatAmount(amount)} $unit · ${(item.product.caloriesPer100 * factor).toInt()} kcal · B ${formatAmount(item.product.proteinPer100 * factor)} g · T ${formatAmount(item.product.fatPer100 * factor)} g · W ${formatAmount(item.product.carbohydratesPer100 * factor)} g",
                                        color = Pale, fontSize = 10.sp
                                    )
                                }
                            }
                        }
                    }
                }
                templatePendingRename?.let { template ->
                    AlertDialog(
                        onDismissRequest = { templatePendingRename = null },
                        title = { Text("Zmień nazwę szablonu") },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedTextField(
                                    value = templateRenameInput,
                                    onValueChange = { templateRenameInput = it.take(100) },
                                    label = { Text("Nazwa szablonu") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                templateRenameMessage?.let { Text(it, color = Color(0xFFFFB36B), fontSize = 11.sp) }
                                Text("${templateRenameInput.length}/100 znaków", color = Pale, fontSize = 10.sp)
                            }
                        },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    if (database.renameMealTemplate(template.id, templateRenameInput)) {
                                        mealTemplates = database.getMealTemplates()
                                        templatePendingRename = null
                                    } else {
                                        templateRenameMessage = "Nazwa jest pusta, za długa lub już zajęta."
                                    }
                                },
                                enabled = templateRenameInput.trim().isNotBlank()
                            ) { Text("Zapisz") }
                        },
                        dismissButton = {
                            TextButton(onClick = { templatePendingRename = null }) { Text("Anuluj") }
                        }
                    )
                }
                if (mealTemplates.isEmpty()) Text("Nie masz jeszcze zapisanych szablonów.", color = Pale, fontSize = 11.sp)
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(onClick = {
                pendingExportRows = entries.map { selectedDate.toString() to it }
                exportLauncher.launch("micha_krzycha_${selectedDate}.csv")
            }, modifier = Modifier.fillMaxWidth()) { Text("Eksportuj wybrany dzień do CSV") }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        if (!isExportingJournalHistory) {
                            val exportThrough = selectedDate
                            templateScope.launch {
                                isExportingJournalHistory = true
                                try {
                                    val rows = withContext(Dispatchers.IO) {
                                        database.getEntriesBetweenDates(
                                            exportThrough.minusDays(6).toString(), exportThrough.toString()
                                        ).flatMap { (date, entriesForDay) -> entriesForDay.map { date to it } }
                                    }
                                    pendingExportRows = rows
                                    exportLauncher.launch("micha_krzycha_7_dni_do_${exportThrough}.csv")
                                } catch (error: Exception) {
                                    foodAddFeedback = "Nie udało się przygotować eksportu 7 dni: ${error.message ?: "błąd odczytu"}"
                                } finally {
                                    isExportingJournalHistory = false
                                }
                            }
                        }
                    },
                    enabled = !isExportingJournalHistory,
                    modifier = Modifier.weight(1f)
                ) { Text(if (isExportingJournalHistory) "Przygotowanie…" else "Eksport 7 dni") }
                OutlinedButton(
                    onClick = {
                        if (!isExportingJournalHistory) {
                            val exportThrough = selectedDate
                            templateScope.launch {
                                isExportingJournalHistory = true
                                try {
                                    val rows = withContext(Dispatchers.IO) {
                                        database.getEntriesBetweenDates(
                                            exportThrough.minusDays(29).toString(), exportThrough.toString()
                                        ).flatMap { (date, entriesForDay) -> entriesForDay.map { date to it } }
                                    }
                                    pendingExportRows = rows
                                    exportLauncher.launch("micha_krzycha_30_dni_do_${exportThrough}.csv")
                                } catch (error: Exception) {
                                    foodAddFeedback = "Nie udało się przygotować eksportu 30 dni: ${error.message ?: "błąd odczytu"}"
                                } finally {
                                    isExportingJournalHistory = false
                                }
                            }
                        }
                    },
                    enabled = !isExportingJournalHistory,
                    modifier = Modifier.weight(1f)
                ) { Text(if (isExportingJournalHistory) "Przygotowanie…" else "Eksport 30 dni") }
            }
        }
                }
            }
        }
        recentlyDeletedEntry?.let { (deletedEntry, deletedDate) ->
            Card(colors = CardDefaults.cardColors(containerColor = ForestCard), shape = RoundedCornerShape(14.dp)) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Usunięto: ${deletedEntry.product.name}", color = Pale, fontSize = 11.sp, modifier = Modifier.weight(1f))
                    TextButton(onClick = {
                        if (!isRestoringDeletedEntry) {
                            isRestoringDeletedEntry = true
                            templateScope.launch {
                                try {
                                    val restored = withContext(Dispatchers.IO) {
                                        database.insertEntry(deletedEntry, deletedDate.toString())
                                    }
                                    if (restored) {
                                        if (selectedDate == deletedDate) entries.add(deletedEntry)
                                        historyRefresh++
                                        recentlyDeletedEntry = null
                                        foodAddFeedback = "Przywrócono ${deletedEntry.product.name} do dziennika."
                                    } else {
                                        foodAddFeedback = "Nie udało się przywrócić wpisu. Sprawdź dziennik."
                                    }
                                } catch (error: Exception) {
                                    foodAddFeedback = "Nie udało się przywrócić wpisu: ${error.message ?: "błąd zapisu"}"
                                } finally {
                                    isRestoringDeletedEntry = false
                                }
                            }
                        }
                    }, enabled = !isRestoringDeletedEntry) { Text(if (isRestoringDeletedEntry) "Przywracanie…" else "Cofnij") }
                }
            }
        }
    }

    entryPendingDelete?.let { entry ->
        AlertDialog(
            onDismissRequest = { entryPendingDelete = null },
            title = { Text("Usunąć wpis z dziennika?") },
            text = { Text("Produkt: ${entry.product.name}\nIlość: ${formatAmount(entry.amountGrams)} ${if (entry.product.nutritionBasis == NutritionBasis.MILLILITERS) "ml" else "g"}\nWartość zostanie odjęta od podsumowania dnia.") },
            confirmButton = {
                TextButton(onClick = {
                    if (!isDeletingEntry) {
                        isDeletingEntry = true
                        val deletedDate = selectedDate
                        templateScope.launch {
                            try {
                                val deleted = withContext(Dispatchers.IO) { database.deleteEntry(entry.id) }
                                if (deleted) {
                                    if (selectedDate == deletedDate) entries.removeAll { it.id == entry.id }
                                    recentlyDeletedEntry = entry to deletedDate
                                    historyRefresh++
                                } else {
                                    foodAddFeedback = "Nie udało się usunąć wpisu. Spróbuj ponownie."
                                }
                                entryPendingDelete = null
                            } catch (error: Exception) {
                                foodAddFeedback = "Nie udało się usunąć wpisu: ${error.message ?: "błąd zapisu"}"
                            } finally {
                                isDeletingEntry = false
                            }
                        }
                    }
                }, enabled = !isDeletingEntry) { Text(if (isDeletingEntry) "Usuwanie…" else "Usuń wpis") }
            },
            dismissButton = { TextButton(onClick = { entryPendingDelete = null }) { Text("Anuluj") } }
        )
    }

    selectedEntryForEdit?.let { entry ->
        AlertDialog(
            onDismissRequest = { if (!isSavingEntryEdit) selectedEntryForEdit = null },
            title = { Text("Edytuj ilość produktu") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(entry.product.name)
                    OutlinedTextField(
                        value = editAmount,
                        onValueChange = { raw ->
                            val filtered = raw.filter { it.isDigit() || it == '.' || it == ',' }.take(12)
                            val separatorIndex = filtered.indexOfFirst { it == '.' || it == ',' }
                            editAmount = if (separatorIndex < 0) filtered else filtered.substring(0, separatorIndex + 1) +
                                filtered.substring(separatorIndex + 1).filterNot { it == '.' || it == ',' }
                            editAmountError = null
                        },
                        label = { Text("Ilość w ${if (entry.product.nutritionBasis == NutritionBasis.MILLILITERS) "ml" else "g"}") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    val editStep = MealQuantityAdjustmentPolicy.steps(entry.product).firstOrNull() ?: 5.0
                    val editUnit = if (entry.product.nutritionBasis == NutritionBasis.MILLILITERS) "ml" else "g"
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        OutlinedButton(
                            onClick = {
                                editAmount = MealQuantityAdjustmentPolicy.adjust(editAmount, -editStep) ?: editAmount
                                editAmountError = null
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("−${formatAmount(editStep)} $editUnit") }
                        OutlinedButton(
                            onClick = {
                                val adjusted = MealQuantityAdjustmentPolicy.adjust(editAmount, editStep)
                                if (adjusted == null) editAmountError = "Ilość nie może być mniejsza od zera ani przekraczać 100 000 $editUnit."
                                else { editAmount = adjusted; editAmountError = null }
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("+${formatAmount(editStep)} $editUnit") }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        QuickAmountPresetCatalog.forProduct(entry.product).forEach { preset ->
                            OutlinedButton(onClick = { editAmount = formatAmount(preset); editAmountError = null }, modifier = Modifier.weight(1f)) {
                                Text("${formatAmount(preset)} $editUnit", fontSize = 9.sp)
                            }
                        }
                    }
                    editAmount.toDoubleOrNullFlexible()
                        ?.takeIf { it.isFinite() && it in 0.000001..100000.0 }
                        ?.let { previewAmount ->
                            val factor = previewAmount / entry.amountGrams
                            Text(
                                "Po zmianie: ${(entry.caloriesKcal * factor).toInt()} kcal · B ${formatAmount(entry.proteinGrams * factor)} g · T ${formatAmount(entry.fatGrams * factor)} g · W ${formatAmount(entry.carbohydratesGrams * factor)} g",
                                color = Mint,
                                fontSize = 10.sp
                            )
                        }
                    editAmountError?.let { Text(it, color = Color(0xFFFF8A80), fontSize = 11.sp) }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val amount = editAmount.toDoubleOrNullFlexible()
                    if (amount == null || !amount.isFinite() || amount !in 0.000001..100000.0) {
                        editAmountError = "Podaj ilość od 0,000001 do 100 000 ${if (entry.product.nutritionBasis == NutritionBasis.MILLILITERS) "ml" else "g"}."
                    } else if (!isSavingEntryEdit) {
                        isSavingEntryEdit = true
                        templateScope.launch {
                            try {
                                val updated = withContext(Dispatchers.IO) {
                                    database.updateEntryAmount(entry.id, amount)
                                }
                                if (updated) {
                                    val index = entries.indexOfFirst { it.id == entry.id }
                                    if (index >= 0) entries[index] = entry.copy(amountGrams = amount)
                                    historyRefresh++
                                    selectedEntryForEdit = null
                                    editAmountError = null
                                } else {
                                    editAmountError = "Nie udało się zapisać zmiany. Spróbuj ponownie."
                                }
                            } catch (error: Exception) {
                                editAmountError = "Nie udało się zapisać zmiany: ${error.message ?: "błąd zapisu"}"
                            } finally {
                                isSavingEntryEdit = false
                            }
                        }
                    }
                }, enabled = !isSavingEntryEdit) { Text(if (isSavingEntryEdit) "Zapisywanie…" else "Zapisz") }
            },
            dismissButton = {
                TextButton(onClick = { selectedEntryForEdit = null }, enabled = !isSavingEntryEdit) { Text("Anuluj") }
            }
        )
    }
}


@Composable
private fun BodyWeightCard(
    entries: List<BodyWeightEntry>,
    onSave: (LocalDate, Double) -> Boolean,
    onDelete: (String) -> Boolean,
    onRestore: (BodyWeightEntry) -> Boolean,
    onExport: () -> Unit
) {
    var weightInput by remember(entries.isEmpty()) { mutableStateOf(if (entries.isEmpty()) "86" else "") }
    var dateInput by remember { mutableStateOf(LocalDate.now().toString()) }
    var selectedRange by remember { mutableIntStateOf(30) }
    var rollingWindowDays by remember { mutableIntStateOf(7) }
    var message by remember { mutableStateOf<String?>(null) }
    var pendingWeightDeleteId by remember { mutableStateOf<String?>(null) }
    var pendingWeightOverwrite by remember { mutableStateOf<Pair<LocalDate, Double>?>(null) }
    var editingWeightId by remember { mutableStateOf<String?>(null) }
    var showAllWeightEntries by remember { mutableStateOf(false) }
    var deletedWeightForUndo by remember { mutableStateOf<BodyWeightEntry?>(null) }
    val today = LocalDate.now()
    val from = today.minusDays((selectedRange - 1).toLong())
    val visible = entries.filter { it.date in from..today }.sortedBy { it.date }
    val longestMeasurementGapDays = visible.zipWithNext().maxOfOrNull { (first, second) ->
        java.time.temporal.ChronoUnit.DAYS.between(first.date, second.date).toInt()
    } ?: 0
    val sortedEntries = entries.sortedByDescending { it.date }
    val recent = if (showAllWeightEntries) sortedEntries else sortedEntries.take(7)
    val latest = sortedEntries.firstOrNull()
    val previous = sortedEntries.getOrNull(1)
    val selectedDateExisting = runCatching { LocalDate.parse(dateInput) }.getOrNull()
        ?.let { selectedDate -> entries.firstOrNull { it.date == selectedDate } }
    val undoDateOccupied = deletedWeightForUndo?.let { deleted ->
        entries.any { it.date == deleted.date }
    } == true
    val adjustmentBase = weightInput.replace(',', '.').toDoubleOrNull() ?: latest?.weightKg
    val latestDelta = if (latest != null && previous != null) latest.weightKg - previous.weightKg else null
    val daysBetweenLatestMeasurements = if (latest != null && previous != null)
        java.time.temporal.ChronoUnit.DAYS.between(previous.date, latest.date).toInt() else null
    val daysSinceLatest = latest?.let { java.time.temporal.ChronoUnit.DAYS.between(it.date, today).toInt() }
    val rollingFrom = today.minusDays((rollingWindowDays - 1).toLong())
    val average = BodyWeightTrendCalculator.average(entries, rollingFrom, today)
    val rollingMedian = BodyWeightTrendCalculator.rollingMedian(entries, today, windowDays = rollingWindowDays)
    val rollingMeasurementCount = BodyWeightTrendCalculator.measurementCount(entries, rollingFrom, today)
    val rangeAverage = BodyWeightTrendCalculator.average(entries, from, today)
    val change = BodyWeightTrendCalculator.change(entries, from, today)
    val weeklyRate = BodyWeightTrendCalculator.weeklyRate(entries, from, today)
    val regressionTrend = BodyWeightTrendCalculator.linearTrendWeeklyRate(entries, from, today)

    Card(colors = CardDefaults.cardColors(containerColor = ForestCard), shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Historia masy ciała", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            latest?.let { last ->
                Text(
                    "Ostatni pomiar: ${String.format(java.util.Locale("pl", "PL"), "%.2f", last.weightKg)} kg · ${last.date.format(java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy"))}",
                    color = Mint, fontWeight = FontWeight.SemiBold, fontSize = 13.sp
                )
                Text(
                    when {
                        daysSinceLatest == 0 -> "Pomiar z dzisiaj"
                        daysSinceLatest == 1 -> "Ostatni pomiar był wczoraj"
                        else -> "Od ostatniego pomiaru minęło $daysSinceLatest dni"
                    },
                    color = Pale,
                    fontSize = 10.sp
                )
                if (daysSinceLatest != null && daysSinceLatest >= 14) {
                    Text("Uwaga: trend może nie odzwierciedlać aktualnej wagi — ostatni pomiar jest sprzed co najmniej 14 dni.", color = Color(0xFFFFB36B), fontSize = 10.sp)
                }
                latestDelta?.let { delta ->
                    val prefix = if (delta > 0) "+" else ""
                    Text(
                        "Zmiana względem poprzedniego pomiaru: $prefix${String.format(java.util.Locale("pl", "PL"), "%.2f", delta)} kg · odstęp: $daysBetweenLatestMeasurements dni",
                        color = if (delta > 0) Color(0xFFFFB36B) else Mint,
                        fontSize = 11.sp
                    )
                }
            } ?: Text("Nie masz jeszcze zapisanych pomiarów.", color = Pale, fontSize = 11.sp)
            Text(
                if (editingWeightId == null) "Możesz dopisać także wcześniejszy pomiar. Ponowny zapis tej samej daty zastąpi poprzedni."
                else "Tryb edycji: zmień wagę pomiaru. Data pozostaje bez zmian.",
                color = Pale,
                fontSize = 11.sp
            )
            if (editingWeightId == null && weightInput.isNotBlank()) {
                TextButton(onClick = { weightInput = "" }, modifier = Modifier.align(Alignment.End)) {
                    Text("Wyczyść wpisaną wagę")
                }
            }
            OutlinedTextField(
                value = dateInput,
                onValueChange = { raw -> dateInput = raw.filter { it.isDigit() || it == '-' }.take(10) },
                label = { Text("Data pomiaru (RRRR-MM-DD)") },
                modifier = Modifier.fillMaxWidth(),
                enabled = editingWeightId == null,
                singleLine = true
            )
            listOf(
                listOf("Dziś" to today, "Wczoraj" to today.minusDays(1), "7 dni temu" to today.minusDays(7)),
                listOf("14 dni temu" to today.minusDays(14), "30 dni temu" to today.minusDays(30), "90 dni temu" to today.minusDays(90))
            ).forEach { dateRow ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    dateRow.forEach { (label, date) ->
                        OutlinedButton(onClick = { dateInput = date.toString() }, enabled = editingWeightId == null, modifier = Modifier.weight(1f)) {
                            Text(label, fontSize = 9.sp)
                        }
                    }
                }
            }
            selectedDateExisting?.takeIf { it.id != editingWeightId }?.let { existing ->
                Text(
                    "Dla ${existing.date.format(java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy"))} zapisano już ${String.format(java.util.Locale.US, "%.2f", existing.weightKg)} kg — nowy zapis zapyta o zastąpienie.",
                    color = Color(0xFFFFB36B),
                    fontSize = 10.sp
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = weightInput,
                    onValueChange = { raw ->
                        val filtered = raw.filter { it.isDigit() || it == '.' || it == ',' }.take(8)
                        val separatorIndex = filtered.indexOfFirst { it == '.' || it == ',' }
                        weightInput = if (separatorIndex < 0) filtered else {
                            filtered.substring(0, separatorIndex + 1) +
                                filtered.substring(separatorIndex + 1).filter { it.isDigit() }.take(2)
                        }
                    },
                    label = { Text("Waga (kg)") },
                    modifier = Modifier.weight(1f),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
                Button(onClick = {
                    val date = runCatching { LocalDate.parse(dateInput) }.getOrNull()
                    val parsed = weightInput.replace(',', '.').toDoubleOrNull()
                    if (date == null || date.isAfter(today)) {
                        message = "Podaj prawidłową datę nie późniejszą niż dziś."
                    } else if (parsed == null || !parsed.isFinite() || parsed !in 25.0..350.0) {
                        message = "Podaj prawidłową wagę od 25 do 350 kg."
                    } else {
                        val existingOnDate = entries.firstOrNull { it.date == date }
                        if (existingOnDate != null && existingOnDate.id != editingWeightId) {
                            pendingWeightOverwrite = date to parsed
                        } else if (onSave(date, parsed)) {
                            val wasEditing = editingWeightId != null
                            weightInput = ""
                            dateInput = today.toString()
                            editingWeightId = null
                            deletedWeightForUndo = null
                            message = if (wasEditing) "Zaktualizowano pomiar." else "Zapisano pomiar."
                        } else message = "Nie udało się zapisać pomiaru."
                    }
                }, enabled = weightInput.isNotBlank()) {
                    Text(if (editingWeightId == null) "Zapisz" else "Zapisz zmiany")
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                if (latest != null) {
                    OutlinedButton(onClick = { weightInput = String.format(java.util.Locale.US, "%.2f", latest.weightKg) }, modifier = Modifier.weight(1.3f)) {
                        Text("Ostatnia waga", fontSize = 10.sp)
                    }
                }
                OutlinedButton(
                    onClick = { adjustmentBase?.let { weightInput = String.format(java.util.Locale.US, "%.2f", (it - 0.1).coerceAtLeast(25.0)) } },
                    enabled = adjustmentBase != null && adjustmentBase > 25.0,
                    modifier = Modifier.weight(1f)
                ) { Text("−0,1 kg", fontSize = 10.sp) }
                OutlinedButton(
                    onClick = { adjustmentBase?.let { weightInput = String.format(java.util.Locale.US, "%.2f", (it + 0.1).coerceAtMost(350.0)) } },
                    enabled = adjustmentBase != null && adjustmentBase < 350.0,
                    modifier = Modifier.weight(1f)
                ) { Text("+0,1 kg", fontSize = 10.sp) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(7, 30, 90, 365).forEach { days ->
                    if (selectedRange == days) Button(onClick = { selectedRange = days }) { Text("$days dni") }
                    else OutlinedButton(onClick = { selectedRange = days }) { Text("$days dni") }
                }
            }
            if (visible.isNotEmpty()) {
                Text("Wykres masy ciała · $selectedRange dni · ${visible.size} pomiarów", color = Pale, fontSize = 12.sp)
                BodyWeightLineChart(entries = visible)
                if (longestMeasurementGapDays >= 14) {
                    Text("Najdłuższa przerwa między pomiarami w tym zakresie: $longestMeasurementGapDays dni. Linia łączy pomiary, nie pokazuje codziennych danych.", color = Pale, fontSize = 10.sp)
                }
                if (visible.size == 1) {
                    Text("W tym zakresie jest tylko jeden pomiar — nie da się jeszcze określić zmiany ani tempa.", color = Color(0xFFFFB36B), fontSize = 10.sp)
                } else if (visible.size == 2) {
                    Text("Trend w tym zakresie jest orientacyjny — opiera się tylko na dwóch pomiarach.", color = Pale, fontSize = 10.sp)
                }
                change?.let {
                    val sign = if (it > 0) "+" else ""
                    val firstDate = visible.first().date.format(java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy"))
                    val lastDate = visible.last().date.format(java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy"))
                    Text(
                        "Zmiana w okresie ($firstDate–$lastDate): $sign${String.format(java.util.Locale("pl", "PL"), "%.2f", it)} kg",
                        color = Mint, fontWeight = FontWeight.SemiBold
                    )
                }
                weeklyRate?.let {
                    val sign = if (it > 0) "+" else ""
                    val first = visible.first()
                    val last = visible.last()
                    Text(
                        "Tempo między pomiarami (${first.date.format(java.time.format.DateTimeFormatter.ofPattern("dd.MM"))}–${last.date.format(java.time.format.DateTimeFormatter.ofPattern("dd.MM"))}): $sign${String.format(java.util.Locale("pl", "PL"), "%.2f", it)} kg / tydzień",
                        color = Pale, fontSize = 11.sp
                    )
                }
                regressionTrend?.let {
                    val sign = if (it > 0) "+" else ""
                    Text("Wygładzony trend z wszystkich pomiarów: $sign${String.format(java.util.Locale("pl", "PL"), "%.2f", it)} kg / tydzień", color = Mint, fontWeight = FontWeight.SemiBold, fontSize = 11.sp)
                    val directionLabel = when (BodyWeightTrendCalculator.direction(it)) {
                        pl.michakrzycha.app.data.BodyWeightTrendDirection.DECREASING -> "Trend spadkowy"
                        pl.michakrzycha.app.data.BodyWeightTrendDirection.STABLE -> "Trend stabilny"
                        pl.michakrzycha.app.data.BodyWeightTrendDirection.INCREASING -> "Trend wzrostowy"
                        null -> "Brak wystarczających danych do oceny trendu"
                    }
                    Text("$directionLabel · klasyfikacja uwzględnia pasmo neutralne ±0,10 kg/tydzień", color = Pale, fontSize = 10.sp)
                }
            } else {
                Text("Brak pomiarów w wybranym okresie. Zmień zakres lub dodaj pomiar.", color = Pale, fontSize = 11.sp)
            }
            if (visible.isNotEmpty()) {
                val median = BodyWeightTrendCalculator.median(entries, from, today)
                val minimum = BodyWeightTrendCalculator.minimum(entries, from, today)
                val maximum = BodyWeightTrendCalculator.maximum(entries, from, today)
                val measurementCount = BodyWeightTrendCalculator.measurementCount(entries, from, today)
                val averageInterval = BodyWeightTrendCalculator.averageIntervalDays(entries, from, today)
                rangeAverage?.let {
                    Text("Średnia w wybranym okresie: ${String.format(java.util.Locale("pl", "PL"), "%.2f", it)} kg", color = Mint, fontWeight = FontWeight.SemiBold)
                }
                if (median != null && minimum != null && maximum != null) {
                    Text(
                        "Mediana: ${String.format(java.util.Locale("pl", "PL"), "%.2f", median)} kg · zakres: ${String.format(java.util.Locale("pl", "PL"), "%.2f", minimum)}–${String.format(java.util.Locale("pl", "PL"), "%.2f", maximum)} kg",
                        color = Pale, fontSize = 11.sp
                    )
                    val minimumEntry = visible.minByOrNull { it.weightKg }
                    val maximumEntry = visible.maxByOrNull { it.weightKg }
                    if (minimumEntry != null && maximumEntry != null) {
                        Text(
                            "Minimum: ${String.format(java.util.Locale("pl", "PL"), "%.2f", minimumEntry.weightKg)} kg (${minimumEntry.date.format(java.time.format.DateTimeFormatter.ofPattern("dd.MM"))}) · maksimum: ${String.format(java.util.Locale("pl", "PL"), "%.2f", maximumEntry.weightKg)} kg (${maximumEntry.date.format(java.time.format.DateTimeFormatter.ofPattern("dd.MM"))})",
                            color = Pale, fontSize = 10.sp
                        )
                    }
                }
                Text(
                    "Pomiary w okresie: $measurementCount" +
                        (averageInterval?.let { " · średnio co ${String.format(java.util.Locale("pl", "PL"), "%.1f", it)} dni" } ?: ""),
                    color = Pale, fontSize = 11.sp
                )
            }
            Text("Wygładzanie krótkoterminowe", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(7, 14, 30).forEach { days ->
                    if (rollingWindowDays == days) Button(onClick = { rollingWindowDays = days }, modifier = Modifier.weight(1f)) { Text("$days dni") }
                    else OutlinedButton(onClick = { rollingWindowDays = days }, modifier = Modifier.weight(1f)) { Text("$days dni") }
                }
            }
            if (average != null || rollingMedian != null) {
                average?.let {
                    Text("Średnia z ostatnich $rollingWindowDays dni: ${String.format(java.util.Locale.US, "%.2f", it)} kg", color = Mint, fontWeight = FontWeight.SemiBold)
                }
                rollingMedian?.let {
                    Text("Mediana z ostatnich $rollingWindowDays dni: ${String.format(java.util.Locale.US, "%.2f", it)} kg · odporna na pojedynczy nietypowy pomiar", color = Pale, fontSize = 11.sp)
                }
                Text("Liczba rzeczywistych pomiarów w tym oknie: $rollingMeasurementCount", color = Pale, fontSize = 10.sp)
                if (rollingMeasurementCount < 3) {
                    Text("Mało danych: średnia i mediana mogą być niereprezentatywne. Dodaj kolejne pomiary.", color = Color(0xFFFFB36B), fontSize = 10.sp)
                }
                if (average != null && rollingMedian != null) {
                    val difference = average - rollingMedian
                    val sign = if (difference > 0) "+" else ""
                    Text("Różnica średnia–mediana: $sign${String.format(java.util.Locale.US, "%.2f", difference)} kg", color = Pale, fontSize = 10.sp)
                }
            } else {
                Text("Dodaj pomiary, aby zobaczyć średnią i medianę z $rollingWindowDays dni.", color = Pale, fontSize = 11.sp)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(if (showAllWeightEntries) "Cała historia" else "Ostatnie pomiary", color = Color.White, fontWeight = FontWeight.SemiBold)
                    Text("Łącznie zapisano: ${entries.size}", color = Pale, fontSize = 9.sp)
                }
                TextButton(onClick = onExport, enabled = entries.isNotEmpty()) { Text("Eksport CSV") }
            }
            recent.forEach { entry ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        val dateLabel = when (entry.date) {
                            today -> "Dziś"
                            today.minusDays(1) -> "Wczoraj"
                            else -> entry.date.format(java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy"))
                        }
                        Text("$dateLabel · ${String.format(java.util.Locale.US, "%.2f", entry.weightKg)} kg", color = Color.White, fontSize = 12.sp)
                        if (editingWeightId == entry.id) Text("Aktualnie edytujesz ten pomiar", color = Mint, fontSize = 9.sp)
                    }
                    TextButton(onClick = {
                        dateInput = entry.date.toString()
                        weightInput = String.format(java.util.Locale.US, "%.2f", entry.weightKg)
                        editingWeightId = entry.id
                        message = "Wczytano pomiar do edycji."
                    }) { Text("Edytuj") }
                    TextButton(onClick = { pendingWeightDeleteId = entry.id }) { Text("Usuń") }
                }
            }
            deletedWeightForUndo?.let { deleted ->
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "Usunięto: ${deleted.date.format(java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy"))} · ${String.format(java.util.Locale.US, "%.2f", deleted.weightKg)} kg",
                        color = Pale, fontSize = 10.sp, modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        enabled = !undoDateOccupied,
                        onClick = {
                            if (onRestore(deleted)) {
                                message = "Przywrócono pomiar z ${deleted.date}."
                                deletedWeightForUndo = null
                            } else {
                                message = "Nie przywrócono pomiaru — ta data może już zawierać nowszy wpis."
                            }
                        }
                    ) { Text("Cofnij") }
                }
                if (undoDateOccupied) {
                    Text("Nie można cofnąć: w historii istnieje już inny pomiar z tej daty. Aplikacja nie nadpisze go automatycznie.", color = Color(0xFFFFB36B), fontSize = 10.sp)
                }
            }
            if (entries.size > 7) {
                TextButton(onClick = { showAllWeightEntries = !showAllWeightEntries }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (showAllWeightEntries) "Pokaż tylko 7 ostatnich" else "Pokaż całą historię (${entries.size})")
                }
            }
            if (editingWeightId != null) {
                TextButton(onClick = {
                    editingWeightId = null
                    weightInput = ""
                    dateInput = today.toString()
                    message = "Anulowano edycję."
                }, modifier = Modifier.fillMaxWidth()) { Text("Anuluj edycję") }
            }
            message?.let { Text(it, color = Pale, fontSize = 11.sp) }
        }
    }
    val overwriteRequest = pendingWeightOverwrite
    if (overwriteRequest != null) {
        val overwriteDate = overwriteRequest.first
        val overwriteValue = overwriteRequest.second
        val previousValue = entries.firstOrNull { it.date == overwriteDate }?.weightKg
        val previousValueText = if (previousValue == null) "—" else String.format(java.util.Locale("pl", "PL"), "%.2f", previousValue)
        AlertDialog(
            onDismissRequest = { pendingWeightOverwrite = null },
            title = { Text("Zastąpić pomiar z tej daty?") },
            text = { Text("Dla $overwriteDate masz już zapisane $previousValueText kg. Nowy pomiar to ${String.format(java.util.Locale("pl", "PL"), "%.2f", overwriteValue)} kg. Potwierdź, jeśli chcesz zastąpić poprzednią wartość.") },
            confirmButton = {
                TextButton(onClick = {
                    if (onSave(overwriteDate, overwriteValue)) {
                        weightInput = ""
                        dateInput = today.toString()
                        editingWeightId = null
                        deletedWeightForUndo = null
                        message = "Zapisano pomiar z wybranej daty."
                    } else message = "Nie udało się zapisać pomiaru."
                    pendingWeightOverwrite = null
                }) { Text("Zastąp pomiar") }
            },
            dismissButton = {
                TextButton(onClick = { pendingWeightOverwrite = null }) { Text("Anuluj") }
            }
        )
    }
    pendingWeightDeleteId?.let { id ->
        val item = entries.firstOrNull { it.id == id }
        AlertDialog(
            onDismissRequest = { pendingWeightDeleteId = null },
            title = { Text("Usunąć pomiar masy ciała?") },
            text = { Text(item?.let { "${it.date} · ${String.format(java.util.Locale("pl", "PL"), "%.2f", it.weightKg)} kg" } ?: "Ten pomiar zostanie usunięty z historii.") },
            confirmButton = {
                TextButton(onClick = {
                    if (item != null && onDelete(id)) {
                        deletedWeightForUndo = item
                        message = "Usunięto pomiar z ${item.date}. Możesz cofnąć tę operację."
                    } else {
                        message = "Nie udało się usunąć pomiaru. Odśwież historię i spróbuj ponownie."
                    }
                    pendingWeightDeleteId = null
                }) { Text("Usuń pomiar") }
            },
            dismissButton = { TextButton(onClick = { pendingWeightDeleteId = null }) { Text("Anuluj") } }
        )
    }
}

@Composable
private fun BodyWeightLineChart(entries: List<BodyWeightEntry>) {
    if (entries.isEmpty()) return
    val sorted = entries.sortedBy { it.date }
    val minWeight = sorted.minOf { it.weightKg }
    val maxWeight = sorted.maxOf { it.weightKg }
    val rawSpread = maxWeight - minWeight
    val verticalPaddingKg = maxOf(0.25, rawSpread * 0.12)
    val chartMin = (minWeight - verticalPaddingKg).coerceAtLeast(0.0)
    val chartMax = maxWeight + verticalPaddingKg
    val chartSpread = (chartMax - chartMin).coerceAtLeast(0.5)
    val firstDate = sorted.first().date
    val lastDate = sorted.last().date
    val totalDays = java.time.temporal.ChronoUnit.DAYS.between(firstDate, lastDate).coerceAtLeast(1L)

    val chartMiddle = (chartMin + chartMax) / 2.0
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text("${String.format(java.util.Locale.US, "%.1f", chartMax)} kg", color = Pale, fontSize = 9.sp)
        Text("${String.format(java.util.Locale.US, "%.1f", chartMiddle)} kg", color = Pale, fontSize = 9.sp)
        Text("${String.format(java.util.Locale.US, "%.1f", chartMin)} kg", color = Pale, fontSize = 9.sp)
    }
    Canvas(Modifier.fillMaxWidth().height(150.dp)) {
        val horizontalPadding = 12.dp.toPx()
        val verticalPadding = 10.dp.toPx()
        val plotWidth = (size.width - horizontalPadding * 2).coerceAtLeast(1f)
        val plotHeight = (size.height - verticalPadding * 2).coerceAtLeast(1f)
        repeat(3) { index ->
            val y = verticalPadding + plotHeight * index / 2f
            drawLine(
                Pale.copy(alpha = 0.22f),
                Offset(horizontalPadding, y),
                Offset(size.width - horizontalPadding, y),
                strokeWidth = 1.dp.toPx()
            )
        }
        // X position represents elapsed calendar days, not the ordinal number of a measurement.
        val points = sorted.map { entry ->
            val elapsedDays = java.time.temporal.ChronoUnit.DAYS.between(firstDate, entry.date)
            val x = if (firstDate == lastDate) horizontalPadding + plotWidth / 2f
                else horizontalPadding + plotWidth * (elapsedDays.toFloat() / totalDays.toFloat())
            val y = verticalPadding + plotHeight * (1f - ((entry.weightKg - chartMin) / chartSpread).toFloat())
            Offset(x, y)
        }
        points.zipWithNext().forEach { (start, end) ->
            drawLine(Mint, start, end, strokeWidth = 3.dp.toPx())
        }
        points.forEach { point ->
            drawCircle(Color.White, radius = 4.dp.toPx(), center = point)
            drawCircle(Mint, radius = 2.dp.toPx(), center = point)
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(firstDate.format(java.time.format.DateTimeFormatter.ofPattern("dd.MM.yy")), color = Pale, fontSize = 9.sp)
        Text(lastDate.format(java.time.format.DateTimeFormatter.ofPattern("dd.MM.yy")), color = Pale, fontSize = 9.sp)
    }
}
@Composable
private fun UserProfileCard(
    profile: UserProfile,
    initiallyExpanded: Boolean,
    onSave: (UserProfile) -> Unit
) {
    var expanded by remember { mutableStateOf(initiallyExpanded) }
    var weight by remember(profile) { mutableStateOf(profile.weightKg.toString()) }
    var age by remember(profile) { mutableStateOf(profile.ageYears.toString()) }
    var height by remember(profile) { mutableStateOf(profile.heightCm.toString()) }
    var sex by remember(profile) { mutableStateOf(profile.sex) }
    var activity by remember(profile) { mutableStateOf(profile.activity) }
    var goal by remember(profile) { mutableStateOf(profile.goal) }
    val parsed = UserProfile(
        weightKg = weight.replace(',', '.').toDoubleOrNull() ?: Double.NaN,
        ageYears = age.toIntOrNull() ?: -1,
        heightCm = height.replace(',', '.').toDoubleOrNull() ?: Double.NaN,
        sex = sex,
        activity = activity,
        goal = goal
    )
    val profileValidationMessage = when {
        !parsed.weightKg.isFinite() || parsed.weightKg !in 25.0..350.0 -> "Masa ciała: wpisz wartość od 25 do 350 kg."
        parsed.ageYears !in 15..100 -> "Wiek: wpisz wartość od 15 do 100 lat."
        !parsed.heightCm.isFinite() || parsed.heightCm !in 100.0..230.0 -> "Wzrost: wpisz wartość od 100 do 230 cm."
        else -> null
    }
    Card(colors = CardDefaults.cardColors(containerColor = ForestCard), shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Twój profil i cele", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                TextButton(onClick = { expanded = !expanded }) { Text(if (expanded) "Zwiń" else "Edytuj") }
            }
            if (parsed.isValid()) {
                Text("BMI: ${String.format(java.util.Locale.US, "%.1f", parsed.bmi)} · ${parsed.bmiCategory}", color = Mint, fontWeight = FontWeight.Bold)
                Text("Podstawowa przemiana materii: ${parsed.bmr.toInt()} kcal", color = Pale, fontSize = 12.sp)
                Text("Szacowane utrzymanie: ${parsed.maintenanceCalories.toInt()} kcal · cel: ${parsed.recommendedCalories} kcal", color = Color.White, fontSize = 13.sp)
            } else {
                Text("Uzupełnij dane profilu, aby obliczyć BMI i orientacyjne zapotrzebowanie.", color = Pale, fontSize = 12.sp)
            }
            if (expanded) {
                OutlinedTextField(
                    value = weight,
                    onValueChange = { weight = normalizeDecimalInput(it) },
                    label = { Text("Waga (kg)", color = Pale) },
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = Color.White),
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
                OutlinedTextField(
                    value = age,
                    onValueChange = { age = it.filter(Char::isDigit).take(3) },
                    label = { Text("Wiek (lata)", color = Pale) },
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = Color.White),
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                OutlinedTextField(
                    value = height,
                    onValueChange = { height = normalizeDecimalInput(it) },
                    label = { Text("Wzrost (cm)", color = Pale) },
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = Color.White),
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
                Text("Płeć używana we wzorze metabolicznym", color = Pale, fontSize = 11.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { sex = BiologicalSex.FEMALE }) { Text(if (sex == BiologicalSex.FEMALE) "✓ Kobieta" else "Kobieta") }
                    OutlinedButton(onClick = { sex = BiologicalSex.MALE }) { Text(if (sex == BiologicalSex.MALE) "✓ Mężczyzna" else "Mężczyzna") }
                }
                Text("Aktywność", color = Pale, fontSize = 11.sp)
                ActivityLevel.values().forEach { level ->
                    if (activity == level) {
                        Button(onClick = { activity = level }, modifier = Modifier.fillMaxWidth()) { Text("✓ ${level.label}") }
                    } else {
                        OutlinedButton(onClick = { activity = level }, modifier = Modifier.fillMaxWidth()) { Text(level.label) }
                    }
                }
                Text("Kierunek celu", color = Pale, fontSize = 11.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    NutritionGoal.values().forEach { option ->
                        if (goal == option) {
                            Button(onClick = { goal = option }, modifier = Modifier.weight(1f)) { Text("✓ ${option.label}", fontSize = 10.sp) }
                        } else {
                            OutlinedButton(onClick = { goal = option }, modifier = Modifier.weight(1f)) { Text(option.label, fontSize = 10.sp) }
                        }
                    }
                }
                profileValidationMessage?.let { Text(it, color = Color(0xFFFFB36B), fontSize = 11.sp) }
                if (parsed.isValid()) {
                    Text("Proponowane makro: B ${parsed.recommendedDailyGoals().proteinGrams.toInt()} g · T ${parsed.recommendedDailyGoals().fatGrams.toInt()} g · W ${parsed.recommendedDailyGoals().carbohydratesGrams.toInt()} g", color = Mint, fontSize = 12.sp)
                }
                Button(onClick = { if (parsed.isValid()) { onSave(parsed); expanded = false } }, enabled = parsed.isValid(), modifier = Modifier.fillMaxWidth()) {
                    Text("Zapisz profil i ustaw cele dzienne")
                }
            }
            Text("BMI to wskaźnik orientacyjny dla dorosłych, nie diagnoza medyczna. Kalorie i makro są szacunkiem; można je później zmienić ręcznie.", color = Pale, fontSize = 10.sp)
        }
    }
}

@Composable
private fun NutritionHistoryCard(
    database: FoodDatabaseHelper,
    referenceDate: LocalDate,
    days: Int,
    onDaysChange: (Int) -> Unit,
    summary: NutritionHistorySummary?,
    calorieTarget: Double
) {
    var productSearch by remember { mutableStateOf("") }
    var productResults by remember { mutableStateOf<List<HistoryProductSummary>>(emptyList()) }
    var productSearchMessage by remember { mutableStateOf<String?>(null) }
    var searchingProducts by remember { mutableStateOf(false) }
    var productSearchRequestId by remember { mutableIntStateOf(0) }
    var selectedDayMealBreakdown by remember { mutableStateOf<List<MealNutritionBreakdown>>(emptyList()) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(referenceDate) {
        val dayEntries = withContext(Dispatchers.IO) {
            database.getEntriesForDate(referenceDate.toString())
        }
        selectedDayMealBreakdown = DailyNutritionCalculator.breakdownByMeal(dayEntries)
    }
    Card(colors = CardDefaults.cardColors(containerColor = ForestCard), shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Historia i statystyki", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text("Wyszukaj produkt w historii ${days}-dniowej kończącej się ${referenceDate.format(DateTimeFormatter.ofPattern("d.MM.yyyy"))}.", color = Pale, fontSize = 11.sp)
            OutlinedTextField(
                value = productSearch,
                onValueChange = {
                    productSearch = it.take(100)
                    productSearchRequestId++
                    productResults = emptyList()
                    productSearchMessage = null
                },
                label = { Text("Nazwa produktu") },
                trailingIcon = {
                    if (productSearch.isNotBlank()) TextButton(onClick = { productSearch = ""; productResults = emptyList(); productSearchMessage = null }) { Text("Wyczyść") }
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            if (productSearch.isNotBlank() && productSearch.trim().length < 2) {
                Text("Wpisz co najmniej 2 znaki, aby wyszukać produkt.", color = Pale, fontSize = 10.sp)
            }
            OutlinedButton(
                onClick = {
                    scope.launch {
                        searchingProducts = true
                        productResults = emptyList()
                        productSearchMessage = null
                        val requestId = ++productSearchRequestId
                        val query = productSearch.trim()
                        val through = referenceDate
                        val from = through.minusDays((days - 1).toLong())
                        try {
                            val grouped = withContext(Dispatchers.IO) {
                                database.getEntriesBetweenDates(from.toString(), through.toString())
                            }
                            val historyRows = grouped.flatMap { (date, rows) -> rows.map { java.time.LocalDate.parse(date) to it } }
                            val results = HistoryProductSummaryCalculator.search(historyRows, query, limit = 10, daysInRange = days, throughDate = through, fromDate = from)
                            if (requestId == productSearchRequestId) {
                                productResults = results
                                if (results.isEmpty()) productSearchMessage = "Brak pasujących produktów w okresie ${from} – ${through}."
                            }
                        } catch (_: Exception) {
                            if (requestId == productSearchRequestId) productSearchMessage = "Nie udało się odczytać historii."
                        } finally {
                            if (requestId == productSearchRequestId) searchingProducts = false
                        }
                    }
                },
                enabled = productSearch.trim().length >= 2 && !searchingProducts,
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (searchingProducts) "Szukam…" else "Szukaj w historii") }
            if (productResults.isNotEmpty()) Text("Znalezione produkty w historii: ${productResults.size}", color = Mint, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
            productResults.forEach { item ->
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(item.productName, color = Color.White, fontWeight = FontWeight.Medium, fontSize = 12.sp)
                    Text(
                        "${item.entryCount} wpisów · ${item.daysUsed} dni · ostatnio ${item.lastUsed.format(DateTimeFormatter.ofPattern("d.MM.yy"))}",
                        color = Pale, fontSize = 10.sp
                    )
                    Text(
                        "${item.total.caloriesKcal.toInt()} kcal  ·  B ${formatAmount(item.total.proteinGrams)} g  ·  T ${formatAmount(item.total.fatGrams)} g  ·  W ${formatAmount(item.total.carbohydratesGrams)} g",
                        color = Mint, fontSize = 10.sp
                    )
                    Text(
                        "Łącznie: ${formatAmount(item.totalAmount)} ${item.amountUnit} · średnio: ${formatAmount(item.averageAmount)} ${item.amountUnit}/wpis",
                        color = Pale, fontSize = 10.sp
                    )
                    Text(
                        "Typowa porcja (mediana): ${formatAmount(item.medianAmount)} ${item.amountUnit} · zakres: ${formatAmount(item.smallestAmount)}–${formatAmount(item.largestAmount)} ${item.amountUnit}",
                        color = Pale, fontSize = 10.sp
                    )
                    Text(
                        "Średnio ${item.averageCaloriesPerEntry.toInt()} kcal/wpis · ${item.averageCaloriesPerDayUsed.toInt()} kcal/dzień użycia",
                        color = Pale, fontSize = 10.sp
                    )
                    Text(
                        "Używany w ${item.daysUsed}/${days} dni (${item.usagePercentOfRange}%) · okres: ${item.firstUsed.format(DateTimeFormatter.ofPattern("d.MM.yy"))}–${item.lastUsed.format(DateTimeFormatter.ofPattern("d.MM.yy"))}",
                        color = Pale, fontSize = 10.sp
                    )
                    Text(
                        "Ostatnio: ${if (item.daysSinceLastUsed == 0) "dziś" else "${item.daysSinceLastUsed} dni temu"} · średni odstęp: ${formatAmount(item.averageDaysBetweenUses)} dni · najdłuższa przerwa: ${item.longestGapBetweenUses} dni",
                        color = Pale, fontSize = 10.sp
                    )
                }
            }
            productSearchMessage?.let { Text(it, color = Pale, fontSize = 11.sp) }
            Text("Średnie dzienne spożycie · razem z dniami bez wpisów", color = Pale, fontSize = 11.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { onDaysChange(7) }, enabled = days != 7) { Text("7 dni") }
                OutlinedButton(onClick = { onDaysChange(30) }, enabled = days != 30) { Text("30 dni") }
            }
            if (summary == null) {
                Text("Ładowanie historii…", color = Pale)
            } else {
                Text("Łącznie w okresie: ${summary.total.caloriesKcal.toInt()} kcal", color = Color.White, fontWeight = FontWeight.Bold)
                Text(
                    "Suma makro: B ${formatAmount(summary.total.proteinGrams)} g · T ${formatAmount(summary.total.fatGrams)} g · W ${formatAmount(summary.total.carbohydratesGrams)} g",
                    color = Mint, fontSize = 11.sp
                )
                val averageTargetPercent = if (calorieTarget > 0) (summary.average.caloriesKcal / calorieTarget * 100).toInt() else 0
                Text("Średnio: ${summary.average.caloriesKcal.toInt()} kcal / dzień · $averageTargetPercent% celu", color = Color.White, fontWeight = FontWeight.Bold)
                Text(
                    "B ${formatAmount(summary.average.proteinGrams)} g · T ${formatAmount(summary.average.fatGrams)} g · W ${formatAmount(summary.average.carbohydratesGrams)} g",
                    color = Mint, fontSize = 12.sp
                )
                Text(
                    "Dni z wpisami: ${summary.daysWithEntries}/$days · bez wpisów: ${summary.daysWithoutEntries}",
                    color = Pale, fontSize = 11.sp
                )
                Text(
                    "Średnia w dniach z wpisami: ${summary.averageOnRecordedDays.caloriesKcal.toInt()} kcal · B ${formatAmount(summary.averageOnRecordedDays.proteinGrams)} g",
                    color = Mint, fontSize = 11.sp
                )
                Text(
                    "Cel białka osiągnięty: ${summary.daysAtOrAboveProteinTarget} dni" +
                        (summary.proteinGoalHitPercentOfRecordedDays?.let { " · $it% zapisanych dni" } ?: ""),
                    color = Pale, fontSize = 11.sp
                )
                Text(
                    "Cel kalorii osiągnięty: ${summary.daysAtOrAboveCalorieTarget} dni" +
                        (summary.calorieGoalHitPercentOfRecordedDays?.let { " · $it% zapisanych dni" } ?: ""),
                    color = Pale, fontSize = 11.sp
                )
                Text(
                    "W granicach ±10% celu: ${summary.daysNearCalorieTarget} dni",
                    color = Pale, fontSize = 11.sp
                )
                Text(
                    "Regularność wpisów: najdłuższa seria ${summary.longestLoggingStreak} dni · obecna seria ${summary.endingLoggingStreak} dni",
                    color = Mint, fontSize = 11.sp, fontWeight = FontWeight.SemiBold
                )
                summary.bestCalorieDay?.let { best ->
                    Text("Najwyższe spożycie: ${best.date} · ${best.totals.caloriesKcal.toInt()} kcal", color = Pale, fontSize = 11.sp)
                }
                Text("Kalorie w kolejnych dniach · linia = Twój cel", color = Pale, fontSize = 11.sp)
                CaloriesHistoryChart(summary.points, calorieTarget)
                Text("Rozkład kalorii i białka · ${referenceDate}", color = Pale, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                selectedDayMealBreakdown.forEach { meal ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(meal.meal.label, color = Color.White, fontSize = 10.sp)
                        Text(
                            "${meal.totals.caloriesKcal.toInt()} kcal · B ${formatAmount(meal.totals.proteinGrams)} g · ${meal.calorieSharePercent}% kcal",
                            color = Mint, fontSize = 10.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CaloriesHistoryChart(points: List<DailyHistoryPoint>, target: Double) {
    val maxValue = maxOf(target, points.maxOfOrNull { it.totals.caloriesKcal } ?: 0.0, 1.0) * 1.12
    Canvas(Modifier.fillMaxWidth().height(132.dp)) {
        val horizontalPadding = 5.dp.toPx()
        val topPadding = 8.dp.toPx()
        val bottomPadding = 5.dp.toPx()
        val chartHeight = size.height - topPadding - bottomPadding
        val chartWidth = size.width - horizontalPadding * 2
        val slot = chartWidth / points.size.coerceAtLeast(1)
        val barWidth = (slot * if (points.size > 14) 0.55f else 0.62f).coerceAtLeast(2.dp.toPx())
        val targetY = topPadding + chartHeight * (1f - (target / maxValue).toFloat())
        drawLine(Color(0xFFFFC078), Offset(horizontalPadding, targetY), Offset(size.width - horizontalPadding, targetY), strokeWidth = 1.5.dp.toPx())
        points.forEachIndexed { index, point ->
            val value = point.totals.caloriesKcal
            val barHeight = (value / maxValue).toFloat() * chartHeight
            val left = horizontalPadding + slot * index + (slot - barWidth) / 2f
            drawRect(
                color = if (value >= target) Color(0xFFFFB36B) else Mint,
                topLeft = Offset(left, topPadding + chartHeight - barHeight),
                size = Size(barWidth, barHeight.coerceAtLeast(1.dp.toPx()))
            )
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(points.firstOrNull()?.date?.toString()?.takeLast(5) ?: "", color = Pale, fontSize = 9.sp)
        Text(points.lastOrNull()?.date?.toString()?.takeLast(5) ?: "", color = Pale, fontSize = 9.sp)
    }
}

@Composable
private fun MacroCard(label: String, status: NutrientStatus, modifier: Modifier) {
    Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = ForestCard), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.fillMaxWidth().padding(11.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text(label, color = Pale, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            Text("${status.consumed.toInt()} g", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
            Text("z ${status.target.toInt()} g", color = Pale, fontSize = 10.sp, maxLines = 1)
            Text("${status.consumedPercent}% celu", color = Mint, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
            ProgressBar(status.consumedPercent / 100.0)
            Text(
                if (status.isOverTarget) "+${status.excess.toInt()} g ponad cel" else "Zostało ${status.remaining.toInt()} g",
                color = if (status.isOverTarget) Color(0xFFFFB36B) else Mint,
                fontSize = 9.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2
            )
        }
    }
}

@Composable
private fun ProgressBar(progress: Double) {
    Box(
        Modifier.fillMaxWidth().height(7.dp)
            .background(Color(0xFF40564A), RoundedCornerShape(8.dp))
    ) {
        Box(
            Modifier.fillMaxWidth(progress.coerceIn(0.0, 1.0).toFloat())
                .height(7.dp).background(Mint, RoundedCornerShape(8.dp))
        )
    }
}

@Composable
private fun FoodCatalog(
    products: List<FoodProduct>,
    database: FoodDatabaseHelper,
    historyRefresh: Int,
    selectedMeal: MealType,
    onMealChange: (MealType) -> Unit,
    onProductsChanged: suspend () -> Unit,
    onAddEntry: suspend (FoodProduct, Double, Boolean) -> Boolean,
    onAddMeal: suspend (List<FoodEntry>) -> Boolean
) {
    var search by remember { mutableStateOf("") }
    // Local catalogue and Open Food Facts have independent submitted queries.
    // Typing never starts either search; each button commits only its own query.
    var submittedSearch by rememberSaveable { mutableStateOf("") }
    var onlineSubmittedSearch by rememberSaveable { mutableStateOf("") }
    var onlineMessage by remember { mutableStateOf<String?>(null) }
    var searchSuggestionsDismissed by remember { mutableStateOf(false) }
    var showLocalSearchSuggestions by remember { mutableStateOf(true) }
    var showMoreLocalResults by remember { mutableStateOf(false) }
    var showSandwichAddOns by remember { mutableStateOf(false) }
    var selectedIngredientTemplate by remember { mutableStateOf<String?>(null) }
    var suggestedAmountForSelection by remember { mutableStateOf<Double?>(null) }
    var suggestedIngredientName by remember { mutableStateOf<String?>(null) }
    var suggestionServings by rememberSaveable { mutableIntStateOf(1) }
    var servingScaleMessage by remember { mutableStateOf<String?>(null) }
    var skippedSuggestedIngredients by remember { mutableStateOf<Set<String>>(emptySet()) }
    var completedSuggestedIngredients by remember { mutableStateOf<Set<String>>(emptySet()) }
    var draftMealEntries by remember { mutableStateOf<List<FoodEntry>>(emptyList()) }
    var editingDraftEntry by remember { mutableStateOf<FoodEntry?>(null) }
    var draftEditAmount by remember { mutableStateOf("") }
    var draftEditError by remember { mutableStateOf<String?>(null) }
    var pendingSuggestedIngredient by remember { mutableStateOf<String?>(null) }
    var isAddingSuggestedIngredient by remember { mutableStateOf(false) }
    var isLoadingMealTemplate by remember { mutableStateOf(false) }
    var pendingMealTemplateId by remember { mutableStateOf<String?>(null) }
    var amount by remember { mutableStateOf("100") }
    var amountMode by remember { mutableStateOf("g") }
    var unitWeight by remember { mutableStateOf("") }
    var unitLabel by remember { mutableStateOf("szt.") }
    var selectedProduct by remember { mutableStateOf<FoodProduct?>(null) }
    var showAddForm by remember { mutableStateOf(false) }
    var showCatalogTools by rememberSaveable { mutableStateOf(false) }
    var suggestedProducts by remember { mutableStateOf<List<FoodProduct>>(emptyList()) }
    var quickMealTemplates by remember {
        mutableStateOf(MealIngredientSuggestionEngine.quickAccessTemplates.take(9))
    }
    LaunchedEffect(database, historyRefresh) {
        val through = LocalDate.now()
        val from = through.minusDays((PopularMealTemplateRanker.HISTORY_WINDOW_DAYS - 1).toLong())
        try {
            val journal = withContext(Dispatchers.IO) {
                database.getEntriesBetweenDates(from.toString(), through.toString())
            }
            quickMealTemplates = withContext(Dispatchers.Default) {
                PopularMealTemplateRanker.rank(
                    MealIngredientSuggestionEngine.quickAccessTemplates,
                    journal,
                    limit = 9
                )
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            // Keep the curated fallback list if diary history cannot be read.
        }
    }
    LaunchedEffect(products) {
        // Build the small quick-access strip from the already-loaded catalogue.
        // Do not query or surface arbitrary recent products here.
        suggestedProducts = withContext(Dispatchers.Default) {
            QuickProductSuggestionPolicy.filter(products, limit = 12)
        }
    }
    var lastUsedAmountsRefresh by remember { mutableIntStateOf(0) }
    var editingProduct by remember { mutableStateOf<FoodProduct?>(null) }
    var savedPortions by remember { mutableStateOf<List<SavedFoodPortion>>(emptyList()) }
    var lastUsedAmount by remember { mutableStateOf<Double?>(null) }
    var portionName by remember { mutableStateOf("") }
    var isAddingEntry by remember { mutableStateOf(false) }
    var isSelectingOnlineProduct by remember { mutableStateOf(false) }
    var isUpdatingEditedProduct by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    fun changeDraftMeal(meal: MealType) {
        onMealChange(meal)
        draftMealEntries = draftMealEntries.map { it.copy(meal = meal) }
    }
    fun loadMealTemplate(template: pl.michakrzycha.app.data.MealSuggestionTemplate) {
        if (isLoadingMealTemplate) return
        scope.launch {
            isLoadingMealTemplate = true
            try {
                // The complete offline catalogue is already loaded. Resolve templates in memory
                // instead of issuing multiple SQLite searches for every ingredient alias.
                val resolved = withContext(Dispatchers.Default) {
                    template.ingredients.mapNotNull { ingredient ->
                        val candidates = MealIngredientSuggestionEngine.searchTermsForIngredient(ingredient.ingredientName)
                            .asSequence()
                            .flatMap { alias -> FoodProductSearchRanking.rank(products, alias, ProductSearchPolicy.MAX_INGREDIENT_RESULTS).asSequence() }
                            .distinctBy { it.id }
                            .toList()
                        val match = candidates.firstOrNull {
                            MealIngredientSuggestionEngine.matchesIngredientProduct(ingredient.ingredientName, it.name)
                        }
                        match?.let { ingredient to it }
                    }
                }
                val newDraft = resolved.map { (ingredient, product) ->
                    FoodEntry(UUID.randomUUID().toString(), product, ingredient.amountGrams, selectedMeal)
                }
                selectedIngredientTemplate = template.id
                suggestionServings = 1
                skippedSuggestedIngredients = emptySet()
                pendingSuggestedIngredient = null
                draftMealEntries = newDraft
                completedSuggestedIngredients = resolved.map { it.first.ingredientName }.toSet()
                val missing = template.ingredients.map { it.ingredientName }.filter { name -> resolved.none { it.first.ingredientName == name } }
                if (missing.isEmpty() && newDraft.isNotEmpty()) {
                    // Selecting a fully resolvable suggested dish is an explicit add action:
                    // persist it immediately instead of leaving it only in the temporary preview.
                    val validationError = DraftMealOperations.validationError(newDraft)
                    val saved = validationError == null && onAddMeal(newDraft)
                    if (saved) {
                        lastUsedAmountsRefresh++
                        draftMealEntries = emptyList()
                        completedSuggestedIngredients = emptySet()
                        selectedIngredientTemplate = null
                        message = "Dodano do dziennika: ${template.title} · ${newDraft.size} składników · ${newDraft.sumOf { it.caloriesKcal }.toInt()} kcal."
                    } else {
                        message = if (validationError != null) {
                            "Nie zapisano ${template.title}: $validationError Składniki pozostają w podglądzie."
                        } else {
                            "Nie udało się zapisać ${template.title}. Składniki pozostają w podglądzie — użyj przycisku zapisu."
                        }
                    }
                } else {
                    message = "Przygotowano podgląd ${template.title}, ale NIE dodano go jeszcze do dnia. Brakujące produkty: ${missing.joinToString()}. Uzupełnij skład i użyj przycisku zapisu."
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                message = "Nie udało się przygotować ${template.title}: ${error.message ?: "spróbuj ponownie"}. Poprzedni skład pozostał bez zmian."
            } finally {
                isLoadingMealTemplate = false
            }
        }
    }
    fun changeSuggestionServings(nextServings: Int) {
        val scaledAmounts = MealServingScaler.scale(
            amounts = draftMealEntries.map { it.amountGrams },
            currentServings = suggestionServings,
            nextServings = nextServings
        )
        if (scaledAmounts == null) {
            servingScaleMessage = "Nie można bezpiecznie przeliczyć porcji. Skład dania pozostał bez zmian."
            return
        }
        draftMealEntries = draftMealEntries.mapIndexed { index, entry ->
            entry.copy(amountGrams = scaledAmounts[index])
        }
        suggestionServings = nextServings
        servingScaleMessage = null
    }
    var onlineProducts by remember { mutableStateOf<List<FoodProduct>>(emptyList()) }
    var onlineSearchTerm by remember { mutableStateOf<String?>(null) }
    var onlineLoading by remember { mutableStateOf(false) }
    var onlineRequestId by remember { mutableIntStateOf(0) }
    var searchRetryNonce by remember { mutableIntStateOf(0) }
    var forceOnlineRefresh by remember { mutableStateOf(false) }
    var barcodeQuery by remember { mutableStateOf("") }
    var favoritesOnly by remember { mutableStateOf(false) }
    var sortMode by remember { mutableStateOf("NAME") }
    var basisFilter by remember { mutableStateOf("ALL") }
    var benefitCategory by remember { mutableStateOf(FoodBenefitCategory.ALL) }
    var catalogGroup by remember { mutableStateOf(FoodCatalogGroup.ALL) }
    var selectedRetailer by rememberSaveable { mutableStateOf(FoodRetailer.ANY) }
    var visibleProducts by remember { mutableStateOf(products) }
    var favoriteProductIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var retailerProductCounts by remember { mutableStateOf<Map<FoodRetailer, Int>>(emptyMap()) }
    var catalogGroupCounts by remember { mutableStateOf<Map<FoodCatalogGroup, Int>>(emptyMap()) }
    var benefitCategoryCounts by remember { mutableStateOf<Map<FoodBenefitCategory, Int>>(emptyMap()) }
    val recentAmountProductIds = remember(products, visibleProducts, suggestedProducts, selectedProduct?.id) {
        (suggestedProducts + visibleProducts.take(10) + listOfNotNull(selectedProduct))
            .map { it.id }.distinct()
    }
    var recentAmounts by remember { mutableStateOf<Map<String, Double>>(emptyMap()) }
    LaunchedEffect(recentAmountProductIds, lastUsedAmountsRefresh) {
        val missingIds = RecentAmountCache.missingIds(recentAmountProductIds, recentAmounts)
        if (missingIds.isNotEmpty()) {
            val fetched = withContext(Dispatchers.IO) {
                database.getLastUsedAmounts(missingIds)
            }
            recentAmounts = RecentAmountCache.merge(recentAmounts, fetched)
        }
    }
    var showAllProducts by rememberSaveable { mutableStateOf(false) }
    var productDisplayLimit by rememberSaveable { mutableIntStateOf(40) }
    val productsForDisplay = visibleProducts.filter {
        submittedSearch.isBlank() || !ProductSearchPolicy.shouldRunLocalSearch(submittedSearch)
    }
    val displayedProducts = productsForDisplay.take(productDisplayLimit)
    LaunchedEffect(database) {
        favoriteProductIds = withContext(Dispatchers.IO) { database.getFavoriteProductIds() }
    }
    LaunchedEffect(products) {
        val metrics = withContext(Dispatchers.Default) {
            val retailerCounts = FoodRetailer.values().associateWith { retailer ->
                products.count { product -> retailer.matches(product) }
            }
            val groupCounts = FoodCatalogGroup.values().associateWith { group ->
                if (group == FoodCatalogGroup.ALL) products.size
                else products.count { product -> FoodCatalogGroups.matches(product, group) }
            }
            val categoryCounts = FoodBenefitCategory.values().associateWith { category ->
                if (category == FoodBenefitCategory.ALL) products.size
                else products.count { product -> FoodBenefitCategories.matches(product, category) }
            }
            Triple(retailerCounts, groupCounts, categoryCounts)
        }
        retailerProductCounts = metrics.first
        catalogGroupCounts = metrics.second
        benefitCategoryCounts = metrics.third
    }
    LaunchedEffect(visibleProducts, search) {
        productDisplayLimit = 40
    }
    // Keep remote results in their own result set. A matching local product is not
    // a reason to hide an Open Food Facts record: the user explicitly asked for online data.
    val visibleOnlineProducts = onlineProducts
        .filter { FoodBenefitCategories.matches(it, benefitCategory) }
        .filter { FoodCatalogGroups.matches(it, catalogGroup) }
        .filter { selectedRetailer.matches(it) }
    val context = LocalContext.current
    var importingCsv by remember { mutableStateOf(false) }
    var preparedMealPhoto by remember { mutableStateOf<PreparedMealPhoto?>(null) }
    var mealPhotoMessage by remember { mutableStateOf<String?>(null) }
    var preparingMealPhoto by remember { mutableStateOf(false) }
    var analyzingMealPhoto by remember { mutableStateOf(false) }
    var mealPhotoLabels by remember { mutableStateOf<List<MealPhotoVisualLabel>>(emptyList()) }
    val mealPhotoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) scope.launch {
            preparingMealPhoto = true
            preparedMealPhoto = null
            mealPhotoLabels = emptyList()
            mealPhotoMessage = null
            try {
                val result = withContext(Dispatchers.IO) {
                    MealPhotoInputProcessor.prepare(context.contentResolver, uri)
                }
                when (result) {
                    is MealPhotoPreparationResult.Ready -> {
                        preparedMealPhoto = result.photo
                        mealPhotoMessage = "Zdjęcie przygotowane lokalnie. Analiza obrazu działa na urządzeniu; etykiety są tylko podpowiedziami wizualnymi."
                    }
                    is MealPhotoPreparationResult.Rejected -> mealPhotoMessage = result.reason
                }
            } finally {
                preparingMealPhoto = false
            }
        }
    }
    var importingCategory by remember { mutableStateOf<String?>(null) }
    var categoryPage by rememberSaveable { mutableStateOf(1) }
    var importAllCategoryPages by rememberSaveable { mutableStateOf(false) }
    var updateExistingProducts by remember { mutableStateOf(false) }
    var bulkImportMessage by remember { mutableStateOf<String?>(null) }
    val csvImportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            importingCsv = true
            bulkImportMessage = null
            try {
                val csv = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                        ?: error("Nie udało się otworzyć pliku.")
                }
                val parsed = withContext(Dispatchers.Default) { FoodCsvImporter.parse(csv) }
                if (parsed.products.isEmpty()) {
                    bulkImportMessage = parsed.errors.firstOrNull() ?: "Nie znaleziono poprawnych produktów."
                } else {
                    val result = withContext(Dispatchers.IO) { database.importProducts(parsed.products, updateExistingProducts) }
                    onProductsChanged()
                    bulkImportMessage = "Import CSV: dodano ${result.inserted}, zaktualizowano ${result.updated}, pominięto ${result.duplicates}, błędnych wierszy ${parsed.rejectedRows}."
                }
            } catch (error: Exception) {
                bulkImportMessage = error.message ?: "Nie udało się zaimportować pliku CSV."
            } finally {
                importingCsv = false
            }
        }
    }
    val csvTemplateLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) scope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use {
                        it.write(FoodCsvImporter.templateCsv())
                    } ?: error("Nie udało się zapisać szablonu.")
                }
            }.onSuccess { bulkImportMessage = "Zapisano szablon CSV. Uzupełnij go i zaimportuj z powrotem." }
                .onFailure { bulkImportMessage = it.message ?: "Nie udało się zapisać szablonu." }
        }
    }

    val csvExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) scope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use {
                        it.write(FoodCsvImporter.exportProductsCsv(products))
                    } ?: error("Nie udało się utworzyć pliku katalogu.")
                }
            }.onSuccess { bulkImportMessage = "Wyeksportowano ${products.size} produktów do CSV." }
                .onFailure { bulkImportMessage = it.message ?: "Nie udało się wyeksportować katalogu." }
        }
    }

    LaunchedEffect(onlineSubmittedSearch, searchRetryNonce) {
        val requestId = onlineRequestId + 1
        onlineRequestId = requestId
        // A retry explicitly bypasses a short-lived empty cache entry, while ordinary
        // repeated searches can still reuse a recent successful response.
        val bypassEmptyCache = forceOnlineRefresh
        forceOnlineRefresh = false
        val query = ProductSearchPolicy.normalizedQuery(onlineSubmittedSearch)
        if (!ProductSearchPolicy.shouldRunOnlineSearch(query)) {
            if (query.isBlank()) {
                onlineProducts = emptyList()
                onlineSearchTerm = null
                onlineMessage = null
            }
            onlineLoading = false
            return@LaunchedEffect
        }

        // Barcode scans always query Open Food Facts first. The local SQLite catalogue
        // is a fallback only when OFF reports no product or the network request fails.
        val barcode = if (query.all { it.isDigit() || it.isWhitespace() || it in "-_." }) {
            FoodBarcodeValidator.normalize(query)
        } else null

        val cacheKey = barcode?.let { "ean:$it" } ?: query
        val cached = FoodSearchCache.get(cacheKey)
        onlineSearchTerm = query
        // Text searches may use cache immediately. Barcode scans deliberately bypass it
        // so each scan checks the live Open Food Facts record first.
        if (barcode == null && cached != null && !(bypassEmptyCache && cached.isEmpty())) {
            onlineProducts = FoodProductSearchRanking.rank(cached, query, maxResults = ProductSearchPolicy.MAX_ONLINE_RESULTS)
            onlineMessage = if (cached.isEmpty()) "Nie znaleziono produktów z kompletem wartości odżywczych." else null
            onlineLoading = false
            return@LaunchedEffect
        }
        // Clear the previous query's rows before a fresh request so stale results are
        // never presented under a new search term.
        onlineProducts = emptyList()
        onlineLoading = true
        onlineMessage = if (barcode != null) "Szukam kodu bezpośrednio w Open Food Facts…" else null
        var usedLocalBarcodeFallback = false
        try {
            val results = if (barcode != null) {
                val remoteProduct = OpenFoodFactsClient.lookupBarcode(barcode)
                if (remoteProduct != null) {
                    listOf(remoteProduct)
                } else {
                    val localProduct = withContext(Dispatchers.IO) { database.findProductByBarcode(barcode) }
                    usedLocalBarcodeFallback = localProduct != null
                    listOfNotNull(localProduct)
                }
            } else {
                OpenFoodFactsClient.search(query)
            }
            if (requestId != onlineRequestId || ProductSearchPolicy.normalizedQuery(onlineSubmittedSearch) != query) return@LaunchedEffect
            onlineProducts = FoodProductSearchRanking.rank(results, query, maxResults = ProductSearchPolicy.MAX_ONLINE_RESULTS)
            FoodSearchCache.put(cacheKey, results)
            // Text search is read-only. Persist a remote product only after the user
            // chooses it from the online list; this keeps local and remote sources distinct.
            if (usedLocalBarcodeFallback) {
                onlineMessage = "Nie znaleziono kodu w Open Food Facts. Pokazuję produkt z lokalnej bazy telefonu."
            } else if (onlineProducts.isEmpty()) {
                onlineMessage = if (barcode != null) "Nie znaleziono tego kodu w Open Food Facts ani w lokalnej bazie telefonu."
                    else "Nie znaleziono pasujących produktów z kompletem wartości odżywczych. Spróbuj krótszej lub innej nazwy."
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            if (requestId == onlineRequestId) {
                val localBarcodeFallback = barcode?.let {
                    withContext(Dispatchers.IO) { database.findProductByBarcode(it) }
                }
                val staleResults = if (localBarcodeFallback == null) FoodSearchCache.getStale(cacheKey) else null
                when {
                    localBarcodeFallback != null -> {
                        onlineProducts = listOf(localBarcodeFallback)
                        onlineMessage = "Nie udało się połączyć z Open Food Facts. Pokazuję produkt z lokalnej bazy."
                    }
                    !staleResults.isNullOrEmpty() -> {
                        onlineProducts = FoodProductSearchRanking.rank(staleResults, query, maxResults = ProductSearchPolicy.MAX_ONLINE_RESULTS)
                        onlineMessage = "Brak połączenia z bazą. Pokazuję ostatnie zapisane wyniki; mogą być nieaktualne."
                    }
                    else -> {
                        onlineMessage = error.message ?: "Nie udało się połączyć z bazą produktów."
                    }
                }
            }
        } finally {
            if (requestId == onlineRequestId) onlineLoading = false
        }
    }
    LaunchedEffect(products, submittedSearch, suggestedIngredientName, favoritesOnly, sortMode, basisFilter, benefitCategory, catalogGroup, selectedRetailer, showAllProducts, suggestedProducts) {
        val normalizedSearch = ProductSearchPolicy.normalizedQuery(submittedSearch)
        val favoriteIds = if (favoritesOnly) withContext(Dispatchers.IO) {
            database.getFavoriteProductIds()
        } else emptySet()
        visibleProducts = withContext(Dispatchers.Default) {
            val ingredientAliases = suggestedIngredientName?.let(MealIngredientSuggestionEngine::searchTermsForIngredient).orEmpty()
            val source = if (ingredientAliases.isNotEmpty()) {
                ingredientAliases.flatMap { alias ->
                    FoodProductSearchRanking.rank(products, alias, ProductSearchPolicy.MAX_INGREDIENT_RESULTS)
                }.distinctBy { it.id }.filter { product ->
                    (!favoritesOnly || product.id in favoriteIds) &&
                        (basisFilter == "ALL" || product.nutritionBasis.name == basisFilter)
                }.take(50)
            } else if (normalizedSearch.isNotBlank() && !ProductSearchPolicy.shouldRunLocalSearch(normalizedSearch)) {
                // Do not rank the full catalogue for a one-character query.
                emptyList()
            } else if (submittedSearch.isBlank() && !showAllProducts) {
                suggestedProducts.take(12).filter { product ->
                    (!favoritesOnly || product.id in favoriteIds) &&
                        (basisFilter == "ALL" || product.nutritionBasis.name == basisFilter)
                }
            } else {
                // Use the bulk favourite snapshot: no SQLite query per result row.
                FoodProductSearchRanking.rank(products, normalizedSearch, ProductSearchPolicy.MAX_LOCAL_RESULTS).filter { product ->
                    (!favoritesOnly || product.id in favoriteIds) &&
                        (basisFilter == "ALL" || product.nutritionBasis.name == basisFilter)
                }
            }
            val filtered = source.filter { FoodBenefitCategories.matches(it, benefitCategory) }
                .filter { FoodCatalogGroups.matches(it, catalogGroup) }
                .filter { selectedRetailer.matches(it) }
            if (sortMode == "BENEFIT_DESC" && benefitCategory != FoodBenefitCategory.ALL) {
                filtered.sortedByDescending { FoodBenefitCategories.scoreFor(it, benefitCategory) }
            } else filtered
        }
    }

    Card(colors = CardDefaults.cardColors(containerColor = ForestCard), shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Text("Baza produktów", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            Text("Wpisz pełną nazwę i naciśnij Enter lub Szukaj. Wyszukiwanie nie uruchamia się podczas pisania.", color = Pale, fontSize = 11.sp)
            if (showSandwichAddOns && selectedMeal == MealType.BREAKFAST) {
                Card(colors = CardDefaults.cardColors(containerColor = ForestCard), shape = RoundedCornerShape(14.dp)) {
                    Column(Modifier.fillMaxWidth().padding(11.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text("DODAJ DODATKI DO PIECZYWA", color = Mint, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        Text("Wybierz tylko te składniki, które faktycznie dodajesz. Ilości są orientacyjne i możesz je zmienić.", color = Pale, fontSize = 10.sp)
                        SandwichAddOnCatalog.items.chunked(3).forEach { row ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                row.forEach { addOn ->
                                    OutlinedButton(
                                        onClick = {
                                            search = addOn.productQuery
                                            submittedSearch = addOn.productQuery
                                            suggestedIngredientName = addOn.productQuery
                                            pendingSuggestedIngredient = addOn.productQuery
                                            suggestedAmountForSelection = addOn.defaultAmountGrams
                                            searchSuggestionsDismissed = false
                                            message = "Wybierz właściwy wariant: ${addOn.productQuery}."
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) { Text(addOn.productQuery, fontSize = 9.sp) }
                                }
                                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }
            }
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = search,
                onValueChange = {
                    search = it.take(ProductSearchPolicy.MAX_QUERY_LENGTH)
                    showLocalSearchSuggestions = true
                    if (ProductSearchPolicy.normalizedQuery(it) != submittedSearch) {
                        showLocalSearchSuggestions = false
                        onlineSubmittedSearch = ""
                        onlineProducts = emptyList()
                        onlineSearchTerm = null
                        onlineMessage = null
                    }
                    showSandwichAddOns = false
                    searchSuggestionsDismissed = false
                    suggestedIngredientName = null
                    suggestedAmountForSelection = null
                    pendingSuggestedIngredient = null
                    // A product search should not silently inherit filters from category browsing.
                    if (it.isNotBlank()) {
                        favoritesOnly = false
                        basisFilter = "ALL"
                        benefitCategory = FoodBenefitCategory.ALL
                        catalogGroup = FoodCatalogGroup.ALL
                        sortMode = "NAME"
                    }
                },
                label = { Text("Szukaj produktu…") },
                leadingIcon = { Text("⌕", color = Mint, fontSize = 22.sp) },
                trailingIcon = {
                    if (search.isNotBlank()) {
                        TextButton(onClick = {
                            search = ""
                            submittedSearch = ""
                            onlineSubmittedSearch = ""
                            onlineRequestId++
                            onlineMessage = null
                            showLocalSearchSuggestions = true
                            searchSuggestionsDismissed = false
                            suggestedIngredientName = null
                            onlineProducts = emptyList()
                            onlineSearchTerm = null
                            onlineLoading = false
                            message = null
                        }) { Text("Wyczyść") }
                    }
                },
                modifier = Modifier.weight(1f),
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = Color.White, fontSize = 17.sp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    cursorColor = Mint,
                    focusedBorderColor = Mint,
                    unfocusedBorderColor = Pale,
                    focusedLabelColor = Mint,
                    unfocusedLabelColor = Pale,
                    focusedContainerColor = ForestCard,
                    unfocusedContainerColor = ForestCard
                ),
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = {
                    val query = ProductSearchPolicy.normalizedQuery(search)
                    if (ProductSearchPolicy.shouldRunLocalSearch(query)) {
                        submittedSearch = query
                        showLocalSearchSuggestions = true
                        searchSuggestionsDismissed = false
                        showMoreLocalResults = false
                        selectedProduct = null
                        favoritesOnly = false
                        basisFilter = "ALL"
                        benefitCategory = FoodBenefitCategory.ALL
                        catalogGroup = FoodCatalogGroup.ALL
                        sortMode = "NAME"
                    }
                })
            )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Button(
                    onClick = {
                        val query = ProductSearchPolicy.normalizedQuery(search)
                        if (ProductSearchPolicy.shouldRunLocalSearch(query)) {
                            submittedSearch = query
                            showLocalSearchSuggestions = true
                            searchSuggestionsDismissed = false
                            showMoreLocalResults = false
                            selectedProduct = null
                            favoritesOnly = false
                            basisFilter = "ALL"
                            benefitCategory = FoodBenefitCategory.ALL
                            catalogGroup = FoodCatalogGroup.ALL
                            sortMode = "NAME"
                        }
                    },
                    enabled = ProductSearchPolicy.shouldRunLocalSearch(search),
                    modifier = Modifier.weight(1f)
                ) { Text("▣ Szukaj w telefonie", fontSize = 11.sp) }
                OutlinedButton(
                    onClick = {
                        val query = ProductSearchPolicy.normalizedQuery(search)
                        if (ProductSearchPolicy.shouldRunOnlineSearch(query) && !onlineLoading) {
                            onlineSubmittedSearch = query
                            onlineMessage = null
                            searchRetryNonce++
                            selectedProduct = null
                            favoritesOnly = false
                            basisFilter = "ALL"
                            benefitCategory = FoodBenefitCategory.ALL
                            catalogGroup = FoodCatalogGroup.ALL
                            sortMode = "NAME"
                        }
                    },
                    enabled = ProductSearchPolicy.shouldRunOnlineSearch(search) && !onlineLoading,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (onlineLoading) "Łączenie…" else "🌐 Szukaj online", fontSize = 11.sp)
                }
            }
            if (ProductSearchPolicy.shouldRunOnlineSearch(onlineSubmittedSearch) && onlineSubmittedSearch == ProductSearchPolicy.normalizedQuery(search)) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1D3329)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        when {
                            onlineLoading -> {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    CircularProgressIndicator(modifier = Modifier.size(15.dp), color = Mint, strokeWidth = 2.dp)
                                    Text("Open Food Facts: wyszukiwanie „${onlineSubmittedSearch}”…", color = Mint, fontSize = 11.sp)
                                }
                            }
                            onlineSearchTerm == onlineSubmittedSearch && visibleOnlineProducts.isNotEmpty() -> {
                                Text("Open Food Facts · znaleziono ${visibleOnlineProducts.size} produktów", color = Mint, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Text("Wybierz produkt z wyników poniżej. Samo wyszukiwanie nie dodaje go do dziennika.", color = Pale, fontSize = 10.sp)
                            }
                            onlineSearchTerm == onlineSubmittedSearch && onlineMessage != null -> {
                                Text("Open Food Facts · informacja o wyszukiwaniu", color = Color(0xFFFFC078), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Text(onlineMessage.orEmpty(), color = Color.White, fontSize = 11.sp)
                                TextButton(onClick = {
                                    forceOnlineRefresh = true
                                    searchRetryNonce++
                                }, enabled = !onlineLoading) {
                                    Text("↻ Ponów wyszukiwanie online", color = Mint, fontSize = 11.sp)
                                }
                            }
                            else -> Text("Wpisz co najmniej ${ProductSearchPolicy.MIN_ONLINE_QUERY_LENGTH} znaki i wybierz „Szukaj online”.", color = Pale, fontSize = 10.sp)
                        }
                    }
                }
            }
            if (
                showLocalSearchSuggestions &&
                ProductSearchPolicy.shouldRunLocalSearch(submittedSearch) &&
                submittedSearch == ProductSearchPolicy.normalizedQuery(search) &&
                !searchSuggestionsDismissed && selectedProduct == null
            ) {
                if (visibleProducts.isEmpty()) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF243B50)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "W TELEFONIE · OFFLINE\nBrak pasujących produktów. Możesz osobno uruchomić wyszukiwanie online.",
                            color = Pale,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(11.dp)
                        )
                    }
                } else {
                val localRows = visibleProducts.take(if (showMoreLocalResults) 12 else 6).chunked(2)
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF243B50)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 9.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("W TELEFONIE · OFFLINE", color = Color(0xFF9CCBFF), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text("${visibleProducts.size} wyników", color = Pale, fontSize = 9.sp)
                        }
                        localRows.forEach { row ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                row.forEach { local ->
                                    OutlinedButton(
                                        onClick = {
                                            searchSuggestionsDismissed = true
                                            selectedProduct = local
                                            val rememberedAmount = recentAmounts[local.id]
                                            amount = rememberedAmount?.let(::formatAmount) ?: "100"
                                            lastUsedAmount = rememberedAmount
                                            amountMode = if (local.nutritionBasis == NutritionBasis.MILLILITERS) "ml" else "g"
                                            unitWeight = local.unitWeightGrams?.toString() ?: ""
                                            unitLabel = "szt."
                                            message = "Wybrano z lokalnej bazy. Ustaw porcję lub użyj ostatniej ilości."
                                        },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 5.dp),
                                        shape = RoundedCornerShape(9.dp)
                                    ) {
                                        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.Start, verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                            Text(local.name, color = Color.White, fontSize = 11.sp, maxLines = 1)
                                            Text("${local.caloriesPer100.toInt()} kcal/100 ${if (local.nutritionBasis == NutritionBasis.MILLILITERS) "ml" else "g"}", color = Pale, fontSize = 9.sp, maxLines = 1)
                                        }
                                    }
                                }
                                if (row.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                        if (visibleProducts.size > 6) {
                            TextButton(onClick = { showMoreLocalResults = !showMoreLocalResults }, modifier = Modifier.align(Alignment.End), contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)) {
                                Text(if (showMoreLocalResults) "Pokaż mniej" else "Więcej wyników (${visibleProducts.size - 6})", color = Color(0xFF9CCBFF), fontSize = 10.sp)
                            }
                        }
                    }
                }
                }
            }
            Text("PODPOWIEDZI SKŁADNIKÓW DO DAŃ", color = Mint, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            val templateRows = QuickMealSuggestionRows.split(quickMealTemplates)
            templateRows.forEach { rowTemplates ->
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    rowTemplates.forEach { template ->
                        Button(
                            onClick = {
                                if (draftMealEntries.isNotEmpty()) pendingMealTemplateId = template.id
                                else loadMealTemplate(template)
                            },
                            enabled = !isLoadingMealTemplate && !isAddingSuggestedIngredient,
                            modifier = Modifier.widthIn(min = 150.dp, max = 210.dp)
                        ) {
                            Text(
                                if (isLoadingMealTemplate) "Przygotowuję…" else "＋ ${template.title}",
                                fontSize = 10.sp,
                                maxLines = 2
                            )
                        }
                    }
                }
            }
            pendingMealTemplateId?.let { pendingId ->
                val pendingTemplate = quickMealTemplates.firstOrNull { it.id == pendingId }
                if (pendingTemplate != null) {
                    AlertDialog(
                        onDismissRequest = { pendingMealTemplateId = null },
                        title = { Text("Zastąpić przygotowywane danie?") },
                        text = { Text("Masz już ${draftMealEntries.size} składników w podglądzie. Wybranie „${pendingTemplate.title}” zastąpi obecny skład. Możesz anulować i najpierw go zapisać.") },
                        confirmButton = {
                            TextButton(onClick = {
                                pendingMealTemplateId = null
                                loadMealTemplate(pendingTemplate)
                            }) { Text("Zastąp danie") }
                        },
                        dismissButton = { TextButton(onClick = { pendingMealTemplateId = null }) { Text("Anuluj") } },
                        containerColor = ForestCard
                    )
                }
            }
            selectedIngredientTemplate?.let { templateId ->
                quickMealTemplates.firstOrNull { it.id == templateId }?.let { template ->
                    Text("Liczba porcji dania", color = Pale, fontSize = 10.sp)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { changeSuggestionServings(suggestionServings - 1) }, enabled = suggestionServings > 1) { Text("−") }
                        Text("$suggestionServings", color = Color.White, fontWeight = FontWeight.Bold)
                        OutlinedButton(onClick = { changeSuggestionServings(suggestionServings + 1) }, enabled = suggestionServings < 20) { Text("+") }
                    }
                    Text("Zmiana liczby porcji proporcjonalnie przelicza już dodane składniki. Każdą ilość możesz też poprawić ręcznie.", color = Pale, fontSize = 10.sp)
                    servingScaleMessage?.let { Text(it, color = Color(0xFFFF8A80), fontSize = 11.sp) }
                    val scaledIngredients = MealIngredientSuggestionEngine.scaledIngredients(template.title, suggestionServings)
                    val ingredientNames = scaledIngredients.map { it.ingredientName }
                    val progress = MealIngredientProgress.summarize(
                        ingredientNames, completedSuggestedIngredients, skippedSuggestedIngredients
                    )
                    val nextIngredient = MealIngredientProgress.next(
                        ingredientNames, completedSuggestedIngredients, skippedSuggestedIngredients
                    )
                    Text(
                        "Postęp składania: ${progress.completed}/${progress.total} przygotowano · ${progress.skipped} pominięto · ${progress.remaining} pozostało",
                        color = if (progress.remaining == 0) Mint else Pale,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (draftMealEntries.isNotEmpty()) {
                        Button(
                            onClick = {
                                val entriesToSave = draftMealEntries.toList()
                                val validationError = DraftMealOperations.validationError(entriesToSave)
                                if (validationError != null) {
                                    message = validationError
                                } else {
                                    scope.launch {
                                        isAddingSuggestedIngredient = true
                                        try {
                                            val saved = onAddMeal(entriesToSave)
                                            if (saved) {
                                                lastUsedAmountsRefresh++
                                                draftMealEntries = emptyList()
                                                completedSuggestedIngredients = emptySet()
                                                selectedIngredientTemplate = null
                                                pendingSuggestedIngredient = null
                                                message = "Zapisano do dziennika: ${entriesToSave.size} składników · ${entriesToSave.sumOf { it.caloriesKcal }.toInt()} kcal."
                                            } else {
                                                message = "Nie udało się zapisać dania. Składniki pozostały w podglądzie — spróbuj ponownie."
                                            }
                                        } catch (error: Exception) {
                                            message = "Błąd zapisu dania: ${error.message ?: "spróbuj ponownie"}"
                                        } finally {
                                            isAddingSuggestedIngredient = false
                                        }
                                    }
                                }
                            },
                            enabled = draftMealEntries.isNotEmpty() && !isAddingSuggestedIngredient,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (isAddingSuggestedIngredient) "Zapisywanie…" else "＋ DODAJ CAŁE DANIE DO DZIENNIKA")
                        }
                    }
                    Box(
                        Modifier.fillMaxWidth().height(6.dp)
                            .background(Color(0xFF40564A), RoundedCornerShape(8.dp))
                    ) {
                        Box(
                            Modifier.fillMaxWidth(progress.fraction.coerceIn(0f, 1f)).height(6.dp)
                                .background(Mint, RoundedCornerShape(8.dp))
                        )
                    }
                    if (nextIngredient != null) {
                        OutlinedButton(
                            onClick = {
                                search = nextIngredient
                                submittedSearch = nextIngredient
                                suggestedIngredientName = nextIngredient
                                pendingSuggestedIngredient = nextIngredient
                                suggestedAmountForSelection = scaledIngredients.firstOrNull {
                                    it.ingredientName == nextIngredient
                                }?.amountGrams
                                favoritesOnly = false
                                basisFilter = "ALL"
                                benefitCategory = FoodBenefitCategory.ALL
                                catalogGroup = FoodCatalogGroup.ALL
                                sortMode = "NAME"
                                onlineProducts = emptyList()
                                onlineSearchTerm = null
                                searchSuggestionsDismissed = false
                                message = "Następny składnik: $nextIngredient. Wybierz pasujący produkt."
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("＋ Następny składnik: $nextIngredient", fontSize = 11.sp) }
                    } else {
                        Text("Wszystkie składniki zostały dodane lub pominięte. Możesz zapisać danie.", color = Mint, fontSize = 10.sp)
                    }
                    scaledIngredients.forEach { ingredient ->
                        val skipped = ingredient.ingredientName in skippedSuggestedIngredients
                        val completed = ingredient.ingredientName in completedSuggestedIngredients
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = {
                                    skippedSuggestedIngredients = if (skipped) skippedSuggestedIngredients - ingredient.ingredientName
                                        else skippedSuggestedIngredients + ingredient.ingredientName
                                },
                                enabled = !completed,
                                modifier = Modifier.weight(0.9f)
                            ) { Text(if (completed) "W podglądzie ✓" else if (skipped) "Przywróć" else "Pomiń", fontSize = 10.sp) }
                            OutlinedButton(
                                enabled = !skipped && !completed && !isAddingSuggestedIngredient,
                                onClick = {
                                    scope.launch {
                                        isAddingSuggestedIngredient = true
                                        try {
                                            val product = withContext(Dispatchers.IO) {
                                                database.searchProducts(ingredient.ingredientName, false, "NAME", "ALL")
                                                    .firstOrNull { MealIngredientSuggestionEngine.matchesIngredientProduct(ingredient.ingredientName, it.name) }
                                            }
                                            if (product != null) {
                                                val entry = FoodEntry(UUID.randomUUID().toString(), product, ingredient.amountGrams, selectedMeal)
                                                val updatedDraft = DraftMealOperations.add(draftMealEntries, entry)
                                                if (updatedDraft == draftMealEntries) {
                                                    message = "Nie dodano składnika: sprawdź limit 40 składników lub poprawność ilości."
                                                } else {
                                                    draftMealEntries = updatedDraft
                                                    completedSuggestedIngredients = completedSuggestedIngredients + ingredient.ingredientName
                                                    val unit = if (product.nutritionBasis == NutritionBasis.MILLILITERS) "ml" else "g"
                                                    message = "Dodano do podglądu (jeszcze nie do dziennika): ${product.name} · ${formatAmount(ingredient.amountGrams)} $unit."
                                                }
                                            } else {
                                                search = ingredient.ingredientName
                                                submittedSearch = ingredient.ingredientName
                                                suggestedIngredientName = ingredient.ingredientName
                                                pendingSuggestedIngredient = ingredient.ingredientName
                                                suggestedAmountForSelection = ingredient.amountGrams
                                                favoritesOnly = false
                                                basisFilter = "ALL"
                                                benefitCategory = FoodBenefitCategory.ALL
                                                catalogGroup = FoodCatalogGroup.ALL
                                                sortMode = "NAME"
                                                onlineProducts = emptyList()
                                                onlineSearchTerm = null
                                                message = "Nie znaleziono dokładnego produktu w bazie. Wybierz pasujący wynik, aby dodać porcję."
                                            }
                                        } catch (error: Exception) {
                                            message = error.message ?: "Nie udało się dodać składnika."
                                        } finally {
                                            isAddingSuggestedIngredient = false
                                        }
                                    }
                                },
                                modifier = Modifier.weight(2.2f)
                            ) {
                                Text(if (isAddingSuggestedIngredient) "Dodawanie…" else "＋ ${ingredient.ingredientName} · ${formatAmount(ingredient.amountGrams)} g · ${ingredient.role}", fontSize = 11.sp)
                            }
                        }
                    }
                    val draftCalories = draftMealEntries.sumOf { it.caloriesKcal }
                    val draftProtein = draftMealEntries.sumOf { it.proteinGrams }
                    val draftFat = draftMealEntries.sumOf { it.fatGrams }
                    val draftCarbs = draftMealEntries.sumOf { it.carbohydratesGrams }
                    val nutritionPerServing = MealNutritionSummary.calculate(
                        draftCalories, draftProtein, draftFat, draftCarbs, suggestionServings
                    )
                    Card(
                        colors = CardDefaults.cardColors(containerColor = ForestCard),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("PODGLĄD PRZYGOTOWYWANEGO DANIA", color = Mint, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            Text(
                                when {
                                    draftMealEntries.isEmpty() -> "Brak składników — dodaj produkty z podpowiedzi lub wyszukiwarki."
                                    completedSuggestedIngredients.size + skippedSuggestedIngredients.size >= template.ingredients.size -> "Skład gotowy. Nadal jest tylko w podglądzie — użyj przycisku powyżej, aby dodać go do dnia."
                                    else -> "Danie częściowo przygotowane. Składniki są w podglądzie, nie w dzienniku."
                                },
                                color = if (draftMealEntries.isEmpty()) Color(0xFFFFB36B) else Pale,
                                fontSize = 11.sp
                            )
                            Text("${draftMealEntries.size} pozycji w podglądzie · ${completedSuggestedIngredients.size} składników dopasowanych · ${skippedSuggestedIngredients.size} pominiętych", color = Pale, fontSize = 11.sp)
                            Text("${draftCalories.toInt()} kcal · B ${formatAmount(draftProtein)} g · T ${formatAmount(draftFat)} g · W ${formatAmount(draftCarbs)} g", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            nutritionPerServing?.let { perServing ->
                                Text(
                                    "1 porcja z ${perServing.servings}: ${perServing.caloriesPerServing.toInt()} kcal · B ${formatAmount(perServing.proteinPerServing)} g · T ${formatAmount(perServing.fatPerServing)} g · W ${formatAmount(perServing.carbohydratesPerServing)} g",
                                    color = Mint,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.sp
                                )
                            }
                            draftMealEntries.forEach { draftEntry ->
                                Row(
                                    Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        "${draftEntry.product.name} · ${formatAmount(draftEntry.amountGrams)} ${if (draftEntry.product.nutritionBasis == NutritionBasis.MILLILITERS) "ml" else "g"} · ${draftEntry.caloriesKcal.toInt()} kcal",
                                        color = Pale,
                                        fontSize = 10.sp,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedButton(
                                        onClick = {
                                            draftMealEntries = DraftMealOperations.adjust(draftMealEntries, draftEntry.id, -1.0)
                                        },
                                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 5.dp, vertical = 0.dp)
                                    ) { Text("−1", fontSize = 9.sp) }
                                    OutlinedButton(
                                        onClick = {
                                            draftMealEntries = DraftMealOperations.adjust(draftMealEntries, draftEntry.id, 1.0)
                                        },
                                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 5.dp, vertical = 0.dp)
                                    ) { Text("+1", fontSize = 9.sp) }
                                    OutlinedButton(
                                        onClick = {
                                            draftMealEntries = DraftMealOperations.adjust(draftMealEntries, draftEntry.id, -5.0)
                                        },
                                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                                    ) { Text("−5", fontSize = 9.sp) }
                                    OutlinedButton(
                                        onClick = {
                                            draftMealEntries = DraftMealOperations.adjust(draftMealEntries, draftEntry.id, 5.0)
                                        },
                                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                                    ) { Text("+5", fontSize = 9.sp) }
                                    OutlinedButton(
                                        onClick = {
                                            draftMealEntries = DraftMealOperations.adjust(draftMealEntries, draftEntry.id, -10.0)
                                        },
                                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 7.dp, vertical = 0.dp)
                                    ) { Text("−10", fontSize = 9.sp) }
                                    OutlinedButton(
                                        onClick = {
                                            val adjusted = DraftMealOperations.adjust(draftMealEntries, draftEntry.id, 10.0)
                                            if (adjusted == draftMealEntries) message = "Ilość nie może przekroczyć 100 000 ${if (draftEntry.product.nutritionBasis == NutritionBasis.MILLILITERS) "ml" else "g"}."
                                            else draftMealEntries = adjusted
                                        },
                                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 7.dp, vertical = 0.dp)
                                    ) { Text("+10", fontSize = 9.sp) }
                                    TextButton(onClick = {
                                        editingDraftEntry = draftEntry
                                        draftEditAmount = formatAmount(draftEntry.amountGrams)
                                        draftEditError = null
                                    }) { Text("Edytuj") }
                                    TextButton(onClick = {
                                        draftMealEntries = DraftMealOperations.remove(draftMealEntries, draftEntry.id)
                                        completedSuggestedIngredients = completedSuggestedIngredients.filterNot { ingredientName ->
                                            MealIngredientSuggestionEngine.matchesIngredientProduct(ingredientName, draftEntry.product.name)
                                        }.toSet()
                                    }) { Text("Usuń") }
                                }
                            }

                            editingDraftEntry?.let { draftEntry ->
                                AlertDialog(
                                    onDismissRequest = { editingDraftEntry = null },
                                    title = { Text("Zmień ilość składnika") },
                                    text = {
                                        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                            Text(draftEntry.product.name)
                                            OutlinedTextField(
                                                value = draftEditAmount,
                                                onValueChange = { draftEditAmount = normalizeDecimalInput(it); draftEditError = null },
                                                label = { Text("Ilość (${if (draftEntry.product.nutritionBasis == NutritionBasis.MILLILITERS) "ml" else "g"})") },
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                singleLine = true
                                            )
                                            draftEditError?.let { Text(it, color = Color(0xFFFF8A80), fontSize = 11.sp) }
                                        }
                                    },
                                    confirmButton = {
                                        TextButton(onClick = {
                                            val amountValue = draftEditAmount.toDoubleOrNullFlexible()
                                            if (amountValue == null || !amountValue.isFinite() || amountValue !in 0.000001..100000.0) {
                                                draftEditError = "Wpisz ilość większą od zera (maks. 100 000)."
                                            } else {
                                                draftMealEntries = DraftMealOperations.replaceAmount(draftMealEntries, draftEntry.id, amountValue)
                                                editingDraftEntry = null
                                            }
                                        }) { Text("Zapisz ilość") }
                                    },
                                    dismissButton = { TextButton(onClick = { editingDraftEntry = null }) { Text("Anuluj") } },
                                    containerColor = ForestCard
                                )
                            }
                        }
                    }
                }
            }
            if (onlineProducts.isNotEmpty() && visibleOnlineProducts.isEmpty()) {
                Text("Wyniki online nie mają wystarczających danych, aby pasować do wybranej kategorii składników. Brak danych nie oznacza braku danego składnika.", color = Pale, fontSize = 11.sp)
            }
            if (visibleOnlineProducts.isNotEmpty()) {
                Text("🌐 WYNIKI ONLINE · OPEN FOOD FACTS · ${visibleOnlineProducts.size}" + (onlineSearchTerm?.let { " · zapytanie: $it" } ?: ""), color = Mint, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text("Oddzielne wyniki z internetu — nie są mieszane z katalogiem zapisanym w telefonie.", color = Pale, fontSize = 10.sp)
                visibleOnlineProducts.forEach { remote ->
                    Card(colors = CardDefaults.cardColors(containerColor = Forest), shape = RoundedCornerShape(14.dp)) {
                        Column(Modifier.fillMaxWidth().padding(11.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            Text(remote.name, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Text("${remote.caloriesPer100.toInt()} kcal · B ${formatAmount(remote.proteinPer100)} g · T ${formatAmount(remote.fatPer100)} g · W ${formatAmount(remote.carbohydratesPer100)} g / 100 ${if (remote.nutritionBasis == NutritionBasis.MILLILITERS) "ml" else "g"}", color = Pale, fontSize = 10.sp)
                            Text(
                                "Mikroskładniki: ${remote.nutrientProfile.availableNutrientCount}/11 (${remote.nutrientProfile.nutrientCoveragePercent}%)" +
                                    (remote.nutrientProfile.availableNutrientLabels.takeIf { it.isNotEmpty() }?.joinToString(", ")?.let { " · $it" } ?: " · brak danych"),
                                color = Pale, fontSize = 9.sp
                            )
                            FoodBenefitCategories.categoriesFor(remote).takeIf { it.isNotEmpty() }?.let { categories ->
                                Text("Kategorie składu: " + categories.joinToString(" · ") { it.title }, color = Mint, fontSize = 10.sp)
                            }
                            FoodBenefitCategories.evidenceFor(remote, benefitCategory).takeIf { it.isNotEmpty() }?.let { evidence ->
                                Text("Dopasowanie: " + evidence.joinToString(" · "), color = Pale, fontSize = 10.sp)
                            }
                            Button(
                                onClick = {
                                    if (!isSelectingOnlineProduct) {
                                        scope.launch {
                                            isSelectingOnlineProduct = true
                                            try {
                                                val localData = withContext(Dispatchers.IO) {
                                                    val saved = runCatching { database.insertProduct(remote) }
                                                    val lastAmount = runCatching { database.getLastUsedAmount(remote.id) }.getOrNull()
                                                    Pair(saved, lastAmount)
                                                }
                                                onProductsChanged()
                                                selectedProduct = remote
                                                amount = localData.second?.let(::formatAmount) ?: "100"
                                                amountMode = if (remote.nutritionBasis == NutritionBasis.MILLILITERS) "ml" else "g"
                                                unitWeight = remote.unitWeightGrams?.toString() ?: ""
                                                message = when {
                                                    localData.first.getOrDefault(false) ->
                                                        "Produkt zapisany w telefonie. Ustaw porcję i dodaj ją do posiłku."
                                                    localData.first.isFailure ->
                                                        "Nie udało się zapisać produktu lokalnie, ale możesz użyć znalezionych danych w tym posiłku."
                                                    else ->
                                                        "Produkt już istnieje w bazie. Możesz ustawić porcję i dodać go do posiłku."
                                                }
                                            } catch (error: Exception) {
                                                selectedProduct = remote
                                                amount = "100"
                                                amountMode = if (remote.nutritionBasis == NutritionBasis.MILLILITERS) "ml" else "g"
                                                unitWeight = remote.unitWeightGrams?.toString() ?: ""
                                                message = "Wybrano produkt, ale nie udało się odczytać lokalnej porcji: ${error.message ?: "błąd bazy"}"
                                            } finally {
                                                isSelectingOnlineProduct = false
                                            }
                                        }
                                    }
                                },
                                enabled = !isSelectingOnlineProduct,
                                modifier = Modifier.fillMaxWidth()
                            ) { Text(if (isSelectingOnlineProduct) "Zapisywanie…" else "Wybierz i ustaw porcję") }
                        }
                    }
                }
            }
            if (onlineProducts.isNotEmpty()) {
                Text("Źródło: Open Food Facts · dane na licencji ODbL 1.0. To baza społecznościowa — sprawdź etykietę producenta, ponieważ wpisy mogą być niepełne lub błędne.", color = Pale, fontSize = 10.sp)
            }
            Text("Dodawanie krok po kroku: wybierz produkt (lub zapisz własny), ustaw ilość i naciśnij „Dodaj porcję do dziennika”. Samo wyszukiwanie online nie dodaje jeszcze wpisu do dziennika.", color = Pale, fontSize = 11.sp)
            OutlinedButton(
                onClick = { mealPhotoPicker.launch("image/*") },
                enabled = !preparingMealPhoto && !analyzingMealPhoto,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (preparingMealPhoto) "Przygotowuję zdjęcie…" else "📷 Wybierz zdjęcie posiłku")
            }
            preparedMealPhoto?.let { photo ->
                val previewBitmap = remember(photo) {
                    BitmapFactory.decodeByteArray(photo.jpegBytes, 0, photo.jpegBytes.size)
                }
                DisposableEffect(previewBitmap) {
                    onDispose { previewBitmap?.takeIf { !it.isRecycled }?.recycle() }
                }
                Card(colors = CardDefaults.cardColors(containerColor = Forest), shape = RoundedCornerShape(12.dp)) {
                    Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Zdjęcie gotowe do analizy", color = Mint, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        previewBitmap?.let { bitmap ->
                            Image(
                                bitmap = bitmap.asImageBitmap(),
                                contentDescription = "Wybrane zdjęcie posiłku",
                                modifier = Modifier.fillMaxWidth().heightIn(max = 220.dp),
                                contentScale = ContentScale.Fit
                            )
                        }
                        Text("Plik po oczyszczeniu: ${photo.sizeBytes / 1024} KB · ${photo.width} × ${photo.height} px", color = Pale, fontSize = 11.sp)
                        Button(
                            onClick = {
                                scope.launch {
                                    analyzingMealPhoto = true
                                    mealPhotoLabels = emptyList()
                                    try {
                                        mealPhotoLabels = withTimeout(30_000L) {
                                            withContext(Dispatchers.Default) {
                                                MealPhotoOnDeviceLabeler.analyze(photo)
                                            }
                                        }
                                        mealPhotoMessage = if (mealPhotoLabels.isEmpty()) {
                                            "Model nie znalazł pewnych etykiet. Spróbuj wyraźniejszego zdjęcia."
                                        } else {
                                            "To podpowiedzi modelu obrazu, a nie potwierdzone składniki ani wartości odżywcze."
                                        }
                                    } catch (_: TimeoutCancellationException) {
                                        mealPhotoMessage = "Analiza trwała zbyt długo. Spróbuj ponownie."
                                    } catch (error: CancellationException) {
                                        throw error
                                    } catch (error: Exception) {
                                        mealPhotoMessage = error.message ?: "Nie udało się przeanalizować zdjęcia."
                                    } finally {
                                        analyzingMealPhoto = false
                                    }
                                }
                            },
                            enabled = !analyzingMealPhoto,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (analyzingMealPhoto) "Analizuję na urządzeniu…" else "Rozpoznaj elementy zdjęcia")
                        }
                        if (mealPhotoLabels.isNotEmpty()) {
                            Text("PODPOWIEDZI MODELU", color = Mint, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            Text(
                                "Wybierz podpowiedź, wyszukaj produkt i potwierdź go samodzielnie. Nic nie trafia do dziennika automatycznie.",
                                color = Pale,
                                fontSize = 10.sp
                            )
                            mealPhotoLabels.forEach { label ->
                                val catalogueQuery = pl.michakrzycha.app.data.MealPhotoCatalogSearchHints.queryFor(label)
                                if (catalogueQuery != null) {
                                    OutlinedButton(
                                        onClick = { search = catalogueQuery; submittedSearch = catalogueQuery; searchSuggestionsDismissed = false },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            "Szukaj: $catalogueQuery · ${(label.confidence * 100).toInt()}% · ${label.confidenceDescription}",
                                            fontSize = 11.sp
                                        )
                                    }
                                } else {
                                    Text(
                                        "${label.displayName} · ${(label.confidence * 100).toInt()}% · ${label.confidenceDescription}",
                                        color = Pale,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                        OutlinedButton(onClick = {
                            preparedMealPhoto = null
                            mealPhotoLabels = emptyList()
                            mealPhotoMessage = null
                        }) {
                            Text("Usuń wybrane zdjęcie")
                        }
                    }
                }
            }
            mealPhotoMessage?.let { Text(it, color = Pale, fontSize = 11.sp) }
            Card(colors = CardDefaults.cardColors(containerColor = Forest), shape = RoundedCornerShape(14.dp)) {
                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text("DODAJ DO POSIŁKU", color = Pale, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        MealType.values().forEach { meal ->
                            if (selectedMeal == meal) {
                                Button(onClick = { changeDraftMeal(meal) }, modifier = Modifier.weight(1f)) {
                                    Text("✓\n${meal.label}", fontSize = 9.sp, maxLines = 2)
                                }
                            } else {
                                OutlinedButton(onClick = { changeDraftMeal(meal) }, modifier = Modifier.weight(1f)) {
                                    Text(meal.label, fontSize = 9.sp, maxLines = 2)
                                }
                            }
                        }
                    }
                }
            }
            if (search.isBlank() && suggestedProducts.isNotEmpty()) {
                Text("OSTATNIO I NAJCZĘŚCIEJ WYBIERANE · SZYBKI DOSTĘP", color = Mint, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    suggestedProducts.forEach { suggestion ->
                        val previousAmount = recentAmounts[suggestion.id] ?: 100.0
                        val suggestedAmountMatches = pendingSuggestedIngredient?.let { ingredientName ->
                            MealIngredientSuggestionEngine.matchesIngredientProduct(ingredientName, suggestion.name)
                        } == true
                        val quickAddAmount = QuickAddAmountResolver.resolve(
                            suggestedAmount = suggestedAmountForSelection,
                            suggestedAmountMatches = suggestedAmountMatches,
                            lastUsedAmount = previousAmount
                        )
                        Card(colors = CardDefaults.cardColors(containerColor = Forest), shape = RoundedCornerShape(12.dp)) {
                            Column(
                                Modifier.widthIn(min = 132.dp, max = 180.dp).padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(suggestion.name, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 2)
                                Text(
                                    "${(suggestion.caloriesPer100 * quickAddAmount / 100.0).toInt()} kcal · B ${formatAmount(suggestion.proteinPer100 * quickAddAmount / 100.0)} g · ${formatAmount(quickAddAmount)} ${if (suggestion.nutritionBasis == NutritionBasis.MILLILITERS) "ml" else "g"} · ${if (suggestedAmountMatches) "proponowana" else "ostatnia"} porcja",
                                    color = Pale, fontSize = 9.sp, maxLines = 2
                                )
                                OutlinedButton(
                                    onClick = {
                                        selectedProduct = suggestion
                                        amount = formatAmount(quickAddAmount)
                                        amountMode = if (suggestion.nutritionBasis == NutritionBasis.MILLILITERS) "ml" else "g"
                                        unitWeight = suggestion.unitWeightGrams?.toString() ?: ""
                                        message = null
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text("Zmień porcję", fontSize = 10.sp) }
                                Button(
                                    onClick = {
                                        if (!isAddingEntry) {
                                            scope.launch {
                                                isAddingEntry = true
                                                try {
                                                    val keepBuildingMeal = selectedIngredientTemplate != null
                                                    val added = if (keepBuildingMeal) {
                                                        val updatedDraft = DraftMealOperations.add(draftMealEntries, FoodEntry(
                                                            UUID.randomUUID().toString(), suggestion, quickAddAmount, selectedMeal
                                                        ))
                                                        if (updatedDraft == draftMealEntries) {
                                                            false
                                                        } else {
                                                            draftMealEntries = updatedDraft
                                                            pendingSuggestedIngredient?.takeIf { ingredientName ->
                                                                MealIngredientSuggestionEngine.matchesIngredientProduct(ingredientName, suggestion.name)
                                                            }?.let { completedSuggestedIngredients = completedSuggestedIngredients + it }
                                                            pendingSuggestedIngredient = null
                                                            suggestedAmountForSelection = null
                                                            true
                                                        }
                                                    } else onAddEntry(suggestion, quickAddAmount, false)
                                                    if (added && !keepBuildingMeal) lastUsedAmountsRefresh++
                                                    message = if (added && keepBuildingMeal) {
                                                        "Dodano do podglądu (jeszcze nie do dziennika): ${suggestion.name} · ${formatAmount(quickAddAmount)} ${if (suggestion.nutritionBasis == NutritionBasis.MILLILITERS) "ml" else "g"}."
                                                    } else if (added) {
                                                        "Dodano: ${suggestion.name} · ${formatAmount(quickAddAmount)} ${if (suggestion.nutritionBasis == NutritionBasis.MILLILITERS) "ml" else "g"}."
                                                    } else if (keepBuildingMeal) {
                                                        "Nie dodano do podglądu. Sprawdź limit 40 składników lub poprawność ilości."
                                                    } else "Nie udało się zapisać produktu. Spróbuj ponownie."
                                                } catch (error: Exception) {
                                                    message = error.message ?: "Wystąpił błąd podczas dodawania produktu."
                                                } finally {
                                                    isAddingEntry = false
                                                }
                                            }
                                        }
                                    },
                                    enabled = !isAddingEntry,
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text(if (isAddingEntry) "Dodawanie…" else if (selectedIngredientTemplate != null) "＋ Dodaj do dania" else "＋ Dodaj jednym kliknięciem", fontSize = 10.sp) }
                            }
                        }
                    }
                }
            }
            OutlinedButton(
                onClick = { showCatalogTools = !showCatalogTools },
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (showCatalogTools) "Ukryj narzędzia bazy" else "Zarządzaj bazą i importem") }
            if (showCatalogTools) {
            Text("Nie musisz dodawać produktów pojedynczo. Zaimportuj cały katalog z CSV albo pobierz gotową kategorię online.", color = Pale, fontSize = 11.sp)
            OutlinedButton(
                onClick = { csvTemplateLauncher.launch("szablon_produktow_micha_krzycha.csv") },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Pobierz szablon CSV do uzupełnienia") }
            OutlinedButton(
                onClick = { csvExportLauncher.launch("micha_krzycha_katalog_produktow.csv") },
                enabled = products.isNotEmpty() && !importingCsv && importingCategory == null,
                modifier = Modifier.fillMaxWidth()
            ) { Text("Eksportuj cały katalog produktów do CSV") }
            OutlinedButton(
                onClick = { updateExistingProducts = !updateExistingProducts },
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (updateExistingProducts) "✓ Aktualizuj istniejące produkty przy imporcie" else "Importuj bez zmieniania istniejących danych") }
            OutlinedButton(
                onClick = { csvImportLauncher.launch(arrayOf("text/*", "application/*")) },
                enabled = !importingCsv,
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (importingCsv) "Importuję plik…" else "Importuj wiele produktów z CSV") }
            Text("Import online · do 100 produktów na stronę", color = Mint, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            Text("Strony pobierają kolejne porcje katalogu. Produkty są zapisywane lokalnie i dostępne offline.", color = Pale, fontSize = 10.sp)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { importAllCategoryPages = !importAllCategoryPages },
                    enabled = importingCategory == null && !importingCsv
                ) {
                    Text(if (importAllCategoryPages) "✓ 5 stron (do 500)" else "Jedna strona", fontSize = 10.sp)
                }
                Text(
                    if (importAllCategoryPages) "Pobierze strony 1–5 po kolei." else "Wybierz stronę do pobrania.",
                    color = Pale,
                    fontSize = 10.sp
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                (1..5).forEach { page ->
                    if (categoryPage == page) {
                        Button(
                            onClick = { categoryPage = page },
                            enabled = importingCategory == null && !importingCsv,
                            modifier = Modifier.weight(1f)
                        ) { Text("$page", fontSize = 11.sp) }
                    } else {
                        OutlinedButton(
                            onClick = { categoryPage = page },
                            enabled = importingCategory == null && !importingCsv,
                            modifier = Modifier.weight(1f)
                        ) { Text("$page", fontSize = 11.sp) }
                    }
                }
            }
            listOf(
                "Nabiał" to "dairies",
                "Owoce" to "fruits",
                "Warzywa" to "vegetables",
                "Pieczywo" to "breads",
                "Płatki i musli" to "breakfast-cereals",
                "Mięso" to "meats",
                "Ryby" to "fish",
                "Napoje" to "beverages",
                "Makarony" to "pastas",
                "Przekąski" to "snacks",
                "Produkty roślinne" to "plant-based-foods",
                "Mrożonki" to "frozen-foods",
                "Jajka" to "eggs",
                "Sosy" to "sauces"
            ).chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    row.forEach { (label, tag) ->
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    importingCategory = tag
                                    bulkImportMessage = null
                                    try {
                                        val requestedPage = categoryPage
                                    val requestedPages = if (importAllCategoryPages) 1..5 else requestedPage..requestedPage
                                    val combinedProducts = mutableListOf<FoodProduct>()
                                    val stalePages = mutableListOf<Int>()
                                    var failedPage: Int? = null
                                    for (page in requestedPages) {
                                        val categoryCacheKey = "category:$tag:page:$page:limit:100"
                                        try {
                                            val remote = FoodSearchCache.get(categoryCacheKey)
                                                ?: OpenFoodFactsClient.searchCategory(tag, 100, page).also {
                                                    FoodSearchCache.put(categoryCacheKey, it)
                                                }
                                            combinedProducts += remote
                                        } catch (error: Exception) {
                                            val stale = FoodSearchCache.getStale(categoryCacheKey)
                                            if (!stale.isNullOrEmpty()) {
                                                combinedProducts += stale
                                                stalePages += page
                                            } else {
                                                failedPage = page
                                                break
                                            }
                                        }
                                        if (importAllCategoryPages && page < requestedPages.last) delay(300)
                                    }
                                    if (combinedProducts.isEmpty()) {
                                        bulkImportMessage = failedPage?.let {
                                            "Nie udało się pobrać strony $it: sprawdź połączenie i spróbuj ponownie."
                                        } ?: "Nie znaleziono produktów w tej kategorii."
                                    } else {
                                        val result = withContext(Dispatchers.IO) {
                                            database.importProducts(combinedProducts.distinctBy { it.barcode?.takeIf(String::isNotBlank) ?: "${it.name.lowercase(Locale.ROOT)}|${it.brand.orEmpty()}|${it.stores.orEmpty()}" }, updateExistingProducts)
                                        }
                                        onProductsChanged()
                                        val pageLabel = if (importAllCategoryPages) "strony 1–5" else "strona $requestedPage"
                                        val staleLabel = if (stalePages.isEmpty()) "" else " Dane z pamięci podręcznej: strony ${stalePages.joinToString()}."
                                        val failedLabel = failedPage?.let { " Przerwano na stronie $it." }.orEmpty()
                                        bulkImportMessage = "$label · $pageLabel: pobrano ${combinedProducts.size}, dodano ${result.inserted}, zaktualizowano ${result.updated}, pominięto ${result.duplicates}.$staleLabel$failedLabel"
                                    }
                                    } finally {
                                        importingCategory = null
                                    }
                                }
                            },
                            enabled = importingCategory == null && !importingCsv,
                            modifier = Modifier.weight(1f)
                        ) { Text(if (importingCategory == tag) "Pobieram…" else label, fontSize = 10.sp) }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
            bulkImportMessage?.let { Text(it, color = Mint, fontSize = 11.sp) }
            }
            OutlinedButton(
                onClick = {
                    GmsBarcodeScanning.getClient(context).startScan()
                        .addOnSuccessListener { result ->
                            val scanned = result.rawValue.orEmpty()
                            val normalizedBarcode = FoodBarcodeValidator.normalize(scanned)
                            if (normalizedBarcode == null) {
                                message = "Skan nie zawiera poprawnego kodu EAN/UPC. Spróbuj ponownie lub wpisz kod ręcznie."
                            } else {
                                barcodeQuery = normalizedBarcode
                                search = normalizedBarcode
                                submittedSearch = normalizedBarcode
                                onlineSubmittedSearch = normalizedBarcode
                                onlineMessage = null
                                searchSuggestionsDismissed = false
                                selectedProduct = null
                                favoritesOnly = false
                                basisFilter = "ALL"
                                benefitCategory = FoodBenefitCategory.ALL
                                catalogGroup = FoodCatalogGroup.ALL
                                sortMode = "NAME"
                                onlineProducts = emptyList()
                                onlineSearchTerm = null
                                message = "Odczytano kod. Szukam bezpośrednio w Open Food Facts…"
                                searchRetryNonce++
                            }
                        }
                        .addOnFailureListener { error -> message = error.message ?: "Nie udało się uruchomić skanera." }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !onlineLoading
            ) { Text(if (onlineLoading) "Szukam kodu…" else "▦ Skanuj kod kreskowy aparatem") }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    barcodeQuery, { barcodeQuery = it.filter(Char::isDigit).take(14) },
                    label = { Text("Lub wpisz kod EAN") },
                    modifier = Modifier.weight(1f), singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                OutlinedButton(
                    onClick = {
                        val normalized = FoodBarcodeValidator.normalize(barcodeQuery)
                        if (normalized != null) {
                            search = normalized
                            submittedSearch = normalized
                            onlineSubmittedSearch = normalized
                            onlineMessage = null
                            searchSuggestionsDismissed = false
                            selectedProduct = null
                            favoritesOnly = false
                            basisFilter = "ALL"
                            benefitCategory = FoodBenefitCategory.ALL
                            catalogGroup = FoodCatalogGroup.ALL
                            sortMode = "NAME"
                            onlineProducts = emptyList()
                            onlineSearchTerm = null
                            message = "Szukam kodu bezpośrednio w Open Food Facts…"
                            searchRetryNonce++
                        }
                    },
                    enabled = FoodBarcodeValidator.normalize(barcodeQuery) != null
                ) { Text("Szukaj") }
            }
            Text("Wyszukiwanie nazwy uruchamia się po zatwierdzeniu. Po skanowaniu kod jest sprawdzany najpierw w Open Food Facts, a lokalna baza służy jako zapasowa.", color = Pale, fontSize = 10.sp)
            if (onlineLoading) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Mint, strokeWidth = 2.dp)
                    Text("  Przeszukuję Open Food Facts…", color = Pale, fontSize = 11.sp)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                if (favoritesOnly) {
                    Button(onClick = { favoritesOnly = false }, modifier = Modifier.weight(1f)) { Text("★ Ulubione · aktywne") }
                } else {
                    OutlinedButton(onClick = { favoritesOnly = true }, modifier = Modifier.weight(1f)) { Text("☆ Tylko ulubione") }
                }
                OutlinedButton(
                    onClick = {
                        sortMode = when (sortMode) {
                            "NAME" -> "CALORIES_ASC"
                            "CALORIES_ASC" -> "PROTEIN_DESC"
                            "PROTEIN_DESC" -> if (benefitCategory == FoodBenefitCategory.ALL) "NAME" else "BENEFIT_DESC"
                            else -> "NAME"
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(when (sortMode) {
                        "CALORIES_ASC" -> "Sort: kcal ↑"
                        "PROTEIN_DESC" -> "Sort: białko ↓"
                        "BENEFIT_DESC" -> "Sort: składnik ↓"
                        else -> "Sort: A–Z"
                    })
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf("ALL" to "Wszystkie", "GRAMS" to "Na gramy", "MILLILITERS" to "Na ml").forEach { (value, label) ->
                    if (basisFilter == value) {
                        Button(onClick = { basisFilter = value }, modifier = Modifier.weight(1f)) {
                            Text(label, fontSize = 10.sp, maxLines = 1)
                        }
                    } else {
                        OutlinedButton(onClick = { basisFilter = value }, modifier = Modifier.weight(1f)) {
                            Text(label, fontSize = 10.sp, maxLines = 1)
                        }
                    }
                }
            }
            Text("SKLEP", color = Mint, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FoodRetailer.values().forEach { retailer ->
                    val count = retailerProductCounts[retailer] ?: 0
                    val label = retailer.title + " · " + count
                    if (selectedRetailer == retailer) {
                        Button(onClick = { selectedRetailer = retailer }) { Text(label, fontSize = 10.sp, maxLines = 1) }
                    } else {
                        OutlinedButton(onClick = { selectedRetailer = retailer }) { Text(label, fontSize = 10.sp, maxLines = 1) }
                    }
                }
            }
            Text("GRUPY PRODUKTÓW", color = Mint, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FoodCatalogGroup.values().forEach { group ->
                    val count = catalogGroupCounts[group] ?: if (group == FoodCatalogGroup.ALL) products.size else 0
                    val label = group.title + " · " + count
                    if (catalogGroup == group) {
                        Button(onClick = { catalogGroup = group }) { Text(label, fontSize = 10.sp, maxLines = 1) }
                    } else {
                        OutlinedButton(onClick = { catalogGroup = group }) { Text(label, fontSize = 10.sp, maxLines = 1) }
                    }
                }
            }
            Text("KATEGORIE SKŁADNIKÓW", color = Mint, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FoodBenefitCategory.values().forEach { category ->
                    val categoryCount = benefitCategoryCounts[category]
                        ?: if (category == FoodBenefitCategory.ALL) products.size else 0
                    val categoryLabel = category.title + " · " + categoryCount
                    if (benefitCategory == category) {
                        Button(onClick = { benefitCategory = category }) {
                            Text(categoryLabel, fontSize = 10.sp, maxLines = 1)
                        }
                    } else {
                        OutlinedButton(onClick = { benefitCategory = category }) {
                            Text(categoryLabel, fontSize = 10.sp, maxLines = 1)
                        }
                    }
                }
            }
            Text(
                benefitCategory.description + " Kategorie wynikają wyłącznie z dostępnych danych na 100 g/ml; brak danych nie jest uznawany za zero.",
                color = Pale,
                fontSize = 10.sp
            )
            Text(
                "To filtry według składu żywności, nie porady medyczne ani obietnica leczenia chorób.",
                color = Pale,
                fontSize = 10.sp
            )
            Text(
                if (visibleProducts.isEmpty()) {
                    if (favoritesOnly) "Brak ulubionych produktów pasujących do wyszukiwania." else "Brak produktów pasujących do wyszukiwania."
                } else "${visibleProducts.size} produktów w lokalnej bazie",
                color = Pale,
                fontSize = 10.sp
            )
            if (visibleProducts.isEmpty() && search.isBlank() && !favoritesOnly) {
                Text("Twoja baza jest gotowa na kolejne produkty. Dodaj własny produkt, zaimportuj CSV albo skorzystaj z wyszukiwania online.", color = Pale, fontSize = 11.sp)
            }
            if (visibleProducts.isEmpty() && (search.isNotBlank() || favoritesOnly || benefitCategory != FoodBenefitCategory.ALL || catalogGroup != FoodCatalogGroup.ALL || basisFilter != "ALL")) {
                OutlinedButton(
                    onClick = {
                        search = ""
                        submittedSearch = ""
                        favoritesOnly = false
                        benefitCategory = FoodBenefitCategory.ALL
                        basisFilter = "ALL"
                        sortMode = "NAME"
                        showAllProducts = true
                        onlineProducts = emptyList()
                        onlineSearchTerm = null
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Wyczyść filtry i pokaż całą bazę") }
            }
            if (search.isBlank()) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        if (showAllProducts) "CAŁA BAZA PRODUKTÓW" else "NAJCZĘŚCIEJ WYBIERANE",
                        color = Mint,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(onClick = { showAllProducts = !showAllProducts }) {
                        Text(if (showAllProducts) "Pokaż propozycje" else "Cała baza")
                    }
                }
            }
            displayedProducts.forEach { product ->
                val favorite = product.id in favoriteProductIds
                Card(
                    colors = CardDefaults.cardColors(containerColor = Forest),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(Modifier.fillMaxWidth().padding(11.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(product.name, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                listOfNotNull(product.brand, product.stores).filter { it.isNotBlank() }.takeIf { it.isNotEmpty() }?.let { Text(it.joinToString(" · "), color = Mint, fontSize = 10.sp) }
                                Text("${product.caloriesPer100.toInt()} kcal · B ${formatAmount(product.proteinPer100)} g · T ${formatAmount(product.fatPer100)} g · W ${formatAmount(product.carbohydratesPer100)} g / 100 ${if (product.nutritionBasis == NutritionBasis.MILLILITERS) "ml" else "g"}", color = Pale, fontSize = 10.sp)
                                Text(
                                    "Mikroskładniki: ${product.nutrientProfile.availableNutrientCount}/11 (${product.nutrientProfile.nutrientCoveragePercent}%)" +
                                        (product.nutrientProfile.availableNutrientLabels.takeIf { it.isNotEmpty() }?.joinToString(", ")?.let { " · $it" } ?: " · brak danych"),
                                    color = Pale, fontSize = 9.sp
                                )
                                FoodBenefitCategories.categoriesFor(product).takeIf { it.isNotEmpty() }?.let { categories ->
                                    Text("Kategorie składu: " + categories.joinToString(" · ") { it.title }, color = Mint, fontSize = 10.sp)
                                }
                                FoodBenefitCategories.evidenceFor(product, benefitCategory).takeIf { it.isNotEmpty() }?.let { evidence ->
                                    Text("Dopasowanie: " + evidence.joinToString(" · "), color = Pale, fontSize = 10.sp)
                                }
                            }
                            TextButton(onClick = {
                                val nextFavorite = !favorite
                                favoriteProductIds = if (nextFavorite) favoriteProductIds + product.id else favoriteProductIds - product.id
                                scope.launch {
                                    withContext(Dispatchers.IO) {
                                        database.setFavorite(product.id, nextFavorite)
                                    }
                                }
                            }) { Text(if (favorite) "★" else "☆", color = Mint, fontSize = 18.sp) }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            OutlinedButton(onClick = { editingProduct = product }, modifier = Modifier.weight(1f)) { Text("Edytuj") }
                            Button(
                                onClick = {
                                    selectedProduct = product
                                    val matchedSuggestion = suggestedAmountForSelection?.takeIf {
                                        pendingSuggestedIngredient?.let { ingredientName ->
                                            MealIngredientSuggestionEngine.matchesIngredientProduct(ingredientName, product.name)
                                        } == true
                                    }
                                    suggestedAmountForSelection = null
                                    amountMode = if (product.nutritionBasis == NutritionBasis.MILLILITERS) "ml" else "g"
                                    unitWeight = product.unitWeightGrams?.toString() ?: ""
                                    message = null
                                    scope.launch {
                                        val cachedAmount = RecentAmountCache.resolve(product.id, recentAmounts)
                                        val rememberedAmount = cachedAmount ?: withContext(Dispatchers.IO) {
                                            database.getLastUsedAmount(product.id)
                                        }
                                        if (rememberedAmount != null && cachedAmount == null) {
                                            recentAmounts = RecentAmountCache.remember(recentAmounts, product.id, rememberedAmount)
                                        }
                                        if (selectedProduct?.id == product.id) {
                                            amount = QuickAddAmountResolver.resolve(
                                                suggestedAmount = matchedSuggestion,
                                                suggestedAmountMatches = matchedSuggestion != null,
                                                lastUsedAmount = rememberedAmount
                                            ).let(::formatAmount)
                                        }
                                    }
                                },
                                modifier = Modifier.weight(1.3f)
                            ) { Text("Wybierz do: ${selectedMeal.label}") }
                        }
                    }
                }
            }
            if (productsForDisplay.size > productDisplayLimit) {
                OutlinedButton(
                    onClick = { productDisplayLimit = (productDisplayLimit + 40).coerceAtMost(productsForDisplay.size) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Pokaż kolejne ${minOf(40, productsForDisplay.size - productDisplayLimit)} produktów · ${productsForDisplay.size - productDisplayLimit} pozostało")
                }
            }
            selectedProduct?.let { product ->
                val householdMeasures = remember(product.id, product.name, product.unitWeightGrams) {
                    HouseholdMeasureCatalog.forProduct(product)
                }
                val householdVolumeMeasures = remember(product.id, product.name, product.nutritionBasis) {
                    HouseholdMeasureCatalog.forLiquidProduct(product)
                }
                LaunchedEffect(product.id) {
                    val portions = withContext(Dispatchers.IO) { database.getPortions(product.id) }
                    if (selectedProduct?.id == product.id) {
                        savedPortions = portions
                        portionName = ""
                    }
                }
                LaunchedEffect(product.id, recentAmounts[product.id]) {
                    lastUsedAmount = recentAmounts[product.id]
                }
                AlertDialog(
                    onDismissRequest = { if (!isAddingEntry) selectedProduct = null },
                    title = { Text("Dodaj produkt", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp) },
                    text = {
                        Card(colors = CardDefaults.cardColors(containerColor = Forest), shape = RoundedCornerShape(18.dp)) {
                    Column(
                        Modifier.fillMaxWidth().heightIn(max = 520.dp).verticalScroll(rememberScrollState()).padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        Text("WYBRANY PRODUKT", color = Mint, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text(product.name, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
                        Text("POSIŁEK: ${selectedMeal.label}", color = Mint, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Card(
                            colors = CardDefaults.cardColors(containerColor = ForestCard),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text("WARTOŚCI ODŻYWCZE / 100 ${if (product.nutritionBasis == NutritionBasis.MILLILITERS) "ml" else "g"} · ${product.brand?.takeIf { it.isNotBlank() } ?: "bez podanej marki"}", color = Mint, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                Text("${product.caloriesPer100.toInt()} kcal", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                                Text("Białko  ${formatAmount(product.proteinPer100)} g     Tłuszcz  ${formatAmount(product.fatPer100)} g     Węglowodany  ${formatAmount(product.carbohydratesPer100)} g", color = Pale, fontSize = 11.sp)
                            }
                        }
                        lastUsedAmount?.let { previousAmount ->
                            Text(
                                "Ostatnio użyta porcja: ${formatAmount(previousAmount)} ${if (product.nutritionBasis == NutritionBasis.MILLILITERS) "ml" else "g"} · ${(product.caloriesPer100 * previousAmount / 100.0).toInt()} kcal",
                                color = Pale, fontSize = 10.sp
                            )
                        }
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF173B30)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("ILE DODAJESZ?", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                                Text("Produkt: ${product.name}", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                Text("Jednostka: ${if (amountMode == "piece") unitLabel else if (product.nutritionBasis == NutritionBasis.MILLILITERS) "mililitry (ml)" else "gramy (g)"}", color = Mint, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Text("Wpisz ilość poniżej. Aplikacja pokaże przeliczenie na wartości odżywcze.", color = Pale, fontSize = 12.sp)
                            }
                        }
                        Text("USTAW ILOŚĆ", color = Mint, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    OutlinedButton(
                        onClick = {
                            amountMode = if (product.nutritionBasis == NutritionBasis.MILLILITERS) "ml" else "g"
                            scope.launch {
                                val rememberedAmount = withContext(Dispatchers.IO) {
                                    database.getLastUsedAmount(product.id)
                                }
                                if (selectedProduct?.id == product.id) {
                                    amount = rememberedAmount?.let(::formatAmount) ?: "100"
                                }
                            }
                        }
                    ) { Text(if (amountMode == "piece") if (product.nutritionBasis == NutritionBasis.MILLILITERS) "ml" else "g" else "✓ $amountMode") }
                    OutlinedButton(onClick = {
                        amountMode = "piece"
                        amount = "1"
                        unitLabel = "szt."
                        unitWeight = product.unitWeightGrams?.toString() ?: ""
                    }) { Text(if (amountMode == "piece") "✓ szt. / porcje" else "szt. / porcje") }
                }
                OutlinedTextField(
                    amount, { amount = normalizeDecimalInput(it) },
                    label = { Text(if (amountMode == "piece") "ILOŚĆ · ${unitLabel.uppercase(Locale("pl", "PL"))}" else "ILOŚĆ W ${if (product.nutritionBasis == NutritionBasis.MILLILITERS) "ML" else "GRAMACH (G)"}", fontSize = 13.sp, fontWeight = FontWeight.Bold) },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color.White),
                    singleLine = true
                )
                Text(
                    if (amountMode == "piece") "Ilość: ${amount.ifBlank { "0" }} × ${unitLabel} · masa miary: ${unitWeight.ifBlank { "—" }} g"
                    else "Dodawana ilość: ${amount.ifBlank { "0" }} ${if (product.nutritionBasis == NutritionBasis.MILLILITERS) "ml" else "g"}",
                    color = Mint, fontSize = 14.sp, fontWeight = FontWeight.Bold
                )
                if (amountMode != "piece") {
                    Text("SZYBKA KOREKTA ILOŚCI · ${if (product.nutritionBasis == NutritionBasis.MILLILITERS) "ml" else "g"}", color = Pale, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MealQuantityAdjustmentPolicy.steps(product).forEach { step ->
                            OutlinedButton(
                                onClick = {
                                    MealQuantityAdjustmentPolicy.adjust(amount, -step)?.let { amount = it }
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text("−${formatAmount(step)}") }
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MealQuantityAdjustmentPolicy.steps(product).forEach { step ->
                            OutlinedButton(
                                onClick = {
                                    MealQuantityAdjustmentPolicy.adjust(amount, step)?.let { amount = it }
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text("+${formatAmount(step)}") }
                        }
                    }
                }
                lastUsedAmount?.let { previous ->
                    OutlinedButton(
                        onClick = {
                            amountMode = if (product.nutritionBasis == NutritionBasis.MILLILITERS) "ml" else "g"
                            amount = formatAmount(previous)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("↶ Przywróć ostatnią porcję · ${formatAmount(previous)} ${if (product.nutritionBasis == NutritionBasis.MILLILITERS) "ml" else "g"}")
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    QuickAmountPresetCatalog.forProduct(product).forEach { preset ->
                        OutlinedButton(
                            onClick = {
                                amountMode = if (product.nutritionBasis == NutritionBasis.MILLILITERS) "ml" else "g"
                                amount = formatAmount(preset)
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("${formatAmount(preset)} ${if (product.nutritionBasis == NutritionBasis.MILLILITERS) "ml" else "g"}", fontSize = 10.sp)
                                Text("${(product.caloriesPer100 * preset / 100.0).toInt()} kcal", fontSize = 9.sp, color = Mint)
                            }
                        }
                    }
                }
                if (householdMeasures.isNotEmpty()) {
                    Text("ŚCIĄGA MIAR · WARTOŚCI ORIENTACYJNE", color = Mint, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        householdMeasures.forEach { measure ->
                            OutlinedButton(onClick = {
                                amountMode = "piece"
                                amount = "1"
                                unitWeight = formatAmount(measure.grams)
                                unitLabel = measure.label
                            }) {
                                Text("${measure.label} · ${formatAmount(measure.grams)} g", fontSize = 10.sp)
                            }
                        }
                    }
                    Text("Wybierz miarę, a potem zmień ilość, np. 2 łyżeczki. Waga jest średnia — dokładna zależy od produktu i wielkości porcji.", color = Pale, fontSize = 10.sp)
                }
                if (householdVolumeMeasures.isNotEmpty()) {
                    Text("SZYBKIE MIARY NAPOJÓW · MILILITRY", color = Mint, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        householdVolumeMeasures.forEach { measure ->
                            OutlinedButton(onClick = {
                                amountMode = "ml"
                                amount = formatAmount(measure.milliliters)
                                unitLabel = measure.label
                            }) {
                                Text("${measure.label} · ${formatAmount(measure.milliliters)} ml", fontSize = 10.sp)
                            }
                        }
                    }
                    Text("Wybierz objętość, np. puszkę piwa 330 ml lub kubek kawy 250 ml. Kalorie liczone są bezpośrednio z wartości na 100 ml — bez zgadywania gęstości.", color = Pale, fontSize = 10.sp)
                }
                if (amountMode == "piece" && product.nutritionBasis == NutritionBasis.MILLILITERS && product.densityGramsPerMl == null) {
                    Text("Brak gęstości produktu. Nie przeliczę sztuk na ml w ciemno — uzupełnij gęstość w edycji produktu.", color = Mint, fontSize = 10.sp)
                }
                if (amountMode == "piece") {
                    OutlinedTextField(
                        unitWeight, { unitWeight = it },
                        label = { Text("Masa jednej miary (g) · ${unitLabel}") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    OutlinedButton(onClick = {
                        val mass = unitWeight.toDoubleOrNullFlexible()
                        if (mass != null && mass.isFinite() && mass in 0.1..5000.0) {
                            scope.launch {
                                val updated = product.copy(unitWeightGrams = mass)
                                val saved = withContext(Dispatchers.IO) { database.updateProduct(updated) }
                                if (saved) {
                                    selectedProduct = updated
                                    message = "Zapamiętano masę jednej sztuki: ${formatAmount(mass)} g."
                                } else message = "Nie udało się zapisać masy sztuki."
                            }
                        } else message = "Podaj prawidłową masę jednej sztuki."
                    }, modifier = Modifier.fillMaxWidth()) { Text("Zapisz masę miary dla tego produktu") }
                }
                val enteredAmount = amount.toDoubleOrNullFlexible()
                val nutritionAmount = if (amountMode == "piece") {
                    val mass = unitWeight.toDoubleOrNullFlexible()
                    if (enteredAmount != null && mass != null) FoodPortionCalculator.nutritionAmountForPieces(
                        enteredAmount, mass, product.nutritionBasis, product.densityGramsPerMl
                    ) else null
                } else enteredAmount
                if (amountMode == "piece" && nutritionAmount != null) {
                    Text("${formatAmount(enteredAmount!!)} × ${unitLabel} (${formatAmount(unitWeight.toDoubleOrNullFlexible()!!)} g) = ${formatAmount(nutritionAmount)} ${if (product.nutritionBasis == NutritionBasis.MILLILITERS) "ml" else "g"}", color = Pale, fontSize = 11.sp)
                }
                if (savedPortions.isNotEmpty()) {
                    Text("SZYBKIE PORCJE", color = Mint, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        savedPortions.forEach { portion ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                OutlinedButton(onClick = {
                                    amountMode = if (product.nutritionBasis == NutritionBasis.MILLILITERS) "ml" else "g"
                                    amount = formatAmount(portion.amountGrams)
                                }) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("${portion.name} · ${formatAmount(portion.amountGrams)} ${if (product.nutritionBasis == NutritionBasis.MILLILITERS) "ml" else "g"}", fontSize = 10.sp)
                                        Text("${(product.caloriesPer100 * portion.amountGrams / 100.0).toInt()} kcal", fontSize = 9.sp, color = Mint)
                                    }
                                }
                                TextButton(onClick = {
                                    scope.launch {
                                        val deleted = withContext(Dispatchers.IO) { database.deletePortion(portion.id) }
                                        if (deleted) savedPortions = withContext(Dispatchers.IO) { database.getPortions(product.id) }
                                        else message = "Nie udało się usunąć zapisanej porcji."
                                    }
                                }) { Text("×") }
                            }
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = portionName,
                        onValueChange = { portionName = it.take(40) },
                        label = { Text("Nazwa porcji (np. kubek)") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedButton(onClick = {
                        val portionAmount = nutritionAmount
                        val name = portionName.trim()
                        if (name.isNotBlank() && portionAmount != null && portionAmount.isFinite() && portionAmount > 0.0) {
                            scope.launch {
                                val saved = withContext(Dispatchers.IO) {
                                    database.savePortion(product.id, name, portionAmount)
                                }
                                if (saved) {
                                    savedPortions = withContext(Dispatchers.IO) { database.getPortions(product.id) }
                                    portionName = ""
                                    message = "Zapisano porcję: $name · ${formatAmount(portionAmount)} ${if (product.nutritionBasis == NutritionBasis.MILLILITERS) "ml" else "g"}."
                                } else message = "Nie udało się zapisać porcji."
                            }
                        } else message = "Podaj nazwę i prawidłową ilość porcji."
                    }) { Text("Zapisz") }
                }
                val portionNutrition = if (amountMode == "piece") {
                    val mass = unitWeight.toDoubleOrNullFlexible()
                    if (enteredAmount != null && mass != null) {
                        FoodPortionCalculator.nutritionForMeasure(
                            product, enteredAmount, mass, NutritionBasis.GRAMS
                        )
                    } else null
                } else if (enteredAmount != null) {
                    FoodPortionCalculator.nutritionForMeasure(
                        product, 1.0, enteredAmount, product.nutritionBasis
                    )
                } else null
                if (portionNutrition != null && nutritionAmount != null && nutritionAmount > 0) {
                    Text(
                        "Porcja: ${portionNutrition.caloriesKcal.toInt()} kcal · B ${formatAmount(portionNutrition.proteinGrams)} g · T ${formatAmount(portionNutrition.fatGrams)} g · W ${formatAmount(portionNutrition.carbohydratesGrams)} g",
                        color = Pale, fontSize = 12.sp
                    )
                }
                Button(
                    onClick = {
                        if (isAddingEntry) return@Button
                        if (nutritionAmount == null || !nutritionAmount.isFinite() || nutritionAmount !in 0.000001..100000.0) {
                            message = "Podaj ilość od 0,000001 do 100 000 ${if (product.nutritionBasis == NutritionBasis.MILLILITERS) "ml" else "g"}."
                        } else {
                            val keepBuildingMeal = selectedIngredientTemplate != null
                            scope.launch {
                                isAddingEntry = true
                                try {
                                    val saved = if (keepBuildingMeal) {
                                        val entry = FoodEntry(UUID.randomUUID().toString(), product, nutritionAmount, selectedMeal)
                                        draftMealEntries = DraftMealOperations.add(draftMealEntries, entry)
                                        true
                                    } else {
                                        onAddEntry(product, nutritionAmount, false)
                                    }
                                    message = if (saved && keepBuildingMeal) "Dodano składnik do podglądu dania." else if (saved) "Dodano do dziennika." else "Nie udało się zapisać wpisu. Spróbuj ponownie."
                                    if (saved) {
                                        if (!keepBuildingMeal) {
                                            val normalizedProductName = FoodProductSearchRanking.normalize(product.name)
                                            showSandwichAddOns = showSandwichAddOns || normalizedProductName.split(' ').any {
                                                it in setOf("chleb", "bulka", "kajzerka", "pieczywo", "bagietka", "tost")
                                            }
                                            lastUsedAmount = nutritionAmount
                                            recentAmounts = RecentAmountCache.remember(recentAmounts, product.id, nutritionAmount)
                                            lastUsedAmountsRefresh++
                                        }
                                        selectedProduct = null
                                        search = ""
                                        submittedSearch = ""
                                        searchSuggestionsDismissed = false
                                        suggestedIngredientName = null
                                        suggestedAmountForSelection = null
                                        onlineProducts = emptyList()
                                        onlineSearchTerm = null
                                        if (keepBuildingMeal) {
                                            pendingSuggestedIngredient?.takeIf { ingredientName ->
                                                MealIngredientSuggestionEngine.matchesIngredientProduct(ingredientName, product.name)
                                            }?.let { ingredientName ->
                                                completedSuggestedIngredients = completedSuggestedIngredients + ingredientName
                                            }
                                            pendingSuggestedIngredient = null
                                        }
                                    }
                                } catch (error: Exception) {
                                    message = error.message ?: "Wystąpił błąd podczas zapisywania produktu."
                                } finally {
                                    isAddingEntry = false
                                }
                            }
                        }
                    },
                    enabled = !isAddingEntry && nutritionAmount != null && nutritionAmount.isFinite() && nutritionAmount in 0.000001..100000.0,
                    modifier = Modifier.fillMaxWidth()
                ) { Text(if (isAddingEntry) "Dodawanie…" else if (selectedIngredientTemplate != null) "Dodaj składnik do przygotowywanego dania" else "Dodaj porcję do dziennika") }
                        }
                    }
                    },
                    confirmButton = {},
                    dismissButton = {
                        TextButton(onClick = { selectedProduct = null; suggestedAmountForSelection = null; pendingSuggestedIngredient = null }, enabled = !isAddingEntry) { Text("Anuluj") }
                    },
                    containerColor = ForestCard
                )
            }
            message?.let { Text(it, color = Mint, fontSize = 12.sp) }
            OutlinedButton(onClick = { showAddForm = !showAddForm }, modifier = Modifier.fillMaxWidth()) {
                Text(if (showAddForm) "Anuluj dodawanie produktu" else "+ Dodaj własny produkt")
            }
            if (showAddForm) {
                AlertDialog(
                    onDismissRequest = { showAddForm = false },
                    title = { Text("Dodaj własny produkt") },
                    text = {
                        Box(Modifier.fillMaxWidth().heightIn(max = 560.dp).verticalScroll(rememberScrollState())) {
                            AddProductForm(
                                onSave = { product ->
                                    scope.launch {
                                        try {
                                            val saved = withContext(Dispatchers.IO) { database.insertProduct(product) }
                                            if (saved) {
                                                onProductsChanged()
                                                selectedProduct = product
                                                amount = "100"
                                                amountMode = if (product.nutritionBasis == NutritionBasis.MILLILITERS) "ml" else "g"
                                                unitWeight = product.unitWeightGrams?.toString() ?: ""
                                                showAddForm = false
                                                message = "Produkt zapisany i wybrany. Ustaw porcję, a potem naciśnij „Dodaj porcję do dziennika”."
                                            } else message = "Produkt o tej nazwie już istnieje. Wyszukaj go w bazie i wybierz."
                                        } catch (error: Exception) {
                                            message = "Błąd zapisu produktu: ${error.message ?: "błąd bazy"}"
                                        }
                                    }
                                }
                            )
                        }
                    },
                    confirmButton = {},
                    dismissButton = { TextButton(onClick = { showAddForm = false }) { Text("Anuluj") } },
                    containerColor = ForestCard
                )
            }
            editingProduct?.let { product ->
                AlertDialog(
                    onDismissRequest = { editingProduct = null },
                    title = { Text("Edytuj produkt") },
                    text = {
                        Box(Modifier.fillMaxWidth().heightIn(max = 560.dp).verticalScroll(rememberScrollState())) {
                            AddProductForm(
                                initialProduct = product,
                                onSave = { updated ->
                                    if (!isUpdatingEditedProduct) {
                                        scope.launch {
                                            isUpdatingEditedProduct = true
                                            try {
                                                val result = withContext(Dispatchers.IO) {
                                                    val saved = database.updateProduct(updated)
                                                    val rememberedAmount = if (saved) database.getLastUsedAmount(updated.id) else null
                                                    saved to rememberedAmount
                                                }
                                                if (result.first) {
                                                    onProductsChanged()
                                                    editingProduct = null
                                                    if (selectedProduct?.id == updated.id) {
                                                        selectedProduct = updated
                                                        amountMode = if (updated.nutritionBasis == NutritionBasis.MILLILITERS) "ml" else "g"
                                                        amount = result.second?.let(::formatAmount) ?: "100"
                                                    }
                                                    message = "Zaktualizowano produkt. Wpisy w historii zachowują poprzednie wartości."
                                                } else {
                                                    message = "Nie udało się zaktualizować produktu lub nazwa jest już zajęta."
                                                }
                                            } catch (error: Exception) {
                                                message = "Błąd aktualizacji produktu: ${error.message ?: "błąd bazy"}"
                                            } finally {
                                                isUpdatingEditedProduct = false
                                            }
                                        }
                                    }
                                }
                            )
                        }
                    },
                    confirmButton = {},
                    dismissButton = { TextButton(onClick = { editingProduct = null }) { Text("Anuluj edycję") } },
                    containerColor = ForestCard
                )
            }
        }
    }
}

}

@Composable
private fun AddProductForm(initialProduct: FoodProduct? = null, onSave: (FoodProduct) -> Unit) {
    var name by remember(initialProduct?.id) { mutableStateOf(initialProduct?.name ?: "") }
    var calories by remember(initialProduct?.id) { mutableStateOf(initialProduct?.caloriesPer100?.toString() ?: "") }
    var protein by remember(initialProduct?.id) { mutableStateOf(initialProduct?.proteinPer100?.toString() ?: "") }
    var fat by remember(initialProduct?.id) { mutableStateOf(initialProduct?.fatPer100?.toString() ?: "") }
    var carbs by remember(initialProduct?.id) { mutableStateOf(initialProduct?.carbohydratesPer100?.toString() ?: "") }
    var unitWeight by remember(initialProduct?.id) { mutableStateOf(initialProduct?.unitWeightGrams?.toString() ?: "") }
    var barcode by remember(initialProduct?.id) { mutableStateOf(initialProduct?.barcode.orEmpty()) }
    var basis by remember(initialProduct?.id) { mutableStateOf(initialProduct?.nutritionBasis ?: NutritionBasis.GRAMS) }
    var density by remember(initialProduct?.id) { mutableStateOf(initialProduct?.densityGramsPerMl?.toString() ?: "") }
    var error by remember { mutableStateOf<String?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Text(if (initialProduct == null) "NOWY PRODUKT" else "EDYCJA PRODUKTU", color = Mint, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        Text("Wpisz wartości dokładnie z opakowania. Wszystkie dane odżywcze zapisujemy w przeliczeniu na 100 g albo 100 ml.", color = Pale, fontSize = 11.sp)
        OutlinedTextField(
            value = name,
            onValueChange = { name = it.take(180); error = null },
            label = { Text("Nazwa produktu") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        Text("WARTOŚCI ODŻYWCZE", color = Mint, fontWeight = FontWeight.Bold, fontSize = 11.sp)
        NumericField("Kalorie (kcal)", calories) { calories = it; error = null }
        NumericField("Białko (g)", protein) { protein = it; error = null }
        NumericField("Tłuszcze (g)", fat) { fat = it; error = null }
        NumericField("Węglowodany (g)", carbs) { carbs = it; error = null }
        Text("Wartości odżywcze dotyczą:", color = Pale, fontSize = 11.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            OutlinedButton(onClick = { basis = NutritionBasis.GRAMS }) { Text(if (basis == NutritionBasis.GRAMS) "✓ na 100 g" else "na 100 g") }
            OutlinedButton(onClick = { basis = NutritionBasis.MILLILITERS }) { Text(if (basis == NutritionBasis.MILLILITERS) "✓ na 100 ml" else "na 100 ml") }
        }
        NumericField("Masa 1 sztuki (g) · opcjonalnie", unitWeight) { unitWeight = it }
        OutlinedTextField(barcode, { barcode = it.filter(Char::isDigit).take(14) }, label = { Text("Kod kreskowy EAN/UPC · opcjonalnie") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        if (basis == NutritionBasis.MILLILITERS) {
            NumericField("Gęstość (g/ml) · potrzebna do przeliczania sztuk", density) { density = it }
            Text("Nie zakładamy, że każdy płyn waży tyle samo co woda. Wpisz gęstość z wiarygodnego źródła, jeśli chcesz liczyć sztuki lub przeliczać g↔ml.", color = Pale, fontSize = 10.sp)
        }
        Text("Ustaw masę jednej sztuki, jeśli produkt będzie liczony na sztuki (np. jajko, banan).", color = Pale, fontSize = 10.sp)
        error?.let { Text(it, color = Color(0xFFFF8A80), fontSize = 12.sp) }
        Button(onClick = {
            val c = calories.toDoubleOrNullFlexible()
            val p = protein.toDoubleOrNullFlexible()
            val f = fat.toDoubleOrNullFlexible()
            val h = carbs.toDoubleOrNullFlexible()
            val unitMass = unitWeight.toDoubleOrNullFlexible()
            val densityValue = density.toDoubleOrNullFlexible()
            if (name.isBlank() || c == null || p == null || f == null || h == null ||
                c < 0 || p < 0 || f < 0 || h < 0 ||
                (unitWeight.isNotBlank() && (unitMass == null || unitMass !in 0.1..5000.0)) ||
                (barcode.isNotBlank() && FoodBarcodeValidator.normalize(barcode) == null) ||
                (basis == NutritionBasis.MILLILITERS && density.isNotBlank() && (densityValue == null || densityValue !in 0.01..20.0)) ||
                (basis == NutritionBasis.MILLILITERS && unitMass != null && densityValue == null)
            ) error = "Sprawdź wartości, kod EAN i gęstość. Dla sztuk produktu na ml wymagana jest gęstość."
            else onSave(FoodProduct(
                id = initialProduct?.id ?: UUID.randomUUID().toString(),
                name = name.trim(), caloriesPer100 = c, proteinPer100 = p, fatPer100 = f,
                carbohydratesPer100 = h, unitWeightGrams = unitMass,
                barcode = barcode.takeIf { it.isNotBlank() }?.let(FoodBarcodeValidator::normalize), nutritionBasis = basis,
                densityGramsPerMl = densityValue,
                nutrientProfile = initialProduct?.nutrientProfile ?: FoodNutrientProfile()
            ))
        }, modifier = Modifier.fillMaxWidth()) { Text(if (initialProduct == null) "Zapisz produkt" else "Zapisz zmiany") }
    }
}

@Composable
private fun GoalEditor(goals: DailyGoals, onSave: (DailyGoals) -> Unit) {
    var calories by remember(goals) { mutableStateOf(goals.caloriesKcal.toString()) }
    var protein by remember(goals) { mutableStateOf(goals.proteinGrams.toString()) }
    var fat by remember(goals) { mutableStateOf(goals.fatGrams.toString()) }
    var carbs by remember(goals) { mutableStateOf(goals.carbohydratesGrams.toString()) }
    var error by remember { mutableStateOf<String?>(null) }
    Card(colors = CardDefaults.cardColors(containerColor = ForestCard), shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Text("Twoje dzienne limity", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Text("Ustaw własne wartości. Zmiana celu nie zmienia zapisanych posiłków ani historii.", color = Pale, fontSize = 11.sp)
            Text("ENERGIA", color = Mint, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            NumericField("Kalorie (kcal)", calories) { calories = it; error = null }
            Text("MAKROSKŁADNIKI", color = Mint, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            NumericField("Białko (g)", protein) { protein = it; error = null }
            NumericField("Tłuszcze (g)", fat) { fat = it; error = null }
            NumericField("Węglowodany (g)", carbs) { carbs = it; error = null }
            error?.let { Text(it, color = Color(0xFFFF8A80), fontSize = 12.sp) }
            Button(onClick = {
                val c = calories.toIntOrNull()
                val p = protein.toDoubleOrNullFlexible()
                val f = fat.toDoubleOrNullFlexible()
                val h = carbs.toDoubleOrNullFlexible()
                if (c == null || p == null || f == null || h == null || c <= 0 || p <= 0 || f <= 0 || h <= 0)
                    error = "Wpisz poprawne wartości większe od zera."
                else onSave(DailyGoals(c, p, f, h))
            }, modifier = Modifier.fillMaxWidth()) { Text("Zapisz cele") }
        }
    }
}

@Composable
private fun NumericField(label: String, value: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = { raw ->
            val filtered = raw.filter { it.isDigit() || it == '.' || it == ',' }.take(12)
            val separatorIndex = filtered.indexOfFirst { it == '.' || it == ',' }
            val normalized = if (separatorIndex < 0) filtered else {
                filtered.substring(0, separatorIndex + 1) +
                    filtered.substring(separatorIndex + 1).filterNot { it == '.' || it == ',' }
            }
            onChange(normalized)
        },
        label = { Text(label) },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
    )
}

private fun String.toDoubleOrNullFlexible(): Double? = replace(',', '.').toDoubleOrNull()

private fun normalizeDecimalInput(raw: String): String {
    val filtered = raw.filter { it.isDigit() || it == '.' || it == ',' }.take(12)
    val separatorIndex = filtered.indexOfFirst { it == '.' || it == ',' }
    return if (separatorIndex < 0) filtered else filtered.substring(0, separatorIndex + 1) +
        filtered.substring(separatorIndex + 1).filterNot { it == '.' || it == ',' }
}
private fun remainingPercent(consumed: Double, target: Double): Int =
    if (target <= 0) 0 else (((target - consumed).coerceAtLeast(0.0) / target) * 100).toInt()
private fun formatAmount(value: Double): String = String.format(java.util.Locale("pl", "PL"), "%.1f", value)


private fun buildJournalCsvRows(entries: List<Pair<String, FoodEntry>>): String {
    fun cell(value: String): String = "\"" + value.replace("\"", "\"\"") + "\""
    val header = listOf("Data", "Posiłek", "Produkt", "Ilość_g_ml", "Kalorie_kcal", "Białko_g", "Tłuszcze_g", "Węglowodany_g")
    val rows = entries.map { (date, entry) ->
        listOf(date, entry.meal.label, entry.product.name, entry.amountGrams.toString(),
            entry.caloriesKcal.toString(), entry.proteinGrams.toString(),
            entry.fatGrams.toString(), entry.carbohydratesGrams.toString())
    }
    return "\uFEFF" + (listOf(header) + rows).joinToString("\r\n") { row -> row.joinToString(";") { cell(it) } }
}
