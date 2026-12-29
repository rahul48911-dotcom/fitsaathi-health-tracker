package com.fitsaathi.health.ui

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.os.Build
import android.provider.MediaStore
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.health.connect.client.PermissionController
import com.fitsaathi.health.data.GeminiVisionService
import com.fitsaathi.health.data.HealthConnectManager
import com.fitsaathi.health.data.LocalDatabase
import com.fitsaathi.health.data.NutritionEngine
import com.fitsaathi.health.model.*
import com.fitsaathi.health.ui.theme.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

private enum class AppTab(val label: String) {
    HOME("Dashboard"),
    LOG("Food Log"),
    PROGRESS("Progress"),
    PROFILE("Profile")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FitSaathiApp(db: LocalDatabase, healthConnect: HealthConnectManager) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val today = remember { LocalDate.now().toString() }

    var activeTab by remember { mutableStateOf(AppTab.HOME) }
    var profile by remember { mutableStateOf(db.getProfile()) }
    var meals by remember { mutableStateOf(db.getMealsForDate(today)) }
    var activity by remember { mutableStateOf(db.getActivity(today)) }
    var weights by remember { mutableStateOf(db.getWeights()) }
    var selectedMealType by remember { mutableStateOf(MealType.NASHTA) }
    var showStepDialog by remember { mutableStateOf(false) }

    val targets = remember(profile) { NutritionEngine.calculateTargets(profile) }
    val eatenCal = meals.sumOf { it.calories }
    val eatenProtein = meals.sumOf { it.protein }
    val eatenCarbs = meals.sumOf { it.carbs }
    val eatenFat = meals.sumOf { it.fat }
    val effectiveTarget = targets.calorieTarget + if (profile.includeWatchCalories) activity.activeCalories else 0

    fun toast(msg: String) = Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()

    fun addParsedFoods(items: List<ParsedFood>, source: String) {
        items.forEach { item ->
            db.insertMeal(
                MealLog(
                    id = UUID.randomUUID().toString(),
                    date = today,
                    mealType = selectedMealType,
                    name = item.name,
                    portion = item.portion,
                    calories = item.calories,
                    protein = item.protein,
                    carbs = item.carbs,
                    fat = item.fat,
                    dietTag = item.dietTag,
                    source = source
                )
            )
        }
        meals = db.getMealsForDate(today)
        toast("${items.size} item ${selectedMealType.label} me add ho gaye!")
    }

    // Health Connect Permission Launcher
    val hcPermissionLauncher = rememberLauncherForActivityResult(
        contract = PermissionController.createRequestPermissionResultContract()
    ) { granted ->
        if (granted.containsAll(healthConnect.requiredPermissions)) {
            scope.launch {
                val synced = healthConnect.readTodayActivity(activity.waterMl)
                if (synced != null) {
                    db.saveActivity(synced)
                    activity = synced
                    toast("Samsung Health synced: ${synced.steps} steps!")
                }
            }
        } else {
            toast("Health Connect permission nahi mili — manual entry use karein")
        }
    }

    fun triggerWatchSync() {
        if (!healthConnect.isAvailable()) {
            toast("Health Connect app install/enable nahi hai. Manual update ya Samsung Health settings check karein.")
            return
        }
        scope.launch {
            if (healthConnect.hasPermissions()) {
                val synced = healthConnect.readTodayActivity(activity.waterMl)
                if (synced != null) {
                    db.saveActivity(synced)
                    activity = synced
                    toast("Watch Synced: ${synced.steps} steps!")
                } else {
                    toast("Aaj ka Watch data abhi nahi mila")
                }
            } else {
                hcPermissionLauncher.launch(healthConnect.requiredPermissions)
            }
        }
    }

