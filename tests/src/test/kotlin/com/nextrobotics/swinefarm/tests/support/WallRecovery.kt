package com.nextrobotics.swinefarm.tests.support

import com.nextrobotics.swinefarm.pages.camera.CameraWallPage
import org.junit.jupiter.api.Assertions.assertTrue
import java.time.Duration
import java.time.Instant

/** Hai ca ngắt luồng hoặc rút dây mạng, không cắt nguồn điện. */
internal val NETWORK_RECOVERY_LIMIT: Duration = Duration.ofMinutes(2)

/** Chỉ ghi nhận video tiến sau mốc khôi phục của chính lượt này. */
internal class WallMotion(private val targets: Set<Pair<String, String>>) {
    private val previous = mutableMapOf<Pair<String, String>, Double>()
    private val advancing = mutableSetOf<Pair<String, String>>()

    fun observe(tiles: List<CameraWallPage.Tile>): Boolean {
        for (key in targets) {
            val tile = tiles.singleOrNull { it.name == key.first && it.location == key.second }
            val position = tile?.takeIf { it.status == CameraWallPage.Status.STREAMING }?.playbackPosition
            if (position == null) {
                previous.remove(key)
                advancing.remove(key)
                continue
            }
            val last = previous.put(key, position) ?: continue
            if (position > last) advancing.add(key)
            if (position < last) advancing.remove(key)
        }
        return targets.isNotEmpty() && advancing.containsAll(targets)
    }
}

internal class WallRecovery(private val wall: CameraWallPage, private val targets: Set<Pair<String, String>>) {
    private var motion = WallMotion(targets)
    private var seen: Instant? = null

    fun requireLive(step: Int) {
        val baseline = WallMotion(targets)
        if (!wall.waitUntil { baseline.observe(wall.tiles()) }) {
            blockedAt(step, "cần đúng một video đang phát cho mỗi cặp tên camera và khu vực trước khi ngắt")
        }
    }

    fun observe() {
        if (seen == null && motion.observe(wall.tiles())) seen = Instant.now()
    }

    fun verify(step: Int, since: ActionTime) {
        if (seen?.let { it < since.latest } == true) {
            seen = null
            motion = WallMotion(targets)
        }
        val remaining = Duration.between(Instant.now(), since.latest + NETWORK_RECOVERY_LIMIT).toMillis()
        if (seen == null && remaining > 0) wall.waitUntil(remaining) {
            observe()
            seen != null
        }
        val inTime = since.within(NETWORK_RECOVERY_LIMIT, null, seen)
            ?: blockedAt(step, "không xác định được thời điểm có hình do sai số giờ khôi phục hoặc nhịp lấy mẫu")
        assertTrue(inTime && seen?.let { it >= since.earliest } == true,
            "Bước $step: Camera Wall chưa phát lại đủ video trong 2 phút từ lúc có mạng")
    }
}
