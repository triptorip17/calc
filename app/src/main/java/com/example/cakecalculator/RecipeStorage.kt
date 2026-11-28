package com.example.cakecalculator

import android.content.Context
import android.net.Uri
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

class RecipeStorage(private val context: Context) {
    private val prefs = context.getSharedPreferences("cake_recipes_prefs", Context.MODE_PRIVATE)
    private val gson = Gson()

    fun getRecipes(): List<SavedRecipe> {
        val json = prefs.getString("recipes_list", null) ?: return emptyList()
        val type = object : TypeToken<List<SavedRecipe>>() {}.type
        return try {
            gson.fromJson(json, type) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun saveRecipes(recipes: List<SavedRecipe>) {
        prefs.edit().putString("recipes_list", gson.toJson(recipes)).apply()
    }

    fun copyImageToInternalStorage(uri: Uri): String? {
        return try {
            val inputStream = context.contentResolver.openInputStream(uri) ?: return null
            val imagesDir = File(context.filesDir, "recipe_covers")
            if (!imagesDir.exists()) imagesDir.mkdirs()
            val file = File(imagesDir, "cover_${UUID.randomUUID()}.jpg")
            FileOutputStream(file).use { output ->
                inputStream.copyTo(output)
            }
            file.absolutePath
        } catch (e: Exception) {
            null
        }
    }
}
