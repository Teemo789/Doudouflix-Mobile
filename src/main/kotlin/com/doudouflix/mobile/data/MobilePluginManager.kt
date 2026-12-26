package com.doudouflix.mobile.data

import android.content.Context
import android.content.res.AssetManager
import android.content.res.Resources
import android.util.Log
import com.lagradost.cloudstream3.APIHolder
import com.lagradost.cloudstream3.MainAPI
import com.lagradost.cloudstream3.actions.VideoClickActionHolder
import com.lagradost.cloudstream3.mapper
import com.lagradost.cloudstream3.plugins.BasePlugin
import com.lagradost.cloudstream3.plugins.Plugin
import com.lagradost.cloudstream3.utils.extractorApis
import dalvik.system.PathClassLoader
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.util.concurrent.ConcurrentHashMap

data class PluginStatus(
    val internalName: String,
    val name: String,
    val loaded: Boolean,
    val error: String? = null,
)

object MobilePluginManager {
    private const val TAG = "MobilePluginManager"

    private val plugins = LinkedHashMap<String, BasePlugin>()
    private val loaders = LinkedHashMap<String, PathClassLoader>()
    private val lock = Any()

    private val _statuses = MutableStateFlow<Map<String, PluginStatus>>(emptyMap())
    val statuses: StateFlow<Map<String, PluginStatus>> = _statuses.asStateFlow()

    private val _providersVersion = MutableStateFlow(0)
    val providersVersion: StateFlow<Int> = _providersVersion.asStateFlow()

    private val loading = ConcurrentHashMap.newKeySet<String>()

    fun loadInstalled(context: Context) {
        val list = RepositoryManager.installed.value.filter { it.enabled }
        list.forEach { ext ->
            runCatching { loadExtension(context, ext) }
        }
    }

    fun loadExtension(context: Context, ext: InstalledExtension): Result<Unit> {
        if (ext.internalName in loading) return Result.success(Unit)
        synchronized(lock) {
            if (plugins.containsKey(ext.internalName)) return Result.success(Unit)
        }
        loading.add(ext.internalName)
        return try {
            val file = File(ext.filePath)
            if (!file.isFile) {
                throw IllegalStateException("Fichier extension introuvable : ${file.name}")
            }
            try {
                file.setReadOnly()
            } catch (_: Throwable) {
            }
            val parent = context.classLoader ?: javaClass.classLoader
            val loader = PathClassLoader(file.absolutePath, parent)
            val manifestText = loader.getResourceAsStream("manifest.json")
                ?.bufferedReader()
                ?.use { it.readText() }
                ?: throw IllegalStateException("manifest.json introuvable dans ${file.name}")
            val manifest = mapper.readValue(manifestText, BasePlugin.Manifest::class.java)
            val className = manifest.pluginClassName
                ?: throw IllegalStateException("pluginClassName manquant dans ${file.name}")
            val pluginClass = loader.loadClass(className)
            val pluginInstance = pluginClass.getDeclaredConstructor().newInstance() as BasePlugin
            pluginInstance.filename = file.absolutePath
            synchronized(lock) {
                plugins[ext.internalName] = pluginInstance
                loaders[ext.internalName] = loader
            }
            if (manifest.requiresResources) {
                runCatching {
                    val assets = AssetManager::class.java.getDeclaredConstructor().newInstance()
                    val addAssetPath = AssetManager::class.java.getMethod("addAssetPath", String::class.java)
                    addAssetPath.invoke(assets, file.absolutePath)
                    @Suppress("DEPRECATION")
                    (pluginInstance as? Plugin)?.resources = Resources(
                        assets,
                        context.resources.displayMetrics,
                        context.resources.configuration,
                    )
                }
            }
            if (pluginInstance is Plugin) {
                pluginInstance.load(context)
            } else {
                pluginInstance.load()
            }
            runCatching { APIHolder.initAll() }
            _statuses.value = _statuses.value + (
                ext.internalName to PluginStatus(
                    internalName = ext.internalName,
                    name = manifest.name ?: ext.name,
                    loaded = true,
                )
                )
            _providersVersion.value = _providersVersion.value + 1
            Log.i(TAG, "Loaded extension ${ext.internalName} (${manifest.name})")
            Result.success(Unit)
        } catch (t: Throwable) {
            Log.e(TAG, "Failed to load ${ext.internalName}: ${t.message}", t)
            synchronized(lock) {
                plugins.remove(ext.internalName)
                loaders.remove(ext.internalName)
            }
            cleanupApis(ext.filePath)
            val message = "${t.javaClass.simpleName}: ${t.message ?: "erreur inconnue"}"
            _statuses.value = _statuses.value + (
                ext.internalName to PluginStatus(
                    internalName = ext.internalName,
                    name = ext.name,
                    loaded = false,
                    error = message,
                )
                )
            Result.failure(t)
        } finally {
            loading.remove(ext.internalName)
        }
    }

    fun unload(internalName: String) {
        val plugin = synchronized(lock) {
            val removed = plugins.remove(internalName)
            loaders.remove(internalName)
            removed
        } ?: return
        runCatching { plugin.beforeUnload() }
        cleanupApis(plugin.filename ?: "")
        _statuses.value = _statuses.value - internalName
        _providersVersion.value = _providersVersion.value + 1
    }

    private fun cleanupApis(pluginPath: String) {
        if (pluginPath.isBlank()) return
        runCatching {
            val apiList = APIHolder.apis
            val registered = apiList.withLock { apiList.toList() }
            registered.filter { it.sourcePlugin == pluginPath }.forEach { APIHolder.removePluginMapping(it) }
            val providerList = APIHolder.allProviders
            providerList.withLock {
                providerList.removeAll { it.sourcePlugin == pluginPath }
            }
            val extractorList = extractorApis
            extractorList.withLock {
                extractorList.removeAll { it.sourcePlugin == pluginPath }
            }
            val actionList = VideoClickActionHolder.allVideoClickActions
            actionList.withLock {
                actionList.removeAll { it.sourcePlugin == pluginPath }
            }
        }
    }

    fun providers(): List<MainAPI> = runCatching {
        val providerList = APIHolder.allProviders
        providerList.withLock {
            providerList.toList()
                .filter { it.name.isNotBlank() && it.name != "NONE" }
                .distinctBy { it.name }
        }
    }.getOrDefault(emptyList())

    fun provider(name: String): MainAPI? =
        providers().firstOrNull { it.name == name }

    fun isLoaded(internalName: String): Boolean = synchronized(lock) {
        plugins.containsKey(internalName)
    }
}
