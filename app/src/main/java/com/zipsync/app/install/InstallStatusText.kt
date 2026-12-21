package com.zipsync.app.install

/** Plain-language reasons for the result codes Android's installer reports. */
object InstallStatusText {
    const val SUCCESS = 0
    const val PENDING_USER_ACTION = -1

    /** Why an install failed, in one short sentence. */
    fun failure(status: Int, message: String?): String = when (status) {
        1 -> "Android could not install it.${detail(message)}"
        2 -> "Android blocked the install.${detail(message)}"
        3 -> "The install was cancelled."
        4 -> "The APK is not valid."
        5 -> "It conflicts with the installed app. The signing key may be different."
        6 -> "Not enough storage space."
        7 -> "The APK is not compatible with this phone."
        else -> "The install failed.${detail(message)}"
    }

    private fun detail(message: String?) = message?.takeIf { it.isNotBlank() }?.let { " $it" }.orEmpty()
}
