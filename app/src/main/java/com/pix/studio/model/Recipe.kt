package com.pix.studio.model

import android.content.Context
import android.util.Base64
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID

@Serializable
data class Recipe(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val tag: String = "Autoral",
    val folder: String = DEFAULT_FOLDER,
    val createdAt: Long = System.currentTimeMillis(),
    val isBuiltIn: Boolean = false,
    val editState: EditState
) {
    fun encodeToShareCode(): String {
        val jsonStr = RecipeRepository.json.encodeToString(this.copy(isBuiltIn = false))
        val encoded = Base64.encodeToString(
            jsonStr.toByteArray(Charsets.UTF_8),
            Base64.URL_SAFE or Base64.NO_WRAP
        )
        return "PIX1:$encoded"
    }

    companion object {
        const val DEFAULT_FOLDER = "Geral"
    }
}

class RecipeRepository(context: Context) {
    private val file = File(context.filesDir, "pix_recipes.json")
    private val foldersFile = File(context.filesDir, "pix_recipe_folders.json")

    fun loadAll(): List<Recipe> {
        val userRecipes = loadUserOnly()
        return builtInRecipes() + userRecipes
    }

    fun loadFolders(): List<String> {
        val saved = try {
            if (foldersFile.exists()) {
                json.decodeFromString<List<String>>(foldersFile.readText(Charsets.UTF_8))
            } else {
                emptyList()
            }
        } catch (_: Exception) {
            emptyList()
        }
        val fromRecipes = loadAll().map { it.folder.trim() }.filter { it.isNotEmpty() }
        val merged = linkedSetOf<String>()
        merged.addAll(STARTER_FOLDERS)
        merged.addAll(saved.map { it.trim() }.filter { it.isNotEmpty() })
        merged.addAll(fromRecipes)
        return merged.toList()
    }

    fun addFolder(rawName: String): List<String> {
        val clean = rawName.trim().take(24)
        if (clean.isEmpty()) return loadFolders()
        val current = loadSavedFoldersOnly().toMutableList()
        if (current.none { it.equals(clean, ignoreCase = true) } &&
            STARTER_FOLDERS.none { it.equals(clean, ignoreCase = true) }
        ) {
            current.add(clean)
            persistFolders(current)
        }
        return loadFolders()
    }

    fun deleteFolder(rawName: String): Pair<List<String>, List<Recipe>> {
        val clean = rawName.trim()
        if (clean.isEmpty() || STARTER_FOLDERS.any { it.equals(clean, ignoreCase = true) }) {
            return loadFolders() to loadAll()
        }
        val updatedFolders = loadSavedFoldersOnly().filterNot { it.equals(clean, ignoreCase = true) }
        persistFolders(updatedFolders)

        val updatedUsers = loadUserOnly().map { recipe ->
            if (recipe.folder.equals(clean, ignoreCase = true)) {
                recipe.copy(folder = Recipe.DEFAULT_FOLDER)
            } else {
                recipe
            }
        }
        persist(updatedUsers)
        return loadFolders() to (builtInRecipes() + updatedUsers)
    }

    fun saveUserRecipe(recipe: Recipe): List<Recipe> {
        val targetFolder = recipe.folder.trim().ifEmpty { Recipe.DEFAULT_FOLDER }
        addFolder(targetFolder)
        val currentUser = loadUserOnly().toMutableList()
        val cleaned = recipe.copy(
            folder = targetFolder,
            isBuiltIn = false,
            editState = recipe.editState.withoutGeometry()
        )
        val idx = currentUser.indexOfFirst { it.id == cleaned.id }
        if (idx >= 0) {
            currentUser[idx] = cleaned
        } else {
            currentUser.add(0, cleaned)
        }
        persist(currentUser)
        return builtInRecipes() + currentUser
    }

    fun deleteRecipe(id: String): List<Recipe> {
        val currentUser = loadUserOnly().filterNot { it.id == id }
        persist(currentUser)
        return builtInRecipes() + currentUser
    }

