package com.example.cakecalculator

import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.cakecalculator.ui.theme.*
import java.io.File
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import java.util.UUID

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            CakeCalculatorTheme {
                MainApp()
            }
        }
    }
}

fun formatMoney(value: Double): String {
    val symbols = DecimalFormatSymbols(Locale("ru", "RU")).apply {
        groupingSeparator = ' '
        decimalSeparator = ','
    }
    val df = if (value % 1.0 == 0.0) {
        DecimalFormat("#,##0", symbols)
    } else {
        DecimalFormat("#,##0.##", symbols)
    }
    return "${df.format(value)} ₽"
}

fun formatNumber(value: Double): String {
    val df = DecimalFormat("0.###", DecimalFormatSymbols(Locale.US))
    return df.format(value)
}

@Composable
fun MainApp() {
    val context = LocalContext.current
    val storage = remember { RecipeStorage(context) }

    var selectedTab by remember { mutableIntStateOf(0) }
    var savedRecipes by remember { mutableStateOf(storage.getRecipes()) }

    var editingRecipeId by remember { mutableStateOf<String?>(null) }
    var cakeName by remember { mutableStateOf("") }
    var cakeWeightText by remember { mutableStateOf("1500") }
    var ingredients by remember { mutableStateOf<List<Ingredient>>(emptyList()) }
    var markupText by remember { mutableStateOf("30") }
    var showMarkupInput by remember { mutableStateOf(false) }

    var showIngredientDialog by remember { mutableStateOf(false) }
    var ingredientToEdit by remember { mutableStateOf<Ingredient?>(null) }

    val baseCost = ingredients.sumOf { it.totalCost }
    val markupPercent = markupText.replace(",", ".").toDoubleOrNull() ?: 0.0
    val salePrice = baseCost * (1.0 + markupPercent / 100.0)
    val profit = salePrice - baseCost
    val weightGrams = cakeWeightText.replace(",", ".").toDoubleOrNull() ?: 0.0
    val pricePerKg = if (weightGrams > 0 && salePrice > 0) (salePrice / weightGrams) * 1000.0 else null

    Scaffold(
        containerColor = BgDark,
        bottomBar = {
            BottomNavBar(
                selectedTab = selectedTab,
                onSelectTab = { selectedTab = it }
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            if (selectedTab == 0) {
                CalculatorScreen(
                    cakeName = cakeName,
                    onCakeNameChange = { cakeName = it },
                    cakeWeightText = cakeWeightText,
                    onCakeWeightChange = { cakeWeightText = it },
                    ingredients = ingredients,
                    onAddIngredientClick = {
                        ingredientToEdit = null
                        showIngredientDialog = true
                    },
                    onEditIngredientClick = {
                        ingredientToEdit = it
                        showIngredientDialog = true
                    },
                    onDeleteIngredientClick = { item ->
                        ingredients = ingredients.filterNot { it.id == item.id }
                    },
                    baseCost = baseCost,
                    markupText = markupText,
                    onMarkupChange = { markupText = it },
                    showMarkupInput = showMarkupInput,
                    onToggleMarkupInput = { showMarkupInput = !showMarkupInput },
                    salePrice = salePrice,
                    profit = profit,
                    pricePerKg = pricePerKg,
                    isEditingExisting = editingRecipeId != null,
                    onSaveRecipe = {
                        val title = cakeName.trim().ifEmpty { "Торт без названия" }
                        if (ingredients.isEmpty()) {
                            Toast.makeText(context, "Добавьте хотя бы один ингредиент", Toast.LENGTH_SHORT).show()
                            return@CalculatorScreen
                        }
                        val existing = savedRecipes.find { it.id == editingRecipeId }
                        val recipe = SavedRecipe(
                            id = editingRecipeId ?: UUID.randomUUID().toString(),
                            title = title,
                            weightGrams = weightGrams,
                            ingredients = ingredients,
                            markupPercent = markupPercent,
                            imageUri = existing?.imageUri
                        )
                        val updatedList = if (editingRecipeId != null) {
                            savedRecipes.map { if (it.id == editingRecipeId) recipe else it }
                        } else {
                            listOf(recipe) + savedRecipes
                        }
                        savedRecipes = updatedList
                        storage.saveRecipes(updatedList)
                        editingRecipeId = null
                        Toast.makeText(context, "Рецепт сохранён", Toast.LENGTH_SHORT).show()
                        selectedTab = 1
                    },
                    onClear = {
                        editingRecipeId = null
                        cakeName = ""
                        cakeWeightText = "1500"
                        ingredients = emptyList()
                        markupText = "30"
                        showMarkupInput = false
                    }
                )
            } else {
                RecipesScreen(
                    recipes = savedRecipes,
                    onOpenInCalculator = { recipe ->
                        editingRecipeId = recipe.id
                        cakeName = recipe.title
                        cakeWeightText = formatNumber(recipe.weightGrams)
                        ingredients = recipe.ingredients
                        markupText = formatNumber(recipe.markupPercent)
                        showMarkupInput = recipe.markupPercent > 0
                        selectedTab = 0
                    },
                    onDeleteRecipe = { recipe ->
                        val updated = savedRecipes.filterNot { it.id == recipe.id }
                        savedRecipes = updated
                        storage.saveRecipes(updated)
                    },
                    onUpdateCover = { recipe, uri ->
                        val localPath = storage.copyImageToInternalStorage(uri)
                        if (localPath != null) {
                            val updated = savedRecipes.map {
                                if (it.id == recipe.id) it.copy(imageUri = localPath) else it
                            }
                            savedRecipes = updated
                            storage.saveRecipes(updated)
                            Toast.makeText(context, "Обложка обновлена", Toast.LENGTH_SHORT).show()
                        }
                    }
                )
            }
        }

        if (showIngredientDialog) {
            IngredientDialog(
                initialIngredient = ingredientToEdit,
                onDismiss = { showIngredientDialog = false },
                onConfirm = { newIng ->
                    ingredients = if (ingredientToEdit != null) {
                        ingredients.map { if (it.id == newIng.id) newIng else it }
                    } else {
                        ingredients + newIng
                    }
                    showIngredientDialog = false
                }
            )
        }
    }
}

@Composable
fun BottomNavBar(
    selectedTab: Int,
    onSelectTab: (Int) -> Unit
) {
    Surface(
        color = Color(0xFFF3EFEA),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            NavTabItem(
                selected = selectedTab == 0,
                icon = Icons.Outlined.Calculate,
                label = "Калькулятор",
                onClick = { onSelectTab(0) }
            )
            NavTabItem(
                selected = selectedTab == 1,
                icon = Icons.Outlined.MenuBook,
                label = "Мои рецепты",
                onClick = { onSelectTab(1) }
            )
        }
    }
}

