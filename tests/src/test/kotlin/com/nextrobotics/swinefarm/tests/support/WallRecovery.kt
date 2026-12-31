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
    var missing = false
        private set

    fun observe(tiles: List<CameraWallPage.Tile>): Boolean {
        missing = false
        for (key in targets) {
            val tile = tiles.singleOrNull { it.name == key.first && it.location == key.second }
            val position = tile?.takeIf { it.status == CameraWallPage.Status.STREAMING }?.playbackPosition
            if (position == null) {
                missing = true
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

/** Giữ các mẫu trong lúc chờ người thao tác ghi giờ, kể cả khi video còn phát phần đệm trước khi cắm dây. */
internal class WallHistory(
    private val targets: Set<Pair<String, String>>,
    private val limit: Duration = NETWORK_RECOVERY_LIMIT,
) {
    private val pending = ArrayDeque<Pair<Instant, List<CameraWallPage.Tile>>>()
    private val motion = WallMotion(targets)
    private var seen: Instant? = null
    private var missingAt: Instant? = null

    fun add(at: Instant, tiles: List<CameraWallPage.Tile>) {
        pending.addLast(at to tiles.filter { (it.name to it.location) in targets })
    }

    /** Chỉ dùng hai lần đọc sau giờ khôi phục. Không suy ra mất hình từ hai mẫu cùng vị trí. */
    fun result(since: ActionTime): Boolean? {
        while (pending.isNotEmpty() && seen == null) {
            val (at, tiles) = pending.removeFirst()
            if (at < since.latest) continue
            if (motion.observe(tiles)) seen = at
            if (motion.missing) missingAt = at
        }
        if (missingAt?.let { it >= since.latest + limit } == true) return false
        return seen?.let { since.within(limit, missingAt, it) }
    }
}

internal class WallRecovery(
    private val wall: CameraWallPage, private val targets: Set<Pair<String, String>>,
    private val limit: Duration = NETWORK_RECOVERY_LIMIT,
) {
    private val history = WallHistory(targets, limit)

    fun requireLive(step: Int) {
        val baseline = WallMotion(targets)
        if (!wall.waitUntil { baseline.observe(wall.tiles()) }) {
            blockedAt(step, "cần đúng một video đang phát cho mỗi cặp tên camera và khu vực trước khi ngắt")
        }
    }

    fun observe() {
        val tiles = wall.tiles()
        history.add(Instant.now(), tiles)
    }

    fun verify(step: Int, since: ActionTime) {
        val remaining = Duration.between(Instant.now(), since.latest + limit).toMillis()
        if (history.result(since) == null && remaining > 0) wall.waitUntil(remaining) {
            observe()
            history.result(since) != null
        }
        // Kiểm thêm ở hạn nếu chưa đủ bằng chứng để phân biệt mất hình với xác nhận muộn.
        if (history.result(since) == null) observe()
        val inTime = history.result(since)
            ?: blockedAt(step, "không xác định được thời điểm có hình do sai số giờ khôi phục hoặc nhịp lấy mẫu")
        assertTrue(inTime, "Bước $step: Camera Wall chưa phát lại đủ video trong ${limit.seconds} giây từ lúc khôi phục")
    }
}
