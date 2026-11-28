package com.example.cakecalculator

import java.util.UUID

enum class MeasureUnit(val label: String, val unitPriceLabel: String) {
    KG("кг", "за кг"),
    LITER("л", "за литр")
}

enum class PriceMode(val label: String) {
    PER_UNIT("За кг / литр"),
    ACTUAL("Фактическая за кол-во")
}

data class Ingredient(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val unit: MeasureUnit,
    val quantity: Double,
    val priceInput: Double,
    val priceMode: PriceMode
) {
    val totalCost: Double
        get() = when (priceMode) {
            PriceMode.PER_UNIT -> quantity * priceInput
            PriceMode.ACTUAL -> priceInput
        }
}

data class SavedRecipe(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val weightGrams: Double,
    val ingredients: List<Ingredient>,
    val markupPercent: Double,
    val imageUri: String? = null,
    val createdAt: Long = System.currentTimeMillis()
) {
    val baseCost: Double
        get() = ingredients.sumOf { it.totalCost }

    val salePrice: Double
        get() = baseCost * (1.0 + markupPercent / 100.0)

    val profit: Double
        get() = salePrice - baseCost

    val pricePerKg: Double?
        get() = if (weightGrams > 0) (salePrice / weightGrams) * 1000.0 else null
}
