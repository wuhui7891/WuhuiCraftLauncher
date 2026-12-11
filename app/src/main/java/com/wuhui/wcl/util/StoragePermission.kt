package com.wuhui.wcl.util

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.core.content.ContextCompat
import java.io.File

/**
 * 存储权限工具（从零实现）。
 *
 * 本应用 targetSdk=28，采用传统外部存储模型：
 *  - Android 6~10：申请 READ/WRITE_EXTERNAL_STORAGE 运行时权限即可
 *  - Android 11+：targetSdk<=29 + requestLegacyExternalStorage 仍可读写公共目录，
 *    但仍需要 WRITE_EXTERNAL_STORAGE；个别机型需「所有文件访问权限」兜底
 */
object StoragePermission {

    val requiredPermissions: Array<String> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        // Android 13+ 读媒体权限对目录读写无帮助，但声明 WRITE 仍有 legacy 效果
        arrayOf(Manifest.permission.WRITE_EXTERNAL_STORAGE, Manifest.permission.READ_EXTERNAL_STORAGE)
    } else {
        arrayOf(Manifest.permission.WRITE_EXTERNAL_STORAGE, Manifest.permission.READ_EXTERNAL_STORAGE)
    }

    /** 运行时权限是否已授予。 */
    fun hasRuntimePermission(context: Context): Boolean =
        requiredPermissions.all {
            ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
        }

    /**
     * 实测能否写外部存储（最可靠，避免权限声明与实际可用性不一致）。
     */
    fun canWriteExternal(): Boolean {
        val base = Environment.getExternalStorageDirectory() ?: return false
        return try {
            val dir = File(base, "games")
            if (!dir.exists()) dir.mkdirs()
            val probe = File(dir, ".wcl_write_test")
            probe.writeText("ok")
            val ok = probe.readText() == "ok"
            probe.delete()
            ok
        } catch (e: Exception) {
            false
        }
    }

    /** 综合判断：已授权且可写。 */
    fun isGranted(context: Context): Boolean =
        hasRuntimePermission(context) && canWriteExternal()

    /** 是否有「所有文件访问权限」（Android 11+）。 */
    fun isAllFilesGranted(): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && Environment.isExternalStorageManager()

    /** 打开系统「所有文件访问权限」设置页（兜底方案）。 */
    fun openAllFilesSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching {
                context.startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                        Uri.parse("package:${context.packageName}"),
                    )
                )
            }
        }
    }
}
