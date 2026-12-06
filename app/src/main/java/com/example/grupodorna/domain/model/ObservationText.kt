package com.example.grupodorna.domain.model

enum class ObservationTextError { REQUIRED, TOO_LONG, INVALID_CHARACTER }

/** Contract length applies to the original input, before any server trimming. */
fun validateObservationText(text: String): ObservationTextError? {
    if (text.codePointCount(0, text.length) > 2000) return ObservationTextError.TOO_LONG
    var index = 0
    while (index < text.length) {
        val point = text.codePointAt(index)
        if (point in 0xD800..0xDFFF ||
            (Character.isISOControl(point) && point !in listOf(9, 10, 13))) {
            return ObservationTextError.INVALID_CHARACTER
        }
        index += Character.charCount(point)
    }
    return if (text.isBlank()) ObservationTextError.REQUIRED else null
}

