package com.atemcontrol.android.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.atemcontrol.android.atem.AtemDeviceInfo
import com.atemcontrol.android.atem.AtemInput
import com.atemcontrol.android.atem.InternalPortType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.dataStore by preferencesDataStore(name = "atem_customizations")

data class ButtonCustomization(
    val inputId: Int,
    val customShortLabel: String? = null,
    val customLongLabel: String? = null,
    val displayNumber: String? = null,
    val orderIndex: Int = Int.MAX_VALUE,
    val visible: Boolean = true,
    val accentColorHex: Long? = null
)

data class OutputCustomization(
    val auxIndex: Int,
    val customName: String? = null,
    val pinnedToQuickBar: Boolean = true
)

data class AppSettings(
    val hapticsEnabled: Boolean = true,
    val keepScreenOn: Boolean = true,
    val compactHorizontalBus: Boolean = true,
    val multiviewStreamUrl: String = ""
)

data class SwitcherButtonItem(
    val input: AtemInput,
    val buttonNumber: String,
    val shortLabel: String,
    val longLabel: String,
    val orderIndex: Int,
    val visible: Boolean,
    val accentColorHex: Long?
)

object ButtonLayoutMapper {
    fun buildOrderedButtons(
        inputs: Map<Int, AtemInput>,
        customizations: Map<Int, ButtonCustomization>,
        includeHidden: Boolean = false
    ): List<SwitcherButtonItem> {
        val busInputs = inputs.values.filter { input ->
            input.internalPortType != InternalPortType.ME_OUTPUT &&
                input.internalPortType != InternalPortType.AUXILIARY &&
                input.internalPortType != InternalPortType.MASK &&
                input.internalPortType != InternalPortType.MEDIA_PLAYER_KEY
        }

        val sortedDefault = busInputs.sortedWith(
            compareBy<AtemInput> { defaultCategoryRank(it) }.thenBy { it.id }
        )

        return sortedDefault.mapIndexed { idx, input ->
            val custom = customizations[input.id]
            val defaultNum = when {
                input.id in 1..40 -> input.id.toString()
                input.id == 0 -> "BLK"
                input.id == 1000 -> "BAR"
                input.id in 2001..2002 -> "C${input.id - 2000}"
                input.id == 3010 -> "MP1"
                input.id == 3020 -> "MP2"
                input.id == 6000 -> "SS"
                else -> input.shortName.take(3)
            }
            SwitcherButtonItem(
                input = input,
                buttonNumber = custom?.displayNumber?.takeIf { it.isNotBlank() } ?: defaultNum,
                shortLabel = custom?.customShortLabel?.takeIf { it.isNotBlank() } ?: input.shortName,
                longLabel = custom?.customLongLabel?.takeIf { it.isNotBlank() } ?: input.longName,
                orderIndex = if (custom != null && custom.orderIndex != Int.MAX_VALUE) {
                    custom.orderIndex
                } else {
                    1000 + idx
                },
                visible = custom?.visible ?: true,
                accentColorHex = custom?.accentColorHex
            )
        }
            .filter { includeHidden || it.visible }
            .sortedWith(compareBy<SwitcherButtonItem> { it.orderIndex }.thenBy { it.input.id })
    }

    private fun defaultCategoryRank(input: AtemInput): Int = when {
        input.id in 1..40 -> 0
        input.id == 0 -> 1
        input.id in 3010..3029 -> 2
        input.id in 2001..2009 -> 3
        input.id == 1000 -> 4
        input.id == 6000 -> 5
        else -> 6
    }
}

class CustomizationRepository(private val context: Context) {

    private val buttonsKey = stringPreferencesKey("button_customizations_json")
    private val outputsKey = stringPreferencesKey("output_customizations_json")
    private val savedDevicesKey = stringPreferencesKey("saved_devices_json")
    private val settingsKey = stringPreferencesKey("app_settings_json")

    val buttonCustomizations: Flow<Map<Int, ButtonCustomization>> =
        context.dataStore.data.map { prefs ->
            parseButtons(prefs[buttonsKey])
        }

    val outputCustomizations: Flow<Map<Int, OutputCustomization>> =
        context.dataStore.data.map { prefs ->
            parseOutputs(prefs[outputsKey])
        }

    val savedDevices: Flow<List<AtemDeviceInfo>> =
        context.dataStore.data.map { prefs ->
            parseSavedDevices(prefs[savedDevicesKey])
        }

