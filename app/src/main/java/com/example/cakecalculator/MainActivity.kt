package com.example.cakecalculator

import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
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

    // Calculator state
    var editingRecipeId by remember { mutableStateOf<String?>(null) }
    var cakeName by remember { mutableStateOf("") }
    var cakeWeightText by remember { mutableStateOf("1500") }
    var ingredients by remember { mutableStateOf<List<Ingredient>>(emptyList()) }
    var markupText by remember { mutableStateOf("30") }
    var showMarkupInput by remember { mutableStateOf(false) }

    // Ingredient Dialog state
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
                            id = editingRecipeId ?: java.util.UUID.randomUUID().toString(),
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
    icon: androidx.compose.ui.graphics.vector.ImageVector,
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
        // Header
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
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Рассчитайте себестоимость и цену изделия",
                    color = TextSecondary,
                    fontSize = 13.sp
                )
            }
        }

        // Main Calculation Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = CardDark),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, SurfaceElevated, RoundedCornerShape(18.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isEditingExisting) "Редактирование рецепта" else "Новый расчёт",
                            color = TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            color = SurfaceElevated,
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Text(
                                text = "${ingredients.size} ингр.",
                                color = TextSecondary,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1.3f)) {
                            Text("Название изделия", color = TextSecondary, fontSize = 12.sp)
                            Spacer(modifier = Modifier.height(6.dp))
                            CleanWhiteInput(
                                value = cakeName,
                                onValueChange = onCakeNameChange,
                                placeholder = "Медовик"
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Вес готового, г", color = TextSecondary, fontSize = 12.sp)
                            Spacer(modifier = Modifier.height(6.dp))
                            CleanWhiteInput(
                                value = cakeWeightText,
                                onValueChange = onCakeWeightChange,
                                placeholder = "1500",
                                keyboardType = KeyboardType.Decimal
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Ингредиенты",
                            color = TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Button(
                            onClick = onAddIngredientClick,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AccentSandDark,
                                contentColor = AccentSand
                            ),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Добавить", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    if (ingredients.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("🥣", fontSize = 28.sp)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Пока нет ингредиентов.",
                                color = TextSecondary,
                                fontSize = 13.sp
                            )
                            Text(
                                text = "Нажмите «Добавить», чтобы начать.",
                                color = TextSecondary,
                                fontSize = 13.sp
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            ingredients.forEach { item ->
                                IngredientRowItem(
                                    ingredient = item,
                                    onEdit = { onEditIngredientClick(item) },
                                    onDelete = { onDeleteIngredientClick(item) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Summary & Markup Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = CardDark),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, SurfaceElevated, RoundedCornerShape(18.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Себестоимость", color = TextSecondary, fontSize = 14.sp)
                        Text(
                            text = formatMoney(baseCost),
                            color = TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Button to toggle/add markup in percent
                    if (!showMarkupInput) {
                        OutlinedButton(
                            onClick = onToggleMarkupInput,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentSand),
                            border = androidx.compose.foundation.BorderStroke(1.dp, AccentSandDark)
                        ) {
                            Icon(Icons.Outlined.Percent, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Добавить наценку в %", fontSize = 13.sp)
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Наценка", color = TextSecondary, fontSize = 14.sp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Скрыть",
                                    color = AccentSand,
                                    fontSize = 12.sp,
                                    modifier = Modifier.clickable {
                                        onMarkupChange("0")
                                        onToggleMarkupInput()
                                    }
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = markupText,
                                    onValueChange = onMarkupChange,
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    textStyle = LocalTextStyle.current.copy(
                                        color = TextPrimary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = SurfaceElevated,
                                        unfocusedContainerColor = SurfaceElevated,
                                        focusedBorderColor = AccentSand,
                                        unfocusedBorderColor = Color.Transparent
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .width(84.dp)
                                        .height(50.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("%", color = TextSecondary, fontSize = 14.sp)
                            }
                        }
                    }

                    HorizontalDivider(color = SurfaceElevated)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Цена продажи",
                            color = TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = formatMoney(salePrice),
                            color = AccentSand,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Прибыль", color = TextSecondary, fontSize = 13.sp)
                        Text(formatMoney(profit), color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Цена за 1 кг", color = TextSecondary, fontSize = 13.sp)
                        Text(
                            text = pricePerKg?.let { formatMoney(it) } ?: "—",
                            color = TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        // Bottom Action Buttons
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onSaveRecipe,
                    modifier = Modifier
                        .weight(1.3f)
                        .height(50.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AccentSand,
                        contentColor = BgDark
                    )
                ) {
                    Text(
                        text = if (isEditingExisting) "Обновить рецепт" else "Сохранить рецепт",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }

                OutlinedButton(
                    onClick = onClear,
                    modifier = Modifier
                        .weight(0.8f)
                        .height(50.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
                    border = androidx.compose.foundation.BorderStroke(1.dp, SurfaceElevated)
                ) {
                    Text("Очистить", fontSize = 14.sp)
                }
            }
        }
    }
}

@Composable
fun IngredientRowItem(
    ingredient: Ingredient,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        color = SurfaceElevated,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = ingredient.name,
                    color = TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                val priceDesc = if (ingredient.priceMode == PriceMode.PER_UNIT) {
                    "${formatNumber(ingredient.quantity)} ${ingredient.unit.label} × ${formatMoney(ingredient.priceInput)} ${ingredient.unit.unitPriceLabel}"
                } else {
                    "${formatNumber(ingredient.quantity)} ${ingredient.unit.label} (факт. стоимость)"
                }
                Text(
                    text = priceDesc,
                    color = TextSecondary,
                    fontSize = 12.sp
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = formatMoney(ingredient.totalCost),
                    color = AccentSand,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(6.dp))
                IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = "Редактировать",
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Удалить",
                        tint = DangerRed,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IngredientDialog(
    initialIngredient: Ingredient?,
    onDismiss: () -> Unit,
    onConfirm: (Ingredient) -> Unit
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(initialIngredient?.name ?: "") }
    var selectedUnit by remember { mutableStateOf(initialIngredient?.unit ?: MeasureUnit.KG) }
    var unitDropdownExpanded by remember { mutableStateOf(false) }

    var quantityText by remember {
        mutableStateOf(initialIngredient?.let { formatNumber(it.quantity) } ?: "")
    }
    var priceText by remember {
        mutableStateOf(initialIngredient?.let { formatNumber(it.priceInput) } ?: "")
    }
    var priceMode by remember {
        mutableStateOf(initialIngredient?.priceMode ?: PriceMode.PER_UNIT)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardDark,
        title = {
            Text(
                text = if (initialIngredient == null) "Новый ингредиент" else "Редактировать ингредиент",
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Column {
                    Text("Название", color = TextSecondary, fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    CleanWhiteInput(
                        value = name,
                        onValueChange = { name = it },
                        placeholder = "Например: Сливки 33%"
                    )
                }

                // Unit dropdown + Quantity
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Количество", color = TextSecondary, fontSize = 12.sp)
                        Spacer(modifier = Modifier.height(4.dp))
                        CleanWhiteInput(
                            value = quantityText,
                            onValueChange = { quantityText = it },
                            placeholder = "0.5",
                            keyboardType = KeyboardType.Decimal
                        )
                    }

                    Column(modifier = Modifier.weight(0.9f)) {
                        Text("Ед. измерения", color = TextSecondary, fontSize = 12.sp)
                        Spacer(modifier = Modifier.height(4.dp))
                        ExposedDropdownMenuBox(
                            expanded = unitDropdownExpanded,
                            onExpandedChange = { unitDropdownExpanded = !unitDropdownExpanded }
                        ) {
                            Box(
                                modifier = Modifier
                                    .menuAnchor()
                                    .fillMaxWidth()
                                    .height(46.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(InputBg)
                                    .padding(horizontal = 12.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (selectedUnit == MeasureUnit.KG) "Килограммы (кг)" else "Литры (л)",
                                        color = InputText,
                                        fontSize = 13.sp,
                                        maxLines = 1
                                    )
                                    Icon(
                                        imageVector = Icons.Outlined.ArrowDropDown,
                                        contentDescription = null,
                                        tint = InputText
                                    )
                                }
                            }
                            ExposedDropdownMenu(
                                expanded = unitDropdownExpanded,
                                onDismissRequest = { unitDropdownExpanded = false },
                                containerColor = SurfaceElevated
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Килограммы (кг)", color = TextPrimary) },
                                    onClick = {
                                        selectedUnit = MeasureUnit.KG
                                        unitDropdownExpanded = false
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Литры (л)", color = TextPrimary) },
                                    onClick = {
                                        selectedUnit = MeasureUnit.LITER
                                        unitDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                // Price Mode selector
                Column {
                    Text("Тип стоимости", color = TextSecondary, fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PriceModeChip(
                            text = "Цена ${selectedUnit.unitPriceLabel}",
                            selected = priceMode == PriceMode.PER_UNIT,
                            onClick = { priceMode = PriceMode.PER_UNIT },
                            modifier = Modifier.weight(1f)
                        )
                        PriceModeChip(
                            text = "Фактическая (₽)",
                            selected = priceMode == PriceMode.ACTUAL,
                            onClick = { priceMode = PriceMode.ACTUAL },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Column {
                    val priceLabel = if (priceMode == PriceMode.PER_UNIT) {
                        "Стоимость ${selectedUnit.unitPriceLabel}, ₽"
                    } else {
                        "Фактическая стоимость за добавленное кол-во, ₽"
                    }
                    Text(priceLabel, color = TextSecondary, fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    CleanWhiteInput(
                        value = priceText,
                        onValueChange = { priceText = it },
                        placeholder = "450",
                        keyboardType = KeyboardType.Decimal
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanName = name.trim()
                    val qty = quantityText.replace(",", ".").toDoubleOrNull()
                    val prc = priceText.replace(",", ".").toDoubleOrNull()
                    if (cleanName.isEmpty() || qty == null || qty <= 0 || prc == null || prc < 0) {
                        Toast.makeText(context, "Проверьте корректность полей", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    onConfirm(
                        Ingredient(
                            id = initialIngredient?.id ?: java.util.UUID.randomUUID().toString(),
                            name = cleanName,
                            unit = selectedUnit,
                            quantity = qty,
                            priceInput = prc,
                            priceMode = priceMode
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = AccentSand, contentColor = BgDark),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Сохранить", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Отмена", color = TextSecondary)
            }
        }
    )
}

@Composable
fun PriceModeChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) AccentSand else SurfaceElevated)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (selected) BgDark else TextPrimary,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun CleanWhiteInput(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        placeholder = { Text(placeholder, color = Color(0xFF9E9690), fontSize = 14.sp) },
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        textStyle = LocalTextStyle.current.copy(color = InputText, fontSize = 14.sp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = InputBg,
            unfocusedContainerColor = InputBg,
            focusedBorderColor = AccentSand,
            unfocusedBorderColor = Color.Transparent
        ),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
    )
}

@Composable
fun RecipesScreen(
    recipes: List<SavedRecipe>,
    onOpenInCalculator: (SavedRecipe) -> Unit,
    onDeleteRecipe: (SavedRecipe) -> Unit,
    onUpdateCover: (SavedRecipe, Uri) -> Unit
) {
    var targetRecipeForCover by remember { mutableStateOf<SavedRecipe?>(null) }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        val recipe = targetRecipeForCover
        if (uri != null && recipe != null) {
            onUpdateCover(recipe, uri)
        }
    }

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
                    text = "Мои рецепты",
                    color = TextPrimary,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Нажмите на рецепт, чтобы открыть или изменить",
                    color = TextSecondary,
                    fontSize = 13.sp
                )
            }
        }

        if (recipes.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("🎂", fontSize = 36.sp)
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Сохранённых рецептов пока нет",
                            color = TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Рассчитайте торт во вкладке «Калькулятор» и нажмите «Сохранить рецепт».",
                            color = TextSecondary,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        } else {
            items(recipes, key = { it.id }) { recipe ->
                RecipeCardItem(
                    recipe = recipe,
                    onClick = { onOpenInCalculator(recipe) },
                    onAddPhotoClick = {
                        targetRecipeForCover = recipe
                        imagePickerLauncher.launch("image/*")
                    },
                    onDeleteClick = { onDeleteRecipe(recipe) }
                )
            }
        }
    }
}

@Composable
fun RecipeCardItem(
    recipe: SavedRecipe,
    onClick: () -> Unit,
    onAddPhotoClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = CardDark),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, SurfaceElevated, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Column {
            // Cover Image Section
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(165.dp)
                    .background(SurfaceElevated),
                contentAlignment = Alignment.Center
            ) {
                if (recipe.imageUri != null && File(recipe.imageUri).exists()) {
                    AsyncImage(
                        model = File(recipe.imageUri),
                        contentDescription = recipe.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Outlined.AddAPhoto,
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(30.dp)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Добавить фото торта",
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }

                // Cover Upload Button overlay
                Surface(
                    color = BgDark.copy(alpha = 0.8f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                        .clickable(onClick = onAddPhotoClick)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PhotoCamera,
                            contentDescription = "Обложка",
                            tint = AccentSand,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (recipe.imageUri == null) "Обложка" else "Сменить фото",
                            color = TextPrimary,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            // Recipe Info
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = recipe.title,
                            color = TextPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${recipe.ingredients.size} ингр. • Вес ${formatNumber(recipe.weightGrams)} г • Наценка ${formatNumber(recipe.markupPercent)}%",
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                    IconButton(onClick = onDeleteClick) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Удалить рецепт",
                            tint = DangerRed
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = SurfaceElevated)
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Себестоимость", color = TextSecondary, fontSize = 11.sp)
                        Text(formatMoney(recipe.baseCost), color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Цена продажи", color = TextSecondary, fontSize = 11.sp)
                        Text(formatMoney(recipe.salePrice), color = AccentSand, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
