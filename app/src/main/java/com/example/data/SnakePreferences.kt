package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.model.ControlMode
import com.example.model.GameMode
import com.example.model.SnakeSkin

class SnakePreferences(context: Context) {

    private val prefs: SharedPreferences = context.getSharedPreferences("snake_settings", Context.MODE_PRIVATE)

    var controlMode: ControlMode
        get() {
            val name = prefs.getString("control_mode", ControlMode.SWIPE.name) ?: ControlMode.SWIPE.name
            return try { ControlMode.valueOf(name) } catch (_: Exception) { ControlMode.SWIPE }
        }
        set(value) = prefs.edit().putString("control_mode", value.name).apply()

    var selectedSkin: SnakeSkin
        get() {
            val id = prefs.getString("selected_skin", SnakeSkin.NEON_VIPER.id) ?: SnakeSkin.NEON_VIPER.id
            return SnakeSkin.entries.find { it.id == id } ?: SnakeSkin.NEON_VIPER
        }
        set(value) = prefs.edit().putString("selected_skin", value.id).apply()

    var lastGameMode: GameMode
        get() {
            val name = prefs.getString("last_game_mode", GameMode.CLASSIC.name) ?: GameMode.CLASSIC.name
            return try { GameMode.valueOf(name) } catch (_: Exception) { GameMode.CLASSIC }
        }
        set(value) = prefs.edit().putString("last_game_mode", value.name).apply()

    var isSoundEnabled: Boolean
        get() = prefs.getBoolean("sound_enabled", true)
        set(value) = prefs.edit().putBoolean("sound_enabled", value).apply()

    var isHapticsEnabled: Boolean
        get() = prefs.getBoolean("haptics_enabled", true)
        set(value) = prefs.edit().putBoolean("haptics_enabled", value).apply()

    var isWallWrapEnabled: Boolean
        get() = prefs.getBoolean("wall_wrap", false)
        set(value) = prefs.edit().putBoolean("wall_wrap", value).apply()

    var gridColumns: Int
        get() = prefs.getInt("grid_columns", 20)
        set(value) = prefs.edit().putInt("grid_columns", value).apply()

    var gridRows: Int
        get() = prefs.getInt("grid_rows", 24)
        set(value) = prefs.edit().putInt("grid_rows", value).apply()

    var swipeSensitivity: Float
        get() = prefs.getFloat("swipe_sensitivity", 1.0f)
        set(value) = prefs.edit().putFloat("swipe_sensitivity", value).apply()
}
