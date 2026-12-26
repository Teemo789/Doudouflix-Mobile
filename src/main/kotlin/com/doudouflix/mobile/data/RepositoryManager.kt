package com.doudouflix.mobile.data

import com.lagradost.cloudstream3.CloudStreamApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import java.io.File
import java.security.MessageDigest
import java.util.Locale

@Serializable
data class RepoManifest(
    val name: String = "",
    val description: String = "",
    val iconUrl: String? = null,
    val manifestVersion: Int = 1,
    val pluginLists: List<String> = emptyList(),
)

@Serializable
data class SitePlugin(
    val url: String = "",
    val status: Int = 1,
    val version: Int = 1,
    val apiVersion: Int = 1,
    val name: String = "",
    val internalName: String = "",
    val authors: List<String> = emptyList(),
    val description: String? = null,
    val repositoryUrl: String? = null,
    val tvTypes: List<String>? = null,
    val language: String? = null,
    val iconUrl: String? = null,
    val fileSize: Long? = null,
    val fileHash: String? = null,
)

data class RepoPlugin(
    val repo: RepoConfig,
    val manifest: RepoManifest,
    val plugin: SitePlugin,
)

object RepositoryManager {
    private const val KEY_REPOS = "extensions_repositories_v1"
    private const val KEY_INSTALLED = "extensions_installed_v1"
    private const val DEFAULT_REPO_URL =
        "https://raw.githubusercontent.com/Abodabodd/re-3arabi/refs/heads/main/repo.json"

    private val _repositories = MutableStateFlow<List<RepoConfig>>(emptyList())
    val repositories: StateFlow<List<RepoConfig>> = _repositories.asStateFlow()

    private val _installed = MutableStateFlow<List<InstalledExtension>>(emptyList())
    val installed: StateFlow<List<InstalledExtension>> = _installed.asStateFlow()

    private val _catalog = MutableStateFlow<List<RepoPlugin>>(emptyList())
    val catalog: StateFlow<List<RepoPlugin>> = _catalog.asStateFlow()

    private val _syncing = MutableStateFlow(false)
    val syncing: StateFlow<Boolean> = _syncing.asStateFlow()

    private val _status = MutableStateFlow("")
    val status: StateFlow<String> = _status.asStateFlow()

    private val _installing = MutableStateFlow<Set<String>>(emptySet())
    val installing: StateFlow<Set<String>> = _installing.asStateFlow()

    fun init() {
        val savedRepos = MobilePrefs.getJson(KEY_REPOS, emptyList<RepoConfig>())
        _repositories.value = if (savedRepos.isEmpty()) {
            listOf(
                RepoConfig(
                    name = "3rabi عربي",
                    url = DEFAULT_REPO_URL,
                    description = "Dépôt d'extensions arabes (Anime3rb, Aflaam, Akwam, WeCima...)",
                ),
            )
        } else {
            savedRepos
        }
        saveRepositories()
        _installed.value = MobilePrefs.getJson(KEY_INSTALLED, emptyList<InstalledExtension>())
    }

    private fun saveRepositories() {
        MobilePrefs.putJson(KEY_REPOS, _repositories.value)
    }

    private fun saveInstalled() {
        MobilePrefs.putJson(KEY_INSTALLED, _installed.value)
    }

    fun installedFor(internalName: String): InstalledExtension? =
        _installed.value.firstOrNull { it.internalName == internalName }

    suspend fun addRepository(rawUrl: String): Result<RepoConfig> = withContext(Dispatchers.IO) {
        var url = rawUrl.trim()
        if (url.isBlank()) return@withContext Result.failure(IllegalArgumentException("URL vide"))
        if (url.startsWith("cloudstreamrepo://")) {
            url = "https://${url.removePrefix("cloudstreamrepo://")}"
        } else if (url.startsWith("https://cs.repo/")) {
            url = "https://" + url.removePrefix("https://cs.repo/")
        } else if (!url.startsWith("http://") && !url.startsWith("https://")) {
            url = "https://$url"
        }
        if (_repositories.value.any { it.url.equals(url, ignoreCase = true) }) {
            return@withContext Result.failure(IllegalArgumentException("Dépôt déjà présent"))
        }
        val text = MobileHttp.getText(url) ?: return@withContext Result.failure(IllegalArgumentException("Dépôt inaccessible"))
        val manifest = runCatching { MobilePrefs.json.decodeFromString<RepoManifest>(text) }
            .getOrElse { return@withContext Result.failure(it) }
        val config = RepoConfig(
            name = manifest.name.ifBlank { url.substringAfterLast('/').ifBlank { "Dépôt" } },
            url = url,
            iconUrl = manifest.iconUrl,
            description = manifest.description,
        )
        _repositories.value = _repositories.value + config
        saveRepositories()
        Result.success(config)
    }

    fun removeRepository(url: String) {
        _repositories.value = _repositories.value.filterNot { it.url.equals(url, ignoreCase = true) }
        saveRepositories()
        _catalog.value = _catalog.value.filterNot { it.repo.url.equals(url, ignoreCase = true) }
    }

