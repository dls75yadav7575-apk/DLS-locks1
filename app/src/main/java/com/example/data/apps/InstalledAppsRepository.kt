package com.example.data.apps

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.data.model.InstalledAppItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Discovers real launchable installed apps via Android PackageManager using the
 * declarative <queries> intent filter in AndroidManifest.xml (no QUERY_ALL_PACKAGES needed).
 */
class InstalledAppsRepository(context: Context) {

    private val appContext = context.applicationContext
    private val packageManager: PackageManager = appContext.packageManager
    private val ownPackage: String = appContext.packageName

    suspend fun loadInstalledApps(): List<InstalledAppItem> = withContext(Dispatchers.IO) {
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.queryIntentActivities(
                launcherIntent,
                PackageManager.ResolveInfoFlags.of(0)
            )
        } else {
            @Suppress("DEPRECATION")
            packageManager.queryIntentActivities(launcherIntent, 0)
        }

        val seenPackages = mutableSetOf<String>()
        val items = mutableListOf<InstalledAppItem>()

        for (resolveInfo in resolveInfos) {
            val activityInfo = resolveInfo.activityInfo ?: continue
            val pkg = activityInfo.packageName ?: continue
            if (pkg == ownPackage || !seenPackages.add(pkg)) continue

            val label = resolveInfo.loadLabel(packageManager)?.toString()?.trim().orEmpty()
                .ifEmpty { pkg }

            val packageInfo = try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    packageManager.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
                } else {
                    @Suppress("DEPRECATION")
                    packageManager.getPackageInfo(pkg, 0)
                }
            } catch (_: PackageManager.NameNotFoundException) {
                null
            }

            val flags = activityInfo.applicationInfo?.flags ?: 0
            val isSystem = (flags and ApplicationInfo.FLAG_SYSTEM) != 0 &&
                (flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) == 0

            val icon = try {
                resolveInfo.loadIcon(packageManager)?.toSafeImageBitmap(ICON_SIZE_PX)
            } catch (_: Exception) {
                null
            }

            items.add(
                InstalledAppItem(
                    label = label,
                    packageName = pkg,
                    versionName = packageInfo?.versionName?.takeIf { it.isNotBlank() } ?: "1.0",
                    isSystemApp = isSystem,
                    iconBitmap = icon
                )
            )
        }

        items.sortedWith(compareBy<InstalledAppItem> { it.isSystemApp }.thenBy { it.label.lowercase() })
    }

    fun getAppLabel(packageName: String): String {
        return try {
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.getApplicationInfo(
                    packageName,
                    PackageManager.ApplicationInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                packageManager.getApplicationInfo(packageName, 0)
            }
            packageManager.getApplicationLabel(info).toString().ifBlank { packageName }
        } catch (_: PackageManager.NameNotFoundException) {
            packageName
        }
    }

    fun getAppIconBitmap(packageName: String): ImageBitmap? {
        return try {
            packageManager.getApplicationIcon(packageName).toSafeImageBitmap(ICON_LARGE_SIZE_PX)
        } catch (_: Exception) {
            null
        }
    }

    private fun Drawable.toSafeImageBitmap(targetSizePx: Int): ImageBitmap {
        if (this is BitmapDrawable && bitmap != null && !bitmap.isRecycled) {
            val scaled = if (bitmap.width != targetSizePx || bitmap.height != targetSizePx) {
                Bitmap.createScaledBitmap(bitmap, targetSizePx, targetSizePx, true)
            } else {
                bitmap
            }
            return scaled.asImageBitmap()
        }
        val bitmap = Bitmap.createBitmap(targetSizePx, targetSizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        setBounds(0, 0, canvas.width, canvas.height)
        draw(canvas)
        return bitmap.asImageBitmap()
    }

    companion object {
        private const val ICON_SIZE_PX = 96
        private const val ICON_LARGE_SIZE_PX = 160
    }
}
