package com.custom.virtuallauncher

import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AppCompatActivity

data class AppItem(
    val name: String,
    val packageName: String,
    val icon: Drawable,
    val isVirtual: Boolean,
    val apkPath: String? = null
)

class MainActivity : AppCompatActivity() {

    private lateinit var storageManager: VirtualStorageManager
    private lateinit var gridApps: GridView
    private lateinit var txtStatus: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        gridApps = findViewById(R.id.gridApps)
        txtStatus = findViewById(R.id.txtStatus)
        val btnReset: Button = findViewById(R.id.btnResetVirtual)

        checkStoragePermission()

        storageManager = VirtualStorageManager(this)
        storageManager.initEnvironment()

        btnReset.setOnClickListener {
            storageManager.performSelectiveReset()
            loadApps()
            txtStatus.text = "Status: Reset virtual concluído. Cache real preservado."
            Toast.makeText(this, "Ambiente virtual resetado!", Toast.LENGTH_SHORT).show()
        }

        loadApps()
    }

    private fun checkStoragePermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            if (!Environment.isExternalStorageManager()) {
                val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION)
                intent.data = Uri.parse("package:$packageName")
                startActivity(intent)
            }
        }
    }

    private fun loadApps() {
        val items = mutableListOf<AppItem>()
        val pm = packageManager

        // 1. Carrega APKs pré-determinados do ambiente virtual
        for (apkFile in storageManager.getVirtualApks()) {
            val pkgInfo = pm.getPackageArchiveInfo(apkFile.absolutePath, 0)
            if (pkgInfo != null) {
                pkgInfo.applicationInfo.sourceDir = apkFile.absolutePath
                pkgInfo.applicationInfo.publicSourceDir = apkFile.absolutePath
                val label = pkgInfo.applicationInfo.loadLabel(pm).toString() + " (V)"
                val icon = pkgInfo.applicationInfo.loadIcon(pm)
                items.add(AppItem(label, pkgInfo.packageName, icon, true, apkFile.absolutePath))
            }
        }

        // 2. Carrega apps instalados no ambiente real
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val realApps = pm.queryIntentActivities(mainIntent, 0)
        for (resolveInfo in realApps) {
            val pkgName = resolveInfo.activityInfo.packageName
            if (pkgName != packageName) {
                val label = resolveInfo.loadLabel(pm).toString()
                val icon = resolveInfo.loadIcon(pm)
                items.add(AppItem(label, pkgName, icon, false))
            }
        }

        gridApps.adapter = object : BaseAdapter() {
            override fun getCount() = items.size
            override fun getItem(position: Int) = items[position]
            override fun getItemId(position: Int) = position.toLong()

            override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
                val item = items[position]
                val layout = LinearLayout(this@MainActivity).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    setPadding(8, 8, 8, 8)
                }

                val imageView = ImageView(this@MainActivity).apply {
                    layoutParams = LinearLayout.LayoutParams(120, 120)
                    setImageDrawable(item.icon)
                }

                val textView = TextView(this@MainActivity).apply {
                    text = item.name
                    setTextColor(if (item.isVirtual) Color.CYAN else Color.WHITE)
                    textSize = 11f
                    gravity = Gravity.CENTER
maxLines = 2
}
layout.addView(imageView)
layout.addView(textView)
return layout
}
}
gridApps.setOnItemClickListener { _, _, position, _ ->
val selected = items[position]
if (selected.isVirtual) {
// Ponto de entrada para disparar o motor virtual (SpaceCore / MultiSpace)
txtStatus.text = "Iniciando ${selected.name} | Cache em: ${storageManager.realPersistentDir.absolutePath}"
Toast.makeText(this, "Abrindo no contêiner virtual: ${selected.packageName}", Toast.LENGTH_SHORT).show()
} else {
val launchIntent = pm.getLaunchIntentForPackage(selected.packageName)
if (launchIntent != null) startActivity(launchIntent)
}
}
}
}
