package com.custom.virtuallauncher

import android.content.Context
import android.os.Environment
import java.io.File
import java.io.FileOutputStream

class VirtualStorageManager(private val context: Context) {

    // Pasta isolada dentro do app (apagada no Reset)
    val virtualSandboxDir = File(context.filesDir, "virtual_env")

    // Pasta persistente no armazenamento real (mantida no Reset)
    val realPersistentDir = File(Environment.getExternalStorageDirectory(), "LauncherPersistente")

    fun initEnvironment() {
        if (!virtualSandboxDir.exists()) virtualSandboxDir.mkdirs()
        if (!realPersistentDir.exists()) realPersistentDir.mkdirs()
        deployPreinstalledApks()
    }

    // Extrai APKs da pasta assets/preinstall para o ambiente virtual
    private fun deployPreinstalledApks() {
        val assetManager = context.assets
        val files = assetManager.list("preinstall") ?: return

        for (filename in files) {
            if (filename.endsWith(".apk")) {
                val appFolderName = filename.removeSuffix(".apk")
                val appVirtualDir = File(virtualSandboxDir, appFolderName)
                val appCacheRealDir = File(realPersistentDir, "$appFolderName/cache_webview")

                if (!appVirtualDir.exists()) appVirtualDir.mkdirs()
                if (!appCacheRealDir.exists()) appCacheRealDir.mkdirs()

                val targetApk = File(appVirtualDir, filename)
                if (!targetApk.exists()) {
                    assetManager.open("preinstall/$filename").use { input ->
                        FileOutputStream(targetApk).use { output ->
                            input.copyTo(output)
                        }
                    }
                }
            }
        }
    }

    // Executa o reset apenas nos dados virtuais, preservando o cache real
    fun performSelectiveReset() {
        if (virtualSandboxDir.exists()) {
            virtualSandboxDir.deleteRecursively()
        }
        // Recria o ambiente limpo e reimplanta os APKs pré-determinados
        initEnvironment()
    }

    fun getVirtualApks(): List<File> {
        val list = mutableListOf<File>()
        virtualSandboxDir.listFiles()?.forEach { folder ->
            folder.listFiles()?.filter { it.extension == "apk" }?.let { list.addAll(it) }
        }
        return list
    }
}