    val appSettings: Flow<AppSettings> =
        context.dataStore.data.map { prefs ->
            parseSettings(prefs[settingsKey])
        }

    suspend fun saveAppSettings(settings: AppSettings) {
        val obj = JSONObject().apply {
            put("haptics", settings.hapticsEnabled)
            put("keepScreenOn", settings.keepScreenOn)
            put("compactBus", settings.compactHorizontalBus)
            put("streamUrl", settings.multiviewStreamUrl)
        }
        context.dataStore.edit { it[settingsKey] = obj.toString() }
    }

    private fun parseSettings(raw: String?): AppSettings {
        if (raw.isNullOrBlank()) return AppSettings()
        return try {
            val o = JSONObject(raw)
            AppSettings(
                hapticsEnabled = o.optBoolean("haptics", true),
                keepScreenOn = o.optBoolean("keepScreenOn", true),
                compactHorizontalBus = o.optBoolean("compactBus", true),
                multiviewStreamUrl = o.optString("streamUrl", "")
            )
        } catch (_: Exception) {
            AppSettings()
        }
    }

    suspend fun saveButtonCustomizations(map: Map<Int, ButtonCustomization>) {
        val arr = JSONArray()
        map.values.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("inputId", item.inputId)
                    put("short", item.customShortLabel ?: "")
                    put("long", item.customLongLabel ?: "")
                    put("num", item.displayNumber ?: "")
                    put("order", item.orderIndex)
                    put("visible", item.visible)
                    if (item.accentColorHex != null) {
                        put("color", item.accentColorHex)
                    }
                }
            )
        }
        context.dataStore.edit { it[buttonsKey] = arr.toString() }
    }

    suspend fun saveOutputCustomizations(map: Map<Int, OutputCustomization>) {
        val arr = JSONArray()
        map.values.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("auxIndex", item.auxIndex)
                    put("name", item.customName ?: "")
                    put("pinned", item.pinnedToQuickBar)
                }
            )
        }
        context.dataStore.edit { it[outputsKey] = arr.toString() }
    }

    suspend fun saveManualDevice(device: AtemDeviceInfo) {
        context.dataStore.edit { prefs ->
            val current = parseSavedDevices(prefs[savedDevicesKey])
                .filterNot { it.hostAddress == device.hostAddress }
            val updated = (listOf(device) + current).take(10)
            val arr = JSONArray()
            updated.forEach { d ->
                arr.put(
                    JSONObject().apply {
                        put("id", d.id)
                        put("name", d.name)
                        put("host", d.hostAddress)
                        put("port", d.port)
                        put("model", d.modelName)
                    }
                )
            }
            prefs[savedDevicesKey] = arr.toString()
        }
    }

    private fun parseButtons(raw: String?): Map<Int, ButtonCustomization> {
        if (raw.isNullOrBlank()) return emptyMap()
        return try {
            val arr = JSONArray(raw)
            val result = mutableMapOf<Int, ButtonCustomization>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val id = o.getInt("inputId")
                result[id] = ButtonCustomization(
                    inputId = id,
                    customShortLabel = o.optString("short").takeIf { it.isNotBlank() },
                    customLongLabel = o.optString("long").takeIf { it.isNotBlank() },
                    displayNumber = o.optString("num").takeIf { it.isNotBlank() },
                    orderIndex = o.optInt("order", Int.MAX_VALUE),
                    visible = o.optBoolean("visible", true),
                    accentColorHex = if (o.has("color")) o.getLong("color") else null
                )
            }
            result
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun parseOutputs(raw: String?): Map<Int, OutputCustomization> {
        if (raw.isNullOrBlank()) return emptyMap()
        return try {
            val arr = JSONArray(raw)
            val result = mutableMapOf<Int, OutputCustomization>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val idx = o.getInt("auxIndex")
                result[idx] = OutputCustomization(
                    auxIndex = idx,
                    customName = o.optString("name").takeIf { it.isNotBlank() },
                    pinnedToQuickBar = o.optBoolean("pinned", true)
                )
            }
            result
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun parseSavedDevices(raw: String?): List<AtemDeviceInfo> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                AtemDeviceInfo(
                    id = o.optString("id"),
                    name = o.optString("name"),
                    hostAddress = o.getString("host"),
                    port = o.optInt("port", 9910),
                    modelName = o.optString("model", "Blackmagic ATEM"),
                    isSimulated = false
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
