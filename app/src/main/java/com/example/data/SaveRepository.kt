package com.example.data

import android.content.Context
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject

class SaveRepository(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): SaveData {
        val raw = prefs.getString(KEY_SAVE_JSON, null) ?: return createDefaultSave()
        return try {
            decode(JSONObject(raw))
        } catch (t: Throwable) {
            Log.w(TAG, "Corrupted save data detected; restoring defaults", t)
            val fallback = createDefaultSave()
            save(fallback)
            fallback
        }
    }

    fun save(data: SaveData) {
        try {
            val encoded = encode(data).toString()
            prefs.edit().putString(KEY_SAVE_JSON, encoded).apply()
        } catch (t: Throwable) {
            Log.e(TAG, "Failed to persist save data", t)
        }
    }

    fun reset(): SaveData {
        val fresh = createDefaultSave()
        save(fresh)
        return fresh
    }

    private fun createDefaultSave(): SaveData {
        val defaults = GameCatalog.cars.associate { car ->
            car.id to GameCatalog.defaultCustomizationFor(car)
        }
        return SaveData(customizations = defaults)
    }

    private fun encode(data: SaveData): JSONObject {
        val root = JSONObject()
        root.put("version", data.version)
        root.put("coins", data.coins.coerceAtLeast(0))
        root.put("xp", data.xp.coerceAtLeast(0))
        root.put("level", data.level.coerceAtLeast(1))
        root.put("selectedCarId", data.selectedCarId)
        root.put("ownedCarIds", JSONArray(data.ownedCarIds.toList()))
        root.put("completedMissionIds", JSONArray(data.completedMissionIds.toList()))
        root.put("bestEndlessDistance", data.bestEndlessDistance.toDouble())
        root.put("bestEndlessScore", data.bestEndlessScore)
        root.put("totalDistanceMeters", data.totalDistanceMeters.toDouble())
        root.put("totalRaces", data.totalRaces)
        root.put("lastDailyRewardDay", data.lastDailyRewardDay)
        root.put("dailyStreak", data.dailyStreak)

        val bestTimesObj = JSONObject()
        data.bestTimeTrialSec.forEach { (k, v) -> bestTimesObj.put(k, v.toDouble()) }
        root.put("bestTimeTrialSec", bestTimesObj)

        val customObj = JSONObject()
        data.customizations.forEach { (carId, custom) ->
            val obj = JSONObject()
            obj.put("paintId", custom.paintId)
            obj.put("wheelStyle", custom.wheelStyle.name)
            obj.put("spoilerStyle", custom.spoilerStyle.name)
            obj.put("unlockedPaints", JSONArray(custom.unlockedPaints.toList()))
            obj.put("unlockedWheels", JSONArray(custom.unlockedWheels.map { it.name }))
            obj.put("unlockedSpoilers", JSONArray(custom.unlockedSpoilers.map { it.name }))
            val up = JSONObject()
            up.put("engine", custom.upgrades.engine)
            up.put("acceleration", custom.upgrades.acceleration)
            up.put("handling", custom.upgrades.handling)
            up.put("braking", custom.upgrades.braking)
            obj.put("upgrades", up)
            customObj.put(carId, obj)
        }
        root.put("customizations", customObj)

        val settingsObj = JSONObject()
        settingsObj.put("graphicsQuality", data.settings.graphicsQuality.name)
        settingsObj.put("sfxVolume", data.settings.sfxVolume.toDouble())
        settingsObj.put("musicVolume", data.settings.musicVolume.toDouble())
        settingsObj.put("steeringSensitivity", data.settings.steeringSensitivity.toDouble())
        settingsObj.put("cameraMode", data.settings.cameraMode.name)
        settingsObj.put("vibrationEnabled", data.settings.vibrationEnabled)
        settingsObj.put("preferredTimeOfDay", data.settings.preferredTimeOfDay.name)
        root.put("settings", settingsObj)
        return root
    }

    private fun decode(root: JSONObject): SaveData {
        val owned = mutableSetOf<String>()
        root.optJSONArray("ownedCarIds")?.let { arr ->
            for (i in 0 until arr.length()) {
                val id = arr.optString(i)
                if (GameCatalog.cars.any { it.id == id }) owned.add(id)
            }
        }
        if (owned.isEmpty()) owned.add("street_sport")

        val selectedRaw = root.optString("selectedCarId", "street_sport")
        val selectedCarId = if (selectedRaw in owned) selectedRaw else owned.first()

        val completed = mutableSetOf<Int>()
        root.optJSONArray("completedMissionIds")?.let { arr ->
            for (i in 0 until arr.length()) {
                completed.add(arr.optInt(i))
            }
        }

        val bestTimes = mutableMapOf<String, Float>()
        root.optJSONObject("bestTimeTrialSec")?.let { obj ->
            obj.keys().forEach { key ->
                val v = obj.optDouble(key, -1.0).toFloat()
                if (v > 0f && v.isFinite()) bestTimes[key] = v
            }
        }

        val customObj = root.optJSONObject("customizations")
        val customizations = GameCatalog.cars.associate { car ->
            val default = GameCatalog.defaultCustomizationFor(car)
            val obj = customObj?.optJSONObject(car.id)
            if (obj == null) {
                car.id to default
            } else {
                val unlockedPaints = mutableSetOf<String>().apply {
                    addAll(default.unlockedPaints)
                    obj.optJSONArray("unlockedPaints")?.let { arr ->
                        for (i in 0 until arr.length()) {
                            val pid = arr.optString(i)
                            if (GameCatalog.paints.any { it.id == pid }) add(pid)
                        }
                    }
                }
                val unlockedWheels = mutableSetOf<WheelStyle>().apply {
                    add(WheelStyle.STANDARD)
                    obj.optJSONArray("unlockedWheels")?.let { arr ->
                        for (i in 0 until arr.length()) {
                            runCatching { WheelStyle.valueOf(arr.optString(i)) }.getOrNull()?.let { add(it) }
                        }
                    }
                }
                val unlockedSpoilers = mutableSetOf<SpoilerStyle>().apply {
                    add(SpoilerStyle.NONE)
                    obj.optJSONArray("unlockedSpoilers")?.let { arr ->
                        for (i in 0 until arr.length()) {
                            runCatching { SpoilerStyle.valueOf(arr.optString(i)) }.getOrNull()?.let { add(it) }
                        }
                    }
                }
                val paintId = obj.optString("paintId", car.defaultPaintId)
                    .takeIf { it in unlockedPaints } ?: car.defaultPaintId
                val wheelStyle = runCatching { WheelStyle.valueOf(obj.optString("wheelStyle")) }
                    .getOrDefault(WheelStyle.STANDARD)
                    .takeIf { it in unlockedWheels } ?: WheelStyle.STANDARD
                val spoilerStyle = runCatching { SpoilerStyle.valueOf(obj.optString("spoilerStyle")) }
                    .getOrDefault(SpoilerStyle.NONE)
                    .takeIf { it in unlockedSpoilers } ?: SpoilerStyle.NONE
                val upObj = obj.optJSONObject("upgrades")
                val upgrades = CarUpgrades(
                    engine = (upObj?.optInt("engine", 1) ?: 1).coerceIn(1, 5),
                    acceleration = (upObj?.optInt("acceleration", 1) ?: 1).coerceIn(1, 5),
                    handling = (upObj?.optInt("handling", 1) ?: 1).coerceIn(1, 5),
                    braking = (upObj?.optInt("braking", 1) ?: 1).coerceIn(1, 5)
                )
                car.id to CarCustomization(
                    paintId = paintId,
                    wheelStyle = wheelStyle,
                    spoilerStyle = spoilerStyle,
                    unlockedPaints = unlockedPaints,
                    unlockedWheels = unlockedWheels,
                    unlockedSpoilers = unlockedSpoilers,
                    upgrades = upgrades
                )
            }
        }

        val settingsObj = root.optJSONObject("settings")
        val settings = GameSettings(
            graphicsQuality = runCatching {
                GraphicsQuality.valueOf(settingsObj?.optString("graphicsQuality") ?: "")
            }.getOrDefault(GraphicsQuality.MEDIUM),
            sfxVolume = (settingsObj?.optDouble("sfxVolume", 0.8) ?: 0.8).toFloat().coerceIn(0f, 1f),
            musicVolume = (settingsObj?.optDouble("musicVolume", 0.45) ?: 0.45).toFloat().coerceIn(0f, 1f),
            steeringSensitivity = (settingsObj?.optDouble("steeringSensitivity", 1.0) ?: 1.0).toFloat().coerceIn(0.6f, 1.5f),
            cameraMode = runCatching {
                CameraMode.valueOf(settingsObj?.optString("cameraMode") ?: "")
            }.getOrDefault(CameraMode.CHASE),
            vibrationEnabled = settingsObj?.optBoolean("vibrationEnabled", true) ?: true,
            preferredTimeOfDay = runCatching {
                TimeOfDay.valueOf(settingsObj?.optString("preferredTimeOfDay") ?: "")
            }.getOrDefault(TimeOfDay.NIGHT)
        )

        return SaveData(
            version = 1,
            coins = root.optInt("coins", 850).coerceAtLeast(0),
            xp = root.optInt("xp", 0).coerceAtLeast(0),
            level = root.optInt("level", 1).coerceAtLeast(1),
            ownedCarIds = owned,
            selectedCarId = selectedCarId,
            customizations = customizations,
            completedMissionIds = completed,
            bestTimeTrialSec = bestTimes,
            bestEndlessDistance = root.optDouble("bestEndlessDistance", 0.0).toFloat().coerceAtLeast(0f),
            bestEndlessScore = root.optInt("bestEndlessScore", 0).coerceAtLeast(0),
            totalDistanceMeters = root.optDouble("totalDistanceMeters", 0.0).toFloat().coerceAtLeast(0f),
            totalRaces = root.optInt("totalRaces", 0).coerceAtLeast(0),
            lastDailyRewardDay = root.optLong("lastDailyRewardDay", -1L),
            dailyStreak = root.optInt("dailyStreak", 0).coerceAtLeast(0),
            settings = settings
        )
    }

    companion object {
        private const val TAG = "SaveRepository"
        private const val PREFS_NAME = "street_racing_x_save"
        private const val KEY_SAVE_JSON = "save_json_v1"
    }
}
