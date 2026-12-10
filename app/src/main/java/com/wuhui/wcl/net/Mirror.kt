package com.wuhui.wcl.net

/**
 * 下载源镜像（从零实现）。
 * 将 Mojang 官方域名映射到 BMCLAPI 镜像，提升大陆访问速度。
 */
object Mirror {

    private const val BMCLAPI = "https://bmclapi2.bangbang93.com"

    /** 版本清单地址。 */
    const val VERSION_MANIFEST = "$BMCLAPI/mc/game/version_manifest_v2.json"

    /**
     * 将任意 Mojang 下载地址映射到镜像。
     */
    fun map(url: String): String = url
        .replace("https://launchermeta.mojang.com", BMCLAPI)
        .replace("https://piston-meta.mojang.com", BMCLAPI)
        .replace("https://piston-data.mojang.com", BMCLAPI)
        .replace("https://libraries.minecraft.net", "$BMCLAPI/maven")
        .replace("https://resources.download.minecraft.net", "$BMCLAPI/assets")

    /** 资源文件地址（hash 前两位 + 完整 hash）。 */
    fun assetUrl(hash: String): String = "$BMCLAPI/assets/${hash.substring(0, 2)}/$hash"
}