    Scaffold(
        containerColor = BgDark,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = BgDark),
                title = {
                    Column {
                        Text("FitSaathi", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = TextPrimary)
                        val dietStr = if (profile.dietType == DietType.EGGETARIAN) "Eggetarian" else profile.dietType.label
                        Text(
                            "${profile.age} yrs · ${profile.heightFt}'${profile.heightIn}\" · ${profile.currentWeightKg} kg → ${profile.targetWeightKg} kg ($dietStr)",
                            fontSize = 11.sp,
                            color = TextMuted
                        )
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar(containerColor = SurfaceDark) {
                AppTab.values().forEach { tab ->
                    val icon = when (tab) {
                        AppTab.HOME -> Icons.Default.Home
                        AppTab.LOG -> Icons.Default.Restaurant
                        AppTab.PROGRESS -> Icons.Default.ShowChart
                        AppTab.PROFILE -> Icons.Default.Person
                    }
                    NavigationBarItem(
                        selected = activeTab == tab,
                        onClick = { activeTab = tab },
                        icon = { Icon(icon, contentDescription = tab.label) },
                        label = { Text(tab.label, fontSize = 11.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = TealPrimary,
                            selectedTextColor = TealPrimary,
                            indicatorColor = TealPrimary.copy(alpha = 0.16f),
                            unselectedIconColor = TextMuted,
                            unselectedTextColor = TextMuted
                        )
                    )
                }
            }
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when (activeTab) {
                AppTab.HOME -> DashboardTab(
                    targets = targets,
                    effectiveTarget = effectiveTarget,
                    eatenCal = eatenCal,
                    eatenProtein = eatenProtein,
                    eatenCarbs = eatenCarbs,
                    eatenFat = eatenFat,
                    activity = activity,
                    stepGoal = profile.stepGoal,
                    meals = meals,
                    onSyncWatch = { triggerWatchSync() },
                    onManualStep = { showStepDialog = true },
                    onAddWater = {
                        val updated = activity.copy(waterMl = activity.waterMl + 250)
                        db.saveActivity(updated)
                        activity = updated
                        toast("+250ml paani logged!")
                    },
                    onGoToLog = { activeTab = AppTab.LOG },
                    onDeleteMeal = { id ->
                        db.deleteMeal(id)
                        meals = db.getMealsForDate(today)
                        toast("Meal hata diya gaya")
                    }
                )
                AppTab.LOG -> FoodLogTab(
                    selectedMealType = selectedMealType,
                    onMealTypeChange = { selectedMealType = it },
                    geminiApiKey = profile.geminiApiKey,
                    onAddFoods = { list, src -> addParsedFoods(list, src) },
                    onToast = { toast(it) }
                )
                AppTab.PROGRESS -> ProgressTab(
                    profile = profile,
                    targets = targets,
                    weights = weights,
                    onLogWeight = { newKg ->
                        db.saveWeight(WeightEntry(today, newKg))
                        val up = profile.copy(currentWeightKg = newKg)
                        db.saveProfile(up)
                        profile = up
                        weights = db.getWeights()
                        toast("Weight saved: $newKg kg")
                    }
                )
                AppTab.PROFILE -> ProfileTab(
                    profile = profile,
                    onSave = { updated ->
                        db.saveProfile(updated)
                        profile = updated
                        toast("Profile & Daily Targets update ho gaye!")
                    },
                    onSyncWatch = { triggerWatchSync() }
                )
            }
        }
    }

    if (showStepDialog) {
        var stepInput by remember { mutableStateOf(activity.steps.toString()) }
        AlertDialog(
            onDismissRequest = { showStepDialog = false },
            containerColor = SurfaceDark,
            title = { Text("Watch Steps Update Karo", color = TextPrimary) },
            text = {
                OutlinedTextField(
                    value = stepInput,
                    onValueChange = { stepInput = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Aaj ke Steps") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val steps = stepInput.toLongOrNull() ?: activity.steps
                    val updated = activity.copy(
                        steps = steps,
                        activeCalories = (steps * 0.045).roundToInt(),
                        distanceKm = ((steps * 0.00078) * 100.0).roundToInt() / 100.0,
                        source = "Manual Entry"
                    )
                    db.saveActivity(updated)
                    activity = updated
                    showStepDialog = false
                }) { Text("Save", color = TealPrimary) }
            },
            dismissButton = {
                TextButton(onClick = { showStepDialog = false }) { Text("Cancel", color = TextMuted) }
            }
        )
    }
}

@Composable
private fun CardBox(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(SurfaceDark)
            .border(1.dp, BorderDark, RoundedCornerShape(18.dp))
            .padding(16.dp),
        content = content
    )
}

