package com.example.sync

import android.content.Context
import android.database.ContentObserver
import android.net.Uri
import android.os.Build
import android.os.FileObserver
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/**
 * Recursive FileObserver for the linked Sync Folder + MediaStore ContentObserver
 * to achieve near real-time Two-Way Sync with Phone Manager and external file changes.
 */
class WorkspaceFileObserverManager(
    private val context: Context,
    private val scope: CoroutineScope,
    private val onWorkspaceChanged: suspend () -> Unit,
    private val onExternalMediaChanged: suspend () -> Unit
) {
    private val watchers = ConcurrentHashMap<String, FileObserver>()
    private var currentRootPath: String? = null
    private var mediaObserver: ContentObserver? = null
    private var workspaceDebounceJob: Job? = null
    private var mediaDebounceJob: Job? = null

    fun activeWatchCount(): Int = watchers.size

    @Synchronized
    fun start(workspaceRootPath: String?) {
        registerMediaContentObserverIfNeeded()
        val normalizedRoot = workspaceRootPath?.takeIf { it.isNotBlank() }?.let {
            runCatching { File(it).canonicalPath }.getOrDefault(it)
        }
        if (normalizedRoot == currentRootPath && (normalizedRoot == null || watchers.isNotEmpty())) {
            return
        }
        stopFileObservers()
        currentRootPath = normalizedRoot
        if (normalizedRoot != null) {
            val rootDir = File(normalizedRoot)
            if (rootDir.exists() && rootDir.isDirectory && rootDir.canRead()) {
                attachRecursive(rootDir)
            }
        }
    }

    @Synchronized
    fun stop() {
        workspaceDebounceJob?.cancel()
        workspaceDebounceJob = null
        mediaDebounceJob?.cancel()
        mediaDebounceJob = null
        stopFileObservers()
        currentRootPath = null
        mediaObserver?.let { obs ->
            runCatching { context.contentResolver.unregisterContentObserver(obs) }
        }
        mediaObserver = null
    }

    private fun registerMediaContentObserverIfNeeded() {
        if (mediaObserver != null) return
        val handler = Handler(Looper.getMainLooper())
        val observer = object : ContentObserver(handler) {
            override fun onChange(selfChange: Boolean) {
                super.onChange(selfChange)
                scheduleExternalMediaRefresh()
            }

            override fun onChange(selfChange: Boolean, uri: Uri?) {
                super.onChange(selfChange, uri)
                scheduleExternalMediaRefresh()
            }
        }
        runCatching {
            context.contentResolver.registerContentObserver(
                MediaStore.Files.getContentUri("external"),
                true,
                observer
            )
            mediaObserver = observer
        }
    }

    private fun stopFileObservers() {
        watchers.values.forEach { observer ->
            runCatching { observer.stopWatching() }
        }
        watchers.clear()
    }

    private fun attachRecursive(rootDir: File) {
        runCatching {
            val stack = ArrayDeque<File>()
            stack.add(rootDir)
            var guard = 0
            while (stack.isNotEmpty() && guard < 512) {
                val dir = stack.removeFirst()
                if (!dir.exists() || !dir.isDirectory || shouldIgnoreName(dir.name)) continue
                guard++
                attachSingleDirectory(dir)
                dir.listFiles()?.forEach { child ->
                    if (child.isDirectory && !shouldIgnoreName(child.name)) {
                        stack.add(child)
                    }
                }
            }
        }
    }

    private fun attachSingleDirectory(dir: File) {
        val canonical = runCatching { dir.canonicalPath }.getOrDefault(dir.absolutePath)
        if (watchers.containsKey(canonical)) return
        val mask = FileObserver.CLOSE_WRITE or
            FileObserver.CREATE or
            FileObserver.DELETE or
            FileObserver.MOVED_FROM or
            FileObserver.MOVED_TO or
            FileObserver.DELETE_SELF or
            FileObserver.MOVE_SELF

        val observer = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            object : FileObserver(dir, mask) {
                override fun onEvent(event: Int, path: String?) {
                    handleFsEvent(canonical, event, path)
                }
            }
        } else {
            @Suppress("DEPRECATION")
            object : FileObserver(canonical, mask) {
                override fun onEvent(event: Int, path: String?) {
                    handleFsEvent(canonical, event, path)
                }
            }
        }
        runCatching {
            observer.startWatching()
            watchers[canonical] = observer
        }
    }

    private fun handleFsEvent(dirPath: String, event: Int, relativePath: String?) {
        val cleanFlags = event and FileObserver.ALL_EVENTS
        if (cleanFlags == 0) return

        if ((cleanFlags and (FileObserver.DELETE_SELF or FileObserver.MOVE_SELF)) != 0) {
            watchers.remove(dirPath)?.let { runCatching { it.stopWatching() } }
            scheduleWorkspaceSync()
            return
        }

        val name = relativePath?.trim()?.takeIf { it.isNotBlank() } ?: return
        if (shouldIgnoreName(name) || isIgnoredTempFile(name)) return

        val target = File(dirPath, name)
        if ((cleanFlags and (FileObserver.CREATE or FileObserver.MOVED_TO)) != 0 && target.isDirectory) {
            attachRecursive(target)
        } else if ((cleanFlags and (FileObserver.DELETE or FileObserver.MOVED_FROM)) != 0) {
            watchers.remove(target.absolutePath)?.let { runCatching { it.stopWatching() } }
        }

        if (target.isDirectory || isRelevantDocumentName(name) ||
            (cleanFlags and (FileObserver.DELETE or FileObserver.MOVED_FROM)) != 0
        ) {
            scheduleWorkspaceSync()
        }
    }

    private fun scheduleWorkspaceSync() {
        workspaceDebounceJob?.cancel()
        workspaceDebounceJob = scope.launch(Dispatchers.IO) {
            delay(650L)
            runCatching { onWorkspaceChanged() }
        }
    }

    private fun scheduleExternalMediaRefresh() {
        mediaDebounceJob?.cancel()
        mediaDebounceJob = scope.launch(Dispatchers.IO) {
            delay(900L)
            runCatching { onExternalMediaChanged() }
        }
    }

    private fun shouldIgnoreName(name: String): Boolean {
        return name.startsWith(".") || name.equals(".AppTrash", ignoreCase = true)
    }

    private fun isIgnoredTempFile(name: String): Boolean {
        val lower = name.lowercase()
        return lower.endsWith(".tmp") || lower.endsWith(".bak") || lower.endsWith(".part")
    }

    private fun isRelevantDocumentName(name: String): Boolean {
        val lower = name.lowercase()
        return lower.endsWith(".pdf") ||
            lower.endsWith(".slate") ||
            lower.endsWith(".png") ||
            lower.endsWith(".jpg") ||
            lower.endsWith(".jpeg")
    }
}
