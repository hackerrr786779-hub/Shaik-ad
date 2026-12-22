package ai.reality.agent.domain.video

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoTimelineTest {
    @Test fun projectDurationUsesLatestClipEnd() {
        val project = VideoProject(
            id = "demo",
            width = 1080,
            height = 1920,
            framesPerSecond = 30,
            clips = listOf(
                VideoClip("a", "file://a.mp4", 0, 0, 4_000),
                VideoClip("b", "file://b.mp4", 3_000, 500, 2_000),
            ),
        )
        assertEquals(5_000L, project.durationMs)
    }

    @Test fun keyframesInterpolateAllTransformProperties() {
        val result = evaluateTransform(
            listOf(
                TransformKeyframe(0, Transform(x = 0f, scale = 1f, opacity = 1f)),
                TransformKeyframe(1_000, Transform(x = 100f, scale = 2f, opacity = 0f)),
            ),
            500,
        )
        assertEquals(50f, result.x, 0.001f)
        assertEquals(1.5f, result.scale, 0.001f)
        assertEquals(0.5f, result.opacity, 0.001f)
    }

    @Test fun keyframesClampOutsideTheirRange() {
        val frames = listOf(
            TransformKeyframe(100, Transform(x = 10f)),
            TransformKeyframe(200, Transform(x = 20f)),
        )
        assertEquals(10f, evaluateTransform(frames, 0).x, 0.001f)
        assertEquals(20f, evaluateTransform(frames, 300).x, 0.001f)
    }

    @Test fun beatCutsAreSortedUniqueAndRespectMinimumDuration() {
        val cuts = planBeatCuts(
            sourceDurationMs = 5_000,
            beatMarkersMs = listOf(1_000, 1_000, 1_200, 2_500, 4_800, -1),
            minimumClipDurationMs = 700,
        )
        assertEquals(listOf(1_000L, 2_500L), cuts)
        assertTrue(cuts.zipWithNext().all { (a, b) -> b > a })
    }
}