@Composable
private fun Badge(text: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.16f))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(text, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = color)
    }
}

@Composable
private fun DashboardTab(
    targets: CalculatedTargets,
    effectiveTarget: Int,
    eatenCal: Int,
    eatenProtein: Double,
    eatenCarbs: Double,
    eatenFat: Double,
    activity: DailyActivity,
    stepGoal: Int,
    meals: List<MealLog>,
    onSyncWatch: () -> Unit,
    onManualStep: () -> Unit,
    onAddWater: () -> Unit,
    onGoToLog: () -> Unit,
    onDeleteMeal: (String) -> Unit
) {
    val remaining = effectiveTarget - eatenCal
    val calProgress = (eatenCal.toFloat() / effectiveTarget.coerceAtLeast(1)).coerceIn(0f, 1f)

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(vertical = 12.dp)
    ) {
        // Calorie & Macro Hero Card
        item {
            CardBox {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Aaj ka Calorie & Protein", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = TextPrimary)
                    Badge(
                        if (targets.dailyDeficit > 0) "-${targets.dailyDeficit} kcal" else "Maintain",
                        TealPrimary
                    )
                }
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(modifier = Modifier.size(128.dp), contentAlignment = Alignment.Center) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val stroke = 12.dp.toPx()
                            drawArc(
                                color = SurfaceVariantDark,
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(stroke, cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = if (remaining < 0) DangerRed else TealPrimary,
                                startAngle = -90f,
                                sweepAngle = 360f * calProgress,
                                useCenter = false,
                                style = Stroke(stroke, cap = StrokeCap.Round)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(abs(remaining).toString(), fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = TextPrimary)
                            Text(if (remaining >= 0) "kcal baaki" else "kcal zyada!", fontSize = 11.sp, color = TextMuted)
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        MacroBar("Protein", eatenProtein, targets.proteinTargetG.toDouble(), ProteinBlue)
                        MacroBar("Carbs", eatenCarbs, targets.carbTargetG.toDouble(), CarbsViolet)
                        MacroBar("Fat", eatenFat, targets.fatTargetG.toDouble(), FatOrange)
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KpiBox("Maintenance", "${targets.maintenanceCalories}", Modifier.weight(1f))
                    KpiBox("Daily Target", "$effectiveTarget", Modifier.weight(1f))
                    KpiBox("Aaj Khaya", "$eatenCal", Modifier.weight(1f))
                }
            }
        }

        // Samsung Health Watch Card
        item {
            CardBox {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Samsung Health Watch", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = TextPrimary)
                    Badge(activity.source, AmberAccent)
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text("${activity.steps}", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = TextPrimary)
                        Spacer(Modifier.width(6.dp))
                        Text("/ $stepGoal steps", fontSize = 13.sp, color = TextMuted, modifier = Modifier.padding(bottom = 4.dp))
                    }
                    val pct = min(100, ((activity.steps.toFloat() / stepGoal.coerceAtLeast(1)) * 100).roundToInt())
                    Badge("$pct%", TealPrimary)
                }
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { (activity.steps.toFloat() / stepGoal.coerceAtLeast(1)).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(9.dp).clip(RoundedCornerShape(99.dp)),
                    color = AmberAccent,
                    trackColor = SurfaceVariantDark
                )
                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KpiBox("Active kcal", "${activity.activeCalories}", Modifier.weight(1f))
                    KpiBox("Distance", "${activity.distanceKm} km", Modifier.weight(1f))
                    KpiBox("Paani", "${"%.2f".format(activity.waterMl / 1000.0)} L", Modifier.weight(1f))
                }
                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onSyncWatch,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
                    ) { Text("Sync Watch", fontSize = 12.sp) }
                    OutlinedButton(onClick = onManualStep, modifier = Modifier.weight(1f)) {
                        Text("Edit Steps", fontSize = 12.sp, color = TextPrimary)
                    }
                    OutlinedButton(onClick = onAddWater) {
                        Text("+250ml", fontSize = 12.sp, color = ProteinBlue)
                    }
                }
            }
        }

        // Quick Log CTA
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onGoToLog, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = SurfaceVariantDark)) {
                    Icon(Icons.Default.CameraAlt, null, tint = AmberAccent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Photo", color = TextPrimary, fontSize = 13.sp)
                }
                Button(onClick = onGoToLog, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = SurfaceVariantDark)) {
                    Icon(Icons.Default.Mic, null, tint = TealPrimary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Voice", color = TextPrimary, fontSize = 13.sp)
                }
                Button(onClick = onGoToLog, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = SurfaceVariantDark)) {
                    Icon(Icons.Default.Add, null, tint = SuccessGreen, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Search", color = TextPrimary, fontSize = 13.sp)
                }
            }
        }

        // Today's Meals Header
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Aaj ke Meals", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextPrimary)
                Text("${meals.size} items", fontSize = 12.sp, color = TextMuted)
            }
        }

        if (meals.isEmpty()) {
            item {
                CardBox {
                    Text("Abhi tak koi meal log nahi hua. Photo, Voice ya Search se pehla meal jodo!", color = TextMuted, fontSize = 13.sp)
                }
            }
        } else {
            items(meals, key = { it.id }) { meal ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(SurfaceDark)
                        .border(1.dp, BorderDark, RoundedCornerShape(14.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                meal.name,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                color = TextPrimary,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            val tagCol = when (meal.dietTag) {
                                DietTag.EGG -> AmberAccent
                                DietTag.NON_VEG -> DangerRed
                                DietTag.VEG -> SuccessGreen
                            }
                            Badge(meal.dietTag.badge, tagCol)
                        }
                        Text("${meal.mealType.label} · ${meal.portion} · via ${meal.source}", fontSize = 11.sp, color = TextMuted)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(horizontalAlignment = Alignment.End) {
                            Text("${meal.calories} kcal", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = TextPrimary)
                            Text("${meal.protein}g P", fontSize = 11.sp, color = ProteinBlue, fontWeight = FontWeight.Bold)
                        }
                        IconButton(onClick = { onDeleteMeal(meal.id) }) {
                            Icon(Icons.Default.Close, contentDescription = "Delete", tint = TextMuted, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MacroBar(label: String, current: Double, goal: Double, color: Color) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
            Text("${"%.0f".format(current)} / ${"%.0f".format(goal)} g", fontSize = 12.sp, color = TextMuted)
        }
        Spacer(Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { (current / goal.coerceAtLeast(1.0)).toFloat().coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(99.dp)),
            color = color,
            trackColor = SurfaceVariantDark
        )
    }
}

@Composable
private fun KpiBox(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(SurfaceVariantDark)
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = TextPrimary)
        Text(label, fontSize = 10.sp, color = TextMuted)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FoodLogTab(
    selectedMealType: MealType,
    onMealTypeChange: (MealType) -> Unit,
    geminiApiKey: String,
    onAddFoods: (List<ParsedFood>, String) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var voiceText by remember { mutableStateOf("") }
    var voiceResults by remember { mutableStateOf<List<ParsedFood>>(emptyList()) }
    var capturedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var photoResults by remember { mutableStateOf<List<ParsedFood>>(emptyList()) }
    var analyzingPhoto by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var dietFilter by remember { mutableStateOf("default") }

    // Android Speech Recognizer launcher (hi-IN Hinglish)
    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                voiceText = spoken
                voiceResults = NutritionEngine.parseVoiceCommand(spoken)
                if (voiceResults.isEmpty()) onToast("Parse nahi ho paya — try: 2 boiled egg aur 1 plate poha")
            }
        }
    }

    // Camera capture preview
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bmp ->
        if (bmp != null) capturedBitmap = bmp
    }

    // Gallery photo picker
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val bmp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val src = ImageDecoder.createSource(context.contentResolver, uri)
                    ImageDecoder.decodeBitmap(src) { decoder, _, _ ->
                        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    }
                } else {
                    @Suppress("DEPRECATION")
                    MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                }
                capturedBitmap = bmp
            }.onFailure { onToast("Photo load nahi ho payi") }
        }
    }

    val filteredFoods = remember(searchQuery, dietFilter) {
        NutritionEngine.foods.filter { f ->
            val dietOk = when (dietFilter) {
                "default" -> f.dietTag != DietTag.NON_VEG
                "veg" -> f.dietTag == DietTag.VEG
                "egg" -> f.dietTag == DietTag.EGG
                "nonveg" -> f.dietTag == DietTag.NON_VEG
                else -> true
            }
            val q = searchQuery.trim().lowercase()
            val queryOk = q.isEmpty() || f.name.lowercase().contains(q) || f.aliases.any { it.lowercase().contains(q) }
            dietOk && queryOk
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(vertical = 12.dp)
    ) {
        // Meal Type chips
        item {
            CardBox {
                Text("Meal Type Chuno", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = TextPrimary)
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MealType.values().forEach { mt ->
                        FilterChip(
                            selected = selectedMealType == mt,
                            onClick = { onMealTypeChange(mt) },
                            label = { Text(mt.label) }
                        )
                    }
                }
            }
        }

        // Hinglish Voice Logger
        item {
            CardBox {
                Text("Voice Command se Log (Hinglish)", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = TextPrimary)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
                                putExtra(RecognizerIntent.EXTRA_PROMPT, "Bolo: 2 boiled egg aur 1 plate poha")
                            }
                            runCatching { speechLauncher.launch(intent) }
                                .onFailure { onToast("Mic recognizer available nahi hai — type karo") }
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
                    ) {
                        Icon(Icons.Default.Mic, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Bolna Shuru")
                    }
                    OutlinedButton(onClick = { voiceResults = NutritionEngine.parseVoiceCommand(voiceText) }) {
                        Text("Calculate", color = TextPrimary)
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = voiceText,
                    onValueChange = { voiceText = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("2 roti aur 1 katori dal tadka", fontSize = 13.sp) },
                    singleLine = true
                )
                if (voiceResults.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    DetectedList(voiceResults) {
                        onAddFoods(voiceResults, "voice")
                        voiceResults = emptyList()
                        voiceText = ""
                    }
                }
            }
        }

        // Photo Analyzer
        item {
            CardBox {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Photo se Calorie Check", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = TextPrimary)
                    Badge(if (geminiApiKey.isNotBlank()) "Gemini AI" else "Presets", AmberAccent)
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { runCatching { cameraLauncher.launch(null) }.onFailure { onToast("Camera error") } },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = SurfaceVariantDark)
                    ) { Text("Camera", color = TextPrimary, fontSize = 12.sp) }
                    Button(
                        onClick = { galleryLauncher.launch("image/*") },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = SurfaceVariantDark)
                    ) { Text("Gallery", color = TextPrimary, fontSize = 12.sp) }
                    Button(
                        onClick = {
                            val bmp = capturedBitmap ?: return@Button
                            if (geminiApiKey.isBlank()) {
                                photoResults = NutritionEngine.samplePhotoPresets.first().second
                                onToast("Offline demo preset dikhaya — real AI ke liye Profile me Gemini Key daalo")
                                return@Button
                            }
                            analyzingPhoto = true
                            scope.launch {
                                GeminiVisionService.analyzeMealPhoto(bmp, geminiApiKey)
                                    .onSuccess { photoResults = it }
                                    .onFailure { onToast("AI Error: ${it.message}") }
                                analyzingPhoto = false
                            }
                        },
                        enabled = capturedBitmap != null && !analyzingPhoto,
                        colors = ButtonDefaults.buttonColors(containerColor = AmberAccent)
                    ) { Text(if (analyzingPhoto) "..." else "Analyze", color = Color.Black, fontSize = 12.sp) }
                }
                capturedBitmap?.let { bmp ->
                    Spacer(Modifier.height(10.dp))
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Captured meal",
                        modifier = Modifier.fillMaxWidth().height(160.dp).clip(RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.Crop
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    NutritionEngine.samplePhotoPresets.forEach { (label, items) ->
                        AssistChip(onClick = { photoResults = items }, label = { Text(label, fontSize = 11.sp) })
                    }
                }
                if (photoResults.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    DetectedList(photoResults) {
                        onAddFoods(photoResults, "photo")
                        photoResults = emptyList()
                    }
                }
            }
        }

        // Food Search Header
        item {
            CardBox {
                Text("Indian Food DB (Eggetarian First)", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = TextPrimary)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Search: anda, paneer, soya, dal, roti...") },
                    singleLine = true
                )
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("default" to "Veg + Egg", "veg" to "Sirf Veg", "egg" to "Egg", "nonveg" to "Occasional", "all" to "All")
                        .forEach { (key, lbl) ->
                            FilterChip(selected = dietFilter == key, onClick = { dietFilter = key }, label = { Text(lbl, fontSize = 11.sp) })
                        }
                }
            }
        }

        items(filteredFoods, key = { it.id }) { food ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(SurfaceDark)
                    .border(1.dp, BorderDark, RoundedCornerShape(14.dp))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(food.name, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = TextPrimary)
                    Text("${food.calories} kcal · ${food.protein}g P · per ${food.unit}", fontSize = 12.sp, color = TextMuted)
                }
                Button(
                    onClick = {
                        onAddFoods(
                            listOf(ParsedFood(food.name, "1 ${food.unit}", food.calories, food.protein, food.carbs, food.fat, food.dietTag)),
                            "search"
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) { Text("+1", fontSize = 12.sp) }
            }
        }
    }
}

