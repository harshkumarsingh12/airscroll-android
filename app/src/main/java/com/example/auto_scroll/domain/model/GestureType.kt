package com.example.auto_scroll.domain.model

/**
 * The set of hand poses / motions AirScroll can recognise.
 * These are detected geometrically from landmarks — there is no ML classification.
 *
 * Swipe up (index finger) scrolls to the next reel; the Victory sign scrolls to the
 * previous reel; open palm toggles pause/resume; thumbs up likes (double-tap centre).
 */
enum class GestureType(val displayName: String) {
    NONE("None"),
    OPEN_PALM("Open Palm"),
    CLOSED_FIST("Closed Fist"),
    THUMBS_UP("Thumbs Up"),
    SWIPE_UP("Swipe Up"),
    VICTORY("Victory");
}
