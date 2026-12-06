package com.maxrave.simpmusic.extension

actual fun formatOneDecimal(value: Double): String = String.format("%.1f", value)

actual fun formatGrouped(value: Number?): String = "%,d".format(value)