@Composable
private fun DetectedList(items: List<ParsedFood>, onAddAll: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(SurfaceVariantDark)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Total: ${items.sumOf { it.calories }} kcal · ${"%.1f".format(items.sumOf { it.protein })}g P",
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = TealPrimary
            )
            Button(onClick = onAddAll, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)) {
                Text("Sab Add Karo", fontSize = 12.sp)
            }
        }
        items.forEach {
            Text("• ${it.name} (${it.portion}) — ${it.calories} kcal, ${it.protein}g P", fontSize = 12.sp, color = TextPrimary)
        }
    }
}

@Composable
private fun ProgressTab(
    profile: UserProfile,
    targets: CalculatedTargets,
    weights: List<WeightEntry>,
    onLogWeight: (Double) -> Unit
) {
    var weightInput by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(vertical = 12.dp)
    ) {
        item {
            CardBox {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Weight Journey (92 → 85 kg)", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = TextPrimary)
                    Badge(if (targets.weeksToGoal > 0) "~${targets.weeksToGoal} wks" else "Reached!", SuccessGreen)
                }
                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KpiBox("Current", "${profile.currentWeightKg} kg", Modifier.weight(1f))
                    KpiBox("Target", "${profile.targetWeightKg} kg", Modifier.weight(1f))
                    KpiBox("BMI", "${targets.currentBmi} → ${targets.targetBmi}", Modifier.weight(1f))
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = weightInput,
                        onValueChange = { weightInput = it },
                        modifier = Modifier.weight(1f),
                        label = { Text("Aaj ka weight (kg)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    Button(
                        onClick = {
                            val v = weightInput.toDoubleOrNull()
                            if (v != null && v in 30.0..250.0) {
                                onLogWeight(v)
                                weightInput = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
                    ) { Text("Log") }
                }
                Spacer(Modifier.height(16.dp))
                WeightTrendChart(weights = weights, targetKg = profile.targetWeightKg)
            }
        }
        item {
            CardBox {
                Text("Maintenance & Macros Breakdown", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = TextPrimary)
                Spacer(Modifier.height(8.dp))
                Text("BMR (Rest calories): ${targets.bmr} kcal/day", fontSize = 13.sp, color = TextMuted)
                Text("Maintenance (TDEE): ${targets.maintenanceCalories} kcal/day", fontSize = 13.sp, color = TextPrimary)
                Text("Weight-Loss Target: ${targets.calorieTarget} kcal/day (-${targets.dailyDeficit} kcal)", fontSize = 13.sp, color = TealPrimary, fontWeight = FontWeight.Bold)
                Text("Protein Target: ${targets.proteinTargetG} g/day (Muscle Retention)", fontSize = 13.sp, color = ProteinBlue)
                Text("Water Goal: ${"%.1f".format(targets.waterGoalMl / 1000.0)} L/day", fontSize = 13.sp, color = TextMuted)
            }
        }
    }
}

