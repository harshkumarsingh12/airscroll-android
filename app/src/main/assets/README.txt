AirScroll — required on-device model
====================================

This app uses MediaPipe's PRETRAINED Hand Landmarker model. No training is
performed. You must place the model file in THIS folder before building:

    app/src/main/assets/hand_landmarker.task

Download it once from Google's official model card:

    https://storage.googleapis.com/mediapipe-models/hand_landmarker/hand_landmarker/float16/latest/hand_landmarker.task

(See https://ai.google.dev/edge/mediapipe/solutions/vision/hand_landmarker
for the model card and license.)

The model is ~7.5 MB. It is loaded at runtime by HandDetectionManager via the
asset path defined in com.example.auto_scroll.util.Constants.MODEL_ASSET_PATH.

The .task extension is excluded from compression in app/build.gradle.kts
(androidResources.noCompress) so MediaPipe can memory-map it directly.