    suspend fun syncCatalog() = withContext(Dispatchers.IO) {
        if (_syncing.value) return@withContext
        _syncing.value = true
        _status.value = "Synchronisation des dépôts..."
        try {
            val entries = coroutineScope {
                _repositories.value.map { repo ->
                    async {
                        runCatching {
                            val manifestText = MobileHttp.getText(repo.url)
                                ?: return@runCatching emptyList<RepoPlugin>()
                            val manifest = MobilePrefs.json.decodeFromString<RepoManifest>(manifestText)
                            val plugins = manifest.pluginLists.flatMap { listUrl ->
                                runCatching {
                                    val listText = MobileHttp.getText(listUrl) ?: return@runCatching emptyList()
                                    MobilePrefs.json.decodeFromString<List<SitePlugin>>(listText)
                                }.getOrDefault(emptyList())
                            }
                            plugins
                                .filter { it.url.isNotBlank() && it.internalName.isNotBlank() }
                                .distinctBy { it.internalName }
                                .map { RepoPlugin(repo, manifest, it) }
                        }.getOrDefault(emptyList())
                    }
                }.awaitAll().flatten()
            }
            _catalog.value = entries
                .distinctBy { it.plugin.internalName.lowercase(Locale.ROOT) }
                .sortedBy { it.plugin.name.lowercase(Locale.ROOT) }
            _status.value = "${_catalog.value.size} extensions disponibles"
        } catch (t: Throwable) {
            _status.value = "Erreur dépôts : ${t.message ?: "inconnue"}"
        } finally {
            _syncing.value = false
        }
    }

    suspend fun installExtension(entry: RepoPlugin): Result<InstalledExtension> = withContext(Dispatchers.IO) {
        val key = entry.plugin.internalName
        if (key in _installing.value) {
            return@withContext Result.failure(IllegalStateException("Installation déjà en cours"))
        }
        _installing.value = _installing.value + key
        try {
            val context = CloudStreamApp.context ?: error("Contexte indisponible")
            val bytes = MobileHttp.getBytes(entry.plugin.url)
                ?: error("Téléchargement impossible (${entry.plugin.name})")
            if (!entry.plugin.fileHash.isNullOrBlank()) {
                val actual = "sha256-" + sha256Hex(bytes)
                if (!actual.equals(entry.plugin.fileHash, ignoreCase = true)) {
                    error("Hash invalide pour ${entry.plugin.name}")
                }
            }
            val repoHash = sha256Hex(entry.repo.url.toByteArray()).take(12)
            val dir = File(context.filesDir, "extensions/$repoHash").apply { mkdirs() }
            val safeName = entry.plugin.internalName.replace(Regex("""[^A-Za-z0-9._-]"""), "_")
            val target = File(dir, "$safeName.cs3")
            val tmp = File(dir, "$safeName.cs3.tmp")
            tmp.writeBytes(bytes)
            if (target.exists()) target.delete()
            if (!tmp.renameTo(target)) {
                target.writeBytes(bytes)
                tmp.delete()
            }
            val installed = InstalledExtension(
                internalName = entry.plugin.internalName,
                name = entry.plugin.name.ifBlank { entry.plugin.internalName },
                version = entry.plugin.version,
                filePath = target.absolutePath,
                repoUrl = entry.repo.url,
                iconUrl = entry.plugin.iconUrl,
                description = entry.plugin.description,
                language = entry.plugin.language,
                enabled = true,
            )
            MobilePluginManager.unload(installed.internalName)
            _installed.value = _installed.value.filterNot {
                it.internalName == installed.internalName
            } + installed
            saveInstalled()
            MobilePluginManager.loadExtension(context, installed)
            Result.success(installed)
        } catch (t: Throwable) {
            Result.failure(t)
        } finally {
            _installing.value = _installing.value - key
        }
    }

    fun uninstallExtension(internalName: String) {
        val existing = installedFor(internalName) ?: return
        MobilePluginManager.unload(internalName)
        runCatching { File(existing.filePath).delete() }
        _installed.value = _installed.value.filterNot { it.internalName == internalName }
        saveInstalled()
    }

    fun setExtensionEnabled(internalName: String, enabled: Boolean) {
        val context = CloudStreamApp.context ?: return
        val existing = installedFor(internalName) ?: return
        val updated = existing.copy(enabled = enabled)
        _installed.value = _installed.value.map {
            if (it.internalName == internalName) updated else it
        }
        saveInstalled()
        if (enabled) {
            MobilePluginManager.loadExtension(context, updated)
        } else {
            MobilePluginManager.unload(internalName)
        }
    }

    fun isUpdateAvailable(entry: RepoPlugin): Boolean {
        val installed = installedFor(entry.plugin.internalName) ?: return false
        return entry.plugin.version > installed.version
    }

    private fun sha256Hex(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
}
