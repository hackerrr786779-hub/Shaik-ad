package ai.reality.agent.domain.video

/**
 * Platform-independent, non-destructive video edit model.
 *
 * The timeline stores edit instructions rather than rewriting source media. A platform renderer
 * (Android Media3/MediaCodec, Apple AVFoundation, desktop FFmpeg, or a web renderer) can consume
 * the same validated timeline later.
 */
data class VideoProject(
    val id: String,
    val width: Int,
    val height: Int,
    val framesPerSecond: Int,
    val clips: List<VideoClip>,
) {
    init {
        require(id.isNotBlank()) { "Project id must not be blank" }
        require(width > 0 && height > 0) { "Project dimensions must be positive" }
        require(framesPerSecond in 1..240) { "Frame rate must be between 1 and 240" }
        require(clips.map { it.id }.distinct().size == clips.size) { "Clip ids must be unique" }
        require(clips.all { it.durationMs > 0 && it.sourceStartMs >= 0 }) {
            "Clips must have a positive duration and non-negative source start"
        }
    }

    val durationMs: Long
        get() = clips.maxOfOrNull { it.timelineStartMs + it.durationMs } ?: 0L
}

data class VideoClip(
    val id: String,
    val sourceUri: String,
    val timelineStartMs: Long,
    val sourceStartMs: Long,
    val durationMs: Long,
    val keyframes: List<TransformKeyframe> = emptyList(),
) {
    init {
        require(id.isNotBlank()) { "Clip id must not be blank" }
        require(sourceUri.isNotBlank()) { "Clip source URI must not be blank" }
        require(timelineStartMs >= 0 && sourceStartMs >= 0 && durationMs > 0)
        require(keyframes.zipWithNext().all { (a, b) -> a.timeMs < b.timeMs }) {
            "Keyframes must be sorted and have unique timestamps"
        }
        require(keyframes.all { it.timeMs in 0..durationMs }) {
            "Keyframe timestamps must be within the clip duration"
        }
    }
}

data class Transform(
    val x: Float = 0f,
    val y: Float = 0f,
    val scale: Float = 1f,
    val rotationDegrees: Float = 0f,
    val opacity: Float = 1f,
) {
    init {
        require(scale > 0f) { "Scale must be positive" }
        require(opacity in 0f..1f) { "Opacity must be between 0 and 1" }
    }

    companion object {
        fun interpolate(from: Transform, to: Transform, fraction: Float): Transform {
            val t = fraction.coerceIn(0f, 1f)
            fun lerp(a: Float, b: Float) = a + (b - a) * t
            return Transform(
                x = lerp(from.x, to.x),
                y = lerp(from.y, to.y),
                scale = lerp(from.scale, to.scale),
                rotationDegrees = lerp(from.rotationDegrees, to.rotationDegrees),
                opacity = lerp(from.opacity, to.opacity),
            )
        }
    }
}

data class TransformKeyframe(
    val timeMs: Long,
    val transform: Transform,
)

/** Returns the transform at a clip-relative timestamp using linear interpolation. */
fun evaluateTransform(keyframes: List<TransformKeyframe>, timeMs: Long): Transform {
    if (keyframes.isEmpty()) return Transform()
    require(keyframes.zipWithNext().all { (a, b) -> a.timeMs < b.timeMs }) {
        "Keyframes must be sorted and have unique timestamps"
    }
    if (timeMs <= keyframes.first().timeMs) return keyframes.first().transform
    if (timeMs >= keyframes.last().timeMs) return keyframes.last().transform

    val rightIndex = keyframes.indexOfFirst { it.timeMs >= timeMs }
    val left = keyframes[rightIndex - 1]
    val right = keyframes[rightIndex]
    val fraction = (timeMs - left.timeMs).toFloat() / (right.timeMs - left.timeMs).toFloat()
    return Transform.interpolate(left.transform, right.transform, fraction)
}

/** Beat markers are timestamps in the source audio track, in milliseconds. */
fun planBeatCuts(
    sourceDurationMs: Long,
    beatMarkersMs: List<Long>,
    minimumClipDurationMs: Long = 500L,
): List<Long> {
    require(sourceDurationMs > 0) { "Source duration must be positive" }
    require(minimumClipDurationMs > 0) { "Minimum clip duration must be positive" }
    val validBeats = beatMarkersMs
        .asSequence()
        .filter { it > 0 && it < sourceDurationMs }
        .distinct()
        .sorted()
        .toList()

    val cuts = mutableListOf<Long>()
    var lastCut = 0L
    for (beat in validBeats) {
        if (beat - lastCut >= minimumClipDurationMs &&
            sourceDurationMs - beat >= minimumClipDurationMs
        ) {
            cuts += beat
            lastCut = beat
        }
    }
    return cuts
}
