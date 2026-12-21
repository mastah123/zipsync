package com.zipsync.app.safety

/** Reads the project name written in common build files. */
object ProjectNames {
    val FILES = listOf("settings.gradle", "settings.gradle.kts", "package.json", "Cargo.toml", "src-tauri/Cargo.toml", "src-tauri/tauri.conf.json")

    private val gradle = Regex("""rootProject\.name\s*=\s*["']([^"']+)["']""")
    private val json = Regex(""""name"\s*:\s*"([^"]+)"""")
    private val product = Regex(""""productName"\s*:\s*"([^"]+)"""")
    private val toml = Regex("""(?m)^name\s*=\s*"([^"]+)"""")

    /** [read] returns the text of a file, or null when it does not exist. */
    fun declared(read: (String) -> String?): List<String> = FILES.mapNotNull { path ->
        val text = read(path) ?: return@mapNotNull null
        when {
            path.startsWith("settings.gradle") -> gradle.find(text)?.groupValues?.get(1)
            path.endsWith("tauri.conf.json") -> product.find(text)?.groupValues?.get(1)
            path.endsWith("package.json") -> json.find(text)?.groupValues?.get(1)
            else -> toml.find(text.substringAfter("[package]", ""))?.groupValues?.get(1)
        }
    }.distinct()
}
