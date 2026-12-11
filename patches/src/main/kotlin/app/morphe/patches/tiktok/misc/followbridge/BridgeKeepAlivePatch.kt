package app.morphe.patches.tiktok.misc.followbridge

import app.morphe.patcher.patch.resourcePatch
import org.w3c.dom.Element

private const val BRIDGE_SERVICE = "app.morphe.extension.tiktok.followbridge.BridgeService"

/**
 * Declares the bridge's foreground service in the patched app's manifest.
 *
 * <p>ColorOS caps how many apps can be locked in recents, and that cap is what used to decide
 * whether the bridge survived the app leaving the foreground. A foreground service is exempt from
 * it, so the process stays resident with a low-importance ongoing notification and the localhost
 * bridge keeps answering. The service class itself ships in the extension dex.
 */
internal val tiktokBridgeKeepAlivePatch = resourcePatch(
    name = "TikTok bridge keep-alive",
    description = "Keeps the localhost bridge running in the background with a foreground service.",
) {
    compatibleWith(*app.morphe.patches.shared.compat.AppCompatibilities.tiktokAndLite())

    execute {
        document("AndroidManifest.xml").use { doc ->
            val application = doc.getElementsByTagName("application").item(0) as? Element
                ?: error("AndroidManifest.xml has no <application>")

            val services = doc.getElementsByTagName("service")
            for (i in 0 until services.length) {
                val existing = services.item(i) as? Element ?: continue
                if (existing.getAttribute("android:name") == BRIDGE_SERVICE) return@use
            }

            val service = doc.createElement("service")
            service.setAttribute("android:name", BRIDGE_SERVICE)
            service.setAttribute("android:exported", "false")
            service.setAttribute("android:foregroundServiceType", "dataSync")
            service.setAttribute("android:stopWithTask", "false")
            application.appendChild(service)
        }
    }
}
