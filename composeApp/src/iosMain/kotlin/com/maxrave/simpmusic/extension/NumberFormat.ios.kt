package com.maxrave.simpmusic.extension

import platform.Foundation.NSNumber
import platform.Foundation.NSNumberFormatter
import platform.Foundation.NSNumberFormatterDecimalStyle

actual fun formatOneDecimal(value: Double): String =
    NSNumberFormatter()
        .apply {
            numberStyle = NSNumberFormatterDecimalStyle
            minimumFractionDigits = 1u
            maximumFractionDigits = 1u
        }.stringFromNumber(NSNumber(double = value)) ?: value.toString()

actual fun formatGrouped(value: Number?): String =
    if (value == null) {
        "null"
    } else {
        NSNumberFormatter()
            .apply {
                numberStyle = NSNumberFormatterDecimalStyle
                usesGroupingSeparator = true
                maximumFractionDigits = 0u
            }.stringFromNumber(NSNumber(long = value.toLong())) ?: value.toString()
    }
