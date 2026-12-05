package com.example.data

import android.content.Context
import com.example.model.Library3DModel
import com.example.model.Model3DConfig
import com.example.model.Model3DSource
import com.example.model.Primitive3DShape
import com.example.model.RenderMode3D
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class Saved3DCreation(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val config: Model3DConfig,
    val createdAt: Long = System.currentTimeMillis()
)

object Studio3DObjectStore {
    private const val PREFS_NAME = "motioncut_3d_studio_creations"
    private const val KEY_CREATIONS_JSON = "saved_3d_creations_json"

    private val _creations = MutableStateFlow<List<Saved3DCreation>>(emptyList())
    val creations: StateFlow<List<Saved3DCreation>> = _creations.asStateFlow()

    private var initialized = false

    fun initialize(context: Context, forceReload: Boolean = false) {
        if (initialized && !forceReload) return
        initialized = true
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_CREATIONS_JSON, null)
        _creations.value = decodeList(raw)
    }

    fun saveCreation(
        context: Context?,
        name: String,
        config: Model3DConfig
    ): Saved3DCreation {
        val cleanName = name.trim().ifEmpty { defaultNameFor(config) }
        val entry = Saved3DCreation(
            id = "obj3d_${UUID.randomUUID().toString().take(8)}",
            name = cleanName,
            config = config,
            createdAt = System.currentTimeMillis()
        )
        val next = listOf(entry) + _creations.value
        _creations.value = next
        persist(context, next)
        return entry
    }

    fun deleteCreation(context: Context?, id: String) {
        val next = _creations.value.filterNot { it.id == id }
        _creations.value = next
        persist(context, next)
    }

    fun clearAll(context: Context? = null) {
        _creations.value = emptyList()
        persist(context, emptyList())
    }

    fun defaultNameFor(config: Model3DConfig): String = when (config.source) {
        Model3DSource.PRIMITIVE -> "3D ${config.primitiveShape.label}"
        Model3DSource.LIBRARY_MODEL -> "3D ${config.libraryModel.displayName}"
        Model3DSource.IMPORTED_FILE -> config.importedFileName ?: "3D Imported Mesh"
        Model3DSource.EXTRUDED_TEXT -> "3D ${config.extrudedText.trim().take(18).ifEmpty { "Text" }}"
        Model3DSource.IMAGE_PLANE -> "3D Photo Card"
    }

    private fun persist(context: Context?, list: List<Saved3DCreation>) {
        context?.applicationContext
            ?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            ?.edit()
            ?.putString(KEY_CREATIONS_JSON, encodeList(list))
            ?.apply()
    }

    internal fun encodeList(list: List<Saved3DCreation>): String {
        val arr = JSONArray()
        list.forEach { item ->
            val cfg = item.config
            val cfgJson = JSONObject().apply {
                put("source", cfg.source.name)
                put("primitiveShape", cfg.primitiveShape.name)
                put("libraryModel", cfg.libraryModel.name)
                if (cfg.importedUri != null) put("importedUri", cfg.importedUri)
                if (cfg.importedFileName != null) put("importedFileName", cfg.importedFileName)
                put("extrudedText", cfg.extrudedText)
                if (cfg.imageUri != null) put("imageUri", cfg.imageUri)
                put("textureMix", cfg.textureMix.toDouble())
                put("rotationX", cfg.rotationX.toDouble())
                put("rotationY", cfg.rotationY.toDouble())
                put("rotationZ", cfg.rotationZ.toDouble())
                put("depthZ", cfg.depthZ.toDouble())
                put("extrusionDepth", cfg.extrusionDepth.toDouble())
                put("modelScale", cfg.modelScale.toDouble())
                put("fovDegrees", cfg.fovDegrees.toDouble())
                put("materialColorHex", cfg.materialColorHex)
                put("metallic", cfg.metallic.toDouble())
                put("lightAzimuthDeg", cfg.lightAzimuthDeg.toDouble())
                put("lightElevationDeg", cfg.lightElevationDeg.toDouble())
                put("renderMode", cfg.renderMode.name)
                put("showEdges", cfg.showEdges)
            }
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("name", item.name)
                    put("createdAt", item.createdAt)
                    put("config", cfgJson)
                }
            )
        }
        return arr.toString()
    }

    internal fun decodeList(raw: String?): List<Saved3DCreation> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val cfgJson = obj.optJSONObject("config") ?: continue
                    val source = runCatching {
                        Model3DSource.valueOf(cfgJson.optString("source", Model3DSource.PRIMITIVE.name))
                    }.getOrDefault(Model3DSource.PRIMITIVE)
                    val primitive = runCatching {
                        Primitive3DShape.valueOf(cfgJson.optString("primitiveShape", Primitive3DShape.CUBE.name))
                    }.getOrDefault(Primitive3DShape.CUBE)
                    val libModel = runCatching {
                        Library3DModel.valueOf(cfgJson.optString("libraryModel", Library3DModel.ROCKET.name))
                    }.getOrDefault(Library3DModel.ROCKET)
                    val renderMode = runCatching {
                        RenderMode3D.valueOf(cfgJson.optString("renderMode", RenderMode3D.SHADED.name))
                    }.getOrDefault(RenderMode3D.SHADED)

                    val cfg = Model3DConfig(
                        source = source,
                        primitiveShape = primitive,
                        libraryModel = libModel,
                        importedUri = cfgJson.optString("importedUri").takeIf { it.isNotEmpty() },
                        importedFileName = cfgJson.optString("importedFileName").takeIf { it.isNotEmpty() },
                        extrudedText = cfgJson.optString("extrudedText", "MOTION 3D"),
                        imageUri = cfgJson.optString("imageUri").takeIf { it.isNotEmpty() },
                        textureMix = cfgJson.optDouble("textureMix", 0.85).toFloat(),
                        rotationX = cfgJson.optDouble("rotationX", 18.0).toFloat(),
                        rotationY = cfgJson.optDouble("rotationY", -28.0).toFloat(),
                        rotationZ = cfgJson.optDouble("rotationZ", 0.0).toFloat(),
                        depthZ = cfgJson.optDouble("depthZ", 0.0).toFloat(),
                        extrusionDepth = cfgJson.optDouble("extrusionDepth", 0.40).toFloat(),
                        modelScale = cfgJson.optDouble("modelScale", 1.0).toFloat(),
                        fovDegrees = cfgJson.optDouble("fovDegrees", 45.0).toFloat(),
                        materialColorHex = cfgJson.optLong("materialColorHex", 0xFF00E5FFL),
                        metallic = cfgJson.optDouble("metallic", 0.35).toFloat(),
                        lightAzimuthDeg = cfgJson.optDouble("lightAzimuthDeg", 40.0).toFloat(),
                        lightElevationDeg = cfgJson.optDouble("lightElevationDeg", 35.0).toFloat(),
                        renderMode = renderMode,
                        showEdges = cfgJson.optBoolean("showEdges", true)
                    )
                    add(
                        Saved3DCreation(
                            id = obj.optString("id", UUID.randomUUID().toString()),
                            name = obj.optString("name", defaultNameFor(cfg)),
                            config = cfg,
                            createdAt = obj.optLong("createdAt", 0L)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