@Composable
private fun WeightTrendChart(weights: List<WeightEntry>, targetKg: Double) {
    if (weights.isEmpty()) return
    Canvas(modifier = Modifier.fillMaxWidth().height(180.dp)) {
        val pad = 28.dp.toPx()
        val cw = size.width - pad * 2
        val ch = size.height - pad * 2
        val allVals = weights.map { it.kg } + targetKg
        val minV = (allVals.minOrNull() ?: 80.0) - 1.0
        val maxV = (allVals.maxOrNull() ?: 95.0) + 1.0
        val span = (maxV - minV).coerceAtLeast(1.0)
        fun yOf(v: Double): Float = (pad + ch - ((v - minV) / span) * ch).toFloat()

        // Target dashed line
        drawLine(
            color = AmberAccent,
            start = Offset(pad, yOf(targetKg)),
            end = Offset(size.width - pad, yOf(targetKg)),
            strokeWidth = 3f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
        )

        val path = Path()
        weights.forEachIndexed { i, w ->
            val x = if (weights.size == 1) pad + cw / 2f else pad + (cw / (weights.size - 1)) * i
            val y = yOf(w.kg)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            drawCircle(color = TealPrimary, radius = 9f, center = Offset(x, y))
        }
        drawPath(path = path, color = TealPrimary, style = Stroke(width = 6f, cap = StrokeCap.Round))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProfileTab(
    profile: UserProfile,
    onSave: (UserProfile) -> Unit,
    onSyncWatch: () -> Unit
) {
    var age by remember(profile) { mutableStateOf(profile.age.toString()) }
    var heightFt by remember(profile) { mutableStateOf(profile.heightFt.toString()) }
    var heightIn by remember(profile) { mutableStateOf(profile.heightIn.toString()) }
    var currentWt by remember(profile) { mutableStateOf(profile.currentWeightKg.toString()) }
    var targetWt by remember(profile) { mutableStateOf(profile.targetWeightKg.toString()) }
    var weeklyLoss by remember(profile) { mutableStateOf(profile.weeklyLossKg) }
    var proteinRatio by remember(profile) { mutableStateOf(profile.proteinPerKgTarget) }
    var stepGoal by remember(profile) { mutableStateOf(profile.stepGoal.toString()) }
    var includeWatchCal by remember(profile) { mutableStateOf(profile.includeWatchCalories) }
    var geminiKey by remember(profile) { mutableStateOf(profile.geminiApiKey) }
    var activityLevel by remember(profile) { mutableStateOf(profile.activityLevel) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(vertical = 12.dp)
    ) {
        item {
            CardBox {
                Text("Apna Profile & Targets", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextPrimary)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(age, { age = it }, Modifier.weight(1f), label = { Text("Age") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    OutlinedTextField(heightFt, { heightFt = it }, Modifier.weight(1f), label = { Text("Ft") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    OutlinedTextField(heightIn, { heightIn = it }, Modifier.weight(1f), label = { Text("In") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(currentWt, { currentWt = it }, Modifier.weight(1f), label = { Text("Current (kg)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                    OutlinedTextField(targetWt, { targetWt = it }, Modifier.weight(1f), label = { Text("Target (kg)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                    OutlinedTextField(stepGoal, { stepGoal = it }, Modifier.weight(1f), label = { Text("Steps Goal") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                }
                Spacer(Modifier.height(10.dp))
                Text("Activity Level", fontSize = 12.sp, color = TextMuted)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ActivityLevel.values().forEach { lvl ->
                        FilterChip(selected = activityLevel == lvl, onClick = { activityLevel = lvl }, label = { Text(lvl.name, fontSize = 11.sp) })
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text("Weekly Weight Loss Pace (kg/week)", fontSize = 12.sp, color = TextMuted)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0.25, 0.5, 0.75, 0.0).forEach { pace ->
                        FilterChip(selected = weeklyLoss == pace, onClick = { weeklyLoss = pace }, label = { Text("$pace", fontSize = 11.sp) })
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text("Protein Ratio (g/kg target weight)", fontSize = 12.sp, color = TextMuted)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(1.2, 1.4, 1.6, 1.8).forEach { r ->
                        FilterChip(selected = proteinRatio == r, onClick = { proteinRatio = r }, label = { Text("${r}g", fontSize = 11.sp) })
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { includeWatchCal = !includeWatchCal }) {
                    Checkbox(checked = includeWatchCal, onCheckedChange = { includeWatchCal = it })
                    Text("Watch active kcal target me jodo", fontSize = 13.sp, color = TextPrimary)
                }
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = geminiKey,
                    onValueChange = { geminiKey = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Optional: Gemini API Key (Photo AI)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        onSave(
                            profile.copy(
                                age = age.toIntOrNull() ?: profile.age,
                                heightFt = heightFt.toIntOrNull() ?: profile.heightFt,
                                heightIn = heightIn.toDoubleOrNull() ?: profile.heightIn,
                                currentWeightKg = currentWt.toDoubleOrNull() ?: profile.currentWeightKg,
                                targetWeightKg = targetWt.toDoubleOrNull() ?: profile.targetWeightKg,
                                stepGoal = stepGoal.toIntOrNull() ?: profile.stepGoal,
                                activityLevel = activityLevel,
                                weeklyLossKg = weeklyLoss,
                                proteinPerKgTarget = proteinRatio,
                                includeWatchCalories = includeWatchCal,
                                geminiApiKey = geminiKey.trim()
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
                ) { Text("Save & Recalculate Targets") }
            }
        }

        item {
            CardBox {
                Text("Samsung Health Connect Setup", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = TextPrimary)
                Spacer(Modifier.height(6.dp))
                Text(
                    "1. Phone me Samsung Health → Settings → Health Connect ON karo.\n" +
                    "2. FitSaathi ko Steps, Active Calories & Distance READ permission do.\n" +
                    "3. Neeche Sync Watch dabao — Galaxy Watch steps automatically aa jayenge!",
                    fontSize = 12.sp,
                    color = TextMuted
                )
                Spacer(Modifier.height(10.dp))
                Button(onClick = onSyncWatch, colors = ButtonDefaults.buttonColors(containerColor = AmberAccent)) {
                    Text("Connect & Sync Samsung Health", color = Color.Black)
                }
            }
        }
    }
}