    fun importFromCode(code: String): Recipe? {
        return try {
            val trimmed = code.trim()
            if (!trimmed.startsWith("PIX1:")) return null
            val payload = trimmed.removePrefix("PIX1:")
            val bytes = Base64.decode(payload, Base64.URL_SAFE or Base64.NO_WRAP)
            val parsed = json.decodeFromString<Recipe>(String(bytes, Charsets.UTF_8))
            val folder = parsed.folder.trim().ifEmpty { Recipe.DEFAULT_FOLDER }
            addFolder(folder)
            parsed.copy(
                id = UUID.randomUUID().toString(),
                folder = folder,
                isBuiltIn = false,
                createdAt = System.currentTimeMillis(),
                editState = parsed.editState.withoutGeometry()
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun loadUserOnly(): List<Recipe> {
        return try {
            if (file.exists()) {
                json.decodeFromString<List<Recipe>>(file.readText(Charsets.UTF_8))
            } else {
                emptyList()
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun loadSavedFoldersOnly(): List<String> {
        return try {
            if (foldersFile.exists()) {
                json.decodeFromString<List<String>>(foldersFile.readText(Charsets.UTF_8))
            } else {
                emptyList()
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun persist(recipes: List<Recipe>) {
        try {
            file.writeText(json.encodeToString(recipes), Charsets.UTF_8)
        } catch (_: Exception) {
            // Ignore write errors gracefully
        }
    }

    private fun persistFolders(folders: List<String>) {
        try {
            foldersFile.writeText(json.encodeToString(folders), Charsets.UTF_8)
        } catch (_: Exception) {
            // Ignore write errors gracefully
        }
    }

    companion object {
        val STARTER_FOLDERS = listOf("Editorial", "Retrato", "Noite", Recipe.DEFAULT_FOLDER)

        val json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }

        fun builtInRecipes(): List<Recipe> = listOf(
            Recipe(
                id = "builtin_iphone_natural",
                name = "iPhone Natural",
                tag = "Editorial",
                folder = "Editorial",
                isBuiltIn = true,
                editState = EditState(
                    filterId = "iphone",
                    filterStrength = 0.90f,
                    exposure = 0.04f,
                    highlights = -0.14f,
                    shadows = 0.10f,
                    clarity = 0.08f,
                    sharpness = 0.12f,
                    grain = 0.03f
                )
            ),
            Recipe(
                id = "builtin_domingo_dourado",
                name = "Domingo Dourado",
                tag = "Golden Hour",
                folder = "Editorial",
                isBuiltIn = true,
                editState = EditState(
                    filterId = "iphone_amber",
                    filterStrength = 0.85f,
                    exposure = 0.06f,
                    contrast = 0.08f,
                    highlights = -0.18f,
                    shadows = 0.12f,
                    temperature = 0.14f,
                    grain = 0.08f,
                    fade = 0.04f
                )
            ),
            Recipe(
                id = "builtin_retrato_editorial",
                name = "Retrato Editorial",
                tag = "Retrato",
                folder = "Retrato",
                isBuiltIn = true,
                editState = EditState(
                    filterId = "portra_400",
                    filterStrength = 0.82f,
                    exposure = 0.05f,
                    highlights = -0.15f,
                    skinTone = 0.08f,
                    bokehMode = BokehMode.RADIAL,
                    bokehStrength = 0.42f,
                    grain = 0.10f
                )
            ),
            Recipe(
                id = "builtin_noite_filme",
                name = "Noite em Filme",
                tag = "Noturno",
                folder = "Noite",
                isBuiltIn = true,
                editState = EditState(
                    filterId = "cinestill_800t",
                    filterStrength = 0.88f,
                    contrast = 0.10f,
                    blacks = -0.10f,
                    highlights = -0.12f,
                    grain = 0.20f,
                    vignette = -0.22f
                )
            )
        )
    }
}
