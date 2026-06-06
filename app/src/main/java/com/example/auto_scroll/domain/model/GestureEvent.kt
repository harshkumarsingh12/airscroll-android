package com.example.auto_scroll.domain.model

/**
 * High-level action emitted by the [com.example.auto_scroll.gesture.GestureEngine]
 * after cooldown / stability / confidence checks pass. These map 1:1 to the actions
 * the accessibility service performs (except PAUSE/RESUME which are internal state).
 */
enum class GestureEvent {
    NONE,
    NEXT_REEL,
    PREVIOUS_REEL,
    LIKE,
    PAUSE,
    RESUME;
}
