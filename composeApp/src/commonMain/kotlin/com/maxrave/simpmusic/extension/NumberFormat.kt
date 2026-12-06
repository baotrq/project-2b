package com.maxrave.simpmusic.extension

/** `String.format("%.1f", value)` in the device's locale. */
expect fun formatOneDecimal(value: Double): String

/** `"%,d".format(value)` in the device's locale: thousands separated, "null" for null. */
expect fun formatGrouped(value: Number?): String
