package org.rsmod.game.ui

public enum class ClientPlatform(public val columnValue: String, public val metricId: Int) {
    DESKTOP("desktop", 1),
    BROWSER("browser", 2),
    MOBILE("mobile", 3);

    public val isMobile: Boolean
        get() = this == MOBILE

    public companion object {
        /** What the browser client puts in front of its os in `deviceName`. */
        public const val WEB_PREFIX: String = "web:"
        public const val WEB_MOBILE_PREFIX: String = "web-mobile:"

        /**
         * The browser build logs in with the desktop client type and is told apart by the
         * `deviceName` it reports: it prefixes its os with [WEB_PREFIX] or [WEB_MOBILE_PREFIX],
         * while the desktop build leaves it blank and reports a numeric os instead.
         */
        public fun fromDeviceName(deviceName: String): ClientPlatform =
            when {
                deviceName.startsWith(WEB_MOBILE_PREFIX) -> MOBILE
                deviceName.startsWith(WEB_PREFIX) -> BROWSER
                else -> DESKTOP
            }
    }
}
