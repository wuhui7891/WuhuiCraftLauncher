package com.wuhui.wcl.net

/**
 * 下载源镜像（从零实现）。
 * 将 Mojang 官方域名映射到 BMCLAPI 镜像，提升大陆访问速度。
 * 可通过 [useMirror] 切换官方源 / 镜像源。
 */
object Mirror {

    private const val BMCLAPI = "https://bmclapi2.bangbang93.com"

    /** 是否使用镜像（全局开关，启动时从设置读取，设置页可切换）。 */
    @Volatile
    var useMirror: Boolean = true

    /** 版本清单地址。 */
    fun versionManifest(): String =
        if (useMirror) "$BMCLAPI/mc/game/version_manifest_v2.json"
        else "https://launchermeta.mojang.com/mc/game/version_manifest_v2.json"

    /**
     * 将任意 Mojang 下载地址映射到当前源（镜像或官方）。
     */
    fun map(url: String): String = if (useMirror) {
        url
            .replace("https://launchermeta.mojang.com", BMCLAPI)
            .replace("https://piston-meta.mojang.com", BMCLAPI)
            .replace("https://piston-data.mojang.com", BMCLAPI)
            .replace("https://libraries.minecraft.net", "$BMCLAPI/maven")
            .replace("https://resources.download.minecraft.net", "$BMCLAPI/assets")
    } else {
        url
    }

    /** 资源文件地址（hash 前两位 + 完整 hash）。 */
    fun assetUrl(hash: String): String =
        if (useMirror) "$BMCLAPI/assets/${hash.substring(0, 2)}/$hash"
        else "https://resources.download.minecraft.net/${hash.substring(0, 2)}/$hash"
}