@Composable
fun NavTabItem(
    selected: Boolean,
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    val bgColor = if (selected) CardDark else Color.Transparent
    val contentColor = if (selected) AccentSand else Color(0xFF7A716A)

    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = contentColor,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            color = contentColor,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
        )
    }
}

@Composable
fun CalculatorScreen(
    cakeName: String,
    onCakeNameChange: (String) -> Unit,
    cakeWeightText: String,
    onCakeWeightChange: (String) -> Unit,
    ingredients: List<Ingredient>,
    onAddIngredientClick: () -> Unit,
    onEditIngredientClick: (Ingredient) -> Unit,
    onDeleteIngredientClick: (Ingredient) -> Unit,
    baseCost: Double,
    markupText: String,
    onMarkupChange: (String) -> Unit,
    showMarkupInput: Boolean,
    onToggleMarkupInput: () -> Unit,
    salePrice: Double,
    profit: Double,
    pricePerKg: Double?,
    isEditingExisting: Boolean,
    onSaveRecipe: () -> Unit,
    onClear: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(
                    text = "ДОМАШНЯЯ КОНДИТЕРСКАЯ",
                    color = TextSecondary,
                    fontSize = 11.sp,
                    letterSpacing = 1.sp
                )
                Text(
                    text = "Кондитерский калькулятор",
                    color = TextPrimary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Калькулятор",
                    color = TextPrimary,
                    fontSize = 26.sp
