package com.musicstyleai.app.multitrack

enum class AutomationParameter { VOLUME, PAN, EQ_LOW, EQ_MID, EQ_HIGH, REVERB_SEND, DELAY_SEND }

data class AutomationPoint(val frame: Long, val value: Float) {
    init { require(frame >= 0 && value.isFinite()) }
}

data class AutomationLane(
    val trackId: Int,
    val parameter: AutomationParameter,
    val points: List<AutomationPoint>
) {
    init {
        require(trackId >= 0)
        require(points.zipWithNext().all { (a,b) -> a.frame < b.frame }) {
            "Los puntos de automatización deben estar ordenados y no repetirse."
        }
        val bounds=when(parameter) {
            AutomationParameter.VOLUME -> 0f..1f
            AutomationParameter.PAN -> -1f..1f
            AutomationParameter.EQ_LOW,AutomationParameter.EQ_MID,AutomationParameter.EQ_HIGH -> -18f..18f
            AutomationParameter.REVERB_SEND,AutomationParameter.DELAY_SEND -> 0f..1f
        }
        require(points.all { it.value in bounds })
    }

    fun valueAt(frame: Long, defaultValue: Float): Float {
        if(points.isEmpty()) return defaultValue
        if(frame<=points.first().frame) return points.first().value
        if(frame>=points.last().frame) return points.last().value
        val right=points.indexOfFirst { it.frame>=frame }
        val a=points[right-1];val b=points[right]
        val t=(frame-a.frame).toFloat()/(b.frame-a.frame).toFloat()
        return a.value+(b.value-a.value)*t
    }
}
