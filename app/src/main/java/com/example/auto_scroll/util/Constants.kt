package com.example.auto_scroll.util

//App-wide constant values. Tunable thresholds live in the gesture engine / settings.
object Constants {

    //Pretrained MediaPipe Hand Landmarker model, shipped in src/main/assets.
    const val MODEL_ASSET_PATH = "hand_landmarker.task"

    //Notifications
    const val DETECTION_CHANNEL_ID = "airscroll_detection"
    const val DETECTION_NOTIFICATION_ID = 1001

    //Foreground service actions
    const val ACTION_START = "com.example.auto_scroll.action.START"
    const val ACTION_STOP = "com.example.auto_scroll.action.STOP"
    const val ACTION_PAUSE = "com.example.auto_scroll.action.PAUSE"
    const val ACTION_RESUME = "com.example.auto_scroll.action.RESUME"
    const val ACTION_TOGGLE_OVERLAY = "com.example.auto_scroll.action.TOGGLE_OVERLAY"

    //Gesture engine defaults
    /**
     * Minimum hand confidence below which a frame is ignored by the engine. Kept moderate
     * (not 0.8) because MediaPipe's handedness score dips frame-to-frame even for a clearly
     * visible hand; gating too high caused intermittent "None" detections.
     */
    const val MIN_CONFIDENCE = 0.5f

    //A static pose must persist this many consecutive frames before it is accepted.
    const val STABILITY_FRAMES = 5

    //A deliberate open palm must be held this long before it toggles pause/resume.
    const val OPEN_PALM_HOLD_MS = 500L

    //Default cooldown after any action, in milliseconds.
    const val DEFAULT_COOLDOWN_MS = 700L

    //Number of recent positions kept for smoothing / velocity.
    const val HISTORY_SIZE = 12

    //Accessibility gesture geometry
    const val SCROLL_DURATION_MS = 250L

    //DataStore
    const val SETTINGS_DATASTORE = "airscroll_settings"
}
