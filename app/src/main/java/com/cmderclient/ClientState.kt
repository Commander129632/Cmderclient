package com.cmderclient

object ClientState {
    var fpsVision = true
    var cpsVision = true
    var blockSelect = true
    var playerInfo = false     // 制限: 他プレイヤーの所持品/装備取得は不可
    var pvpSupport = false     // 制限: 視点連動の感度制御は不可
    var attackAuto = false     // ON時: AutoTapServiceへ指定座標タップを指示
    var pet = true
    var commandSupport = true

    var tapX = 1600f
    var tapY = 700f
    var targetCps = 15

    private val tapTimes = ArrayDeque<Long>()

    @Synchronized
    fun recordTap(now: Long = System.currentTimeMillis()) {
        tapTimes.addLast(now)
        while (tapTimes.isNotEmpty() && now - tapTimes.first() > 1000L) {
            tapTimes.removeFirst()
        }
    }

    @Synchronized
    fun currentCps(): Int {
        val now = System.currentTimeMillis()
        while (tapTimes.isNotEmpty() && now - tapTimes.first() > 1000L) {
            tapTimes.removeFirst()
        }
        return tapTimes.size
    }
}
