package com.musicstyleai.app.audio

import kotlin.math.*

data class DspSettings(
    val eqLowDb: Float = 0f, val eqMidDb: Float = 0f, val eqHighDb: Float = 0f,
    val reverbMix: Float = 0f, val reverbRoom: Float = 0.55f,
    val delayMix: Float = 0f, val delayMs: Float = 320f, val delayFeedback: Float = 0.25f,
    val chorusMix: Float = 0f, val chorusRateHz: Float = 0.8f, val chorusDepthMs: Float = 8f,
    val compressorThresholdDb: Float = -18f, val compressorRatio: Float = 3f,
    val compressorAttackMs: Float = 10f, val compressorReleaseMs: Float = 120f,
    val compressorEnabled: Boolean = false
) {
    init {
        require(listOf(eqLowDb, eqMidDb, eqHighDb).all { it in -18f..18f })
        require(reverbMix in 0f..1f && reverbRoom in 0f..0.95f)
        require(delayMix in 0f..1f && delayMs in 1f..2000f && delayFeedback in 0f..0.85f)
        require(chorusMix in 0f..1f && chorusRateHz in 0.1f..5f && chorusDepthMs in 0f..20f)
        require(compressorThresholdDb in -60f..0f && compressorRatio in 1f..20f)
        require(compressorAttackMs in 0.1f..200f && compressorReleaseMs in 5f..2000f)
    }
}

/** Stateful stereo DSP chain. Input/output are interleaved L,R float samples in [-1,1]. */
class StereoDspProcessor(private val sampleRate: Int, settings: DspSettings = DspSettings()) {
    var settings: DspSettings = settings
    private var lowL=0f; private var lowR=0f; private var midL=0f; private var midR=0f
    private val delayCapacity = sampleRate * 2
    private val delayL = FloatArray(delayCapacity); private val delayR = FloatArray(delayCapacity)
    private var delayWrite=0
    private val chorusCapacity = sampleRate / 10 + 8
    private val chorusL=FloatArray(chorusCapacity); private val chorusR=FloatArray(chorusCapacity)
    private var chorusWrite=0
    private var phase=0.0
    private val combL=Array(4){FloatArray(max(1,sampleRate*intArrayOf(29,37,41,43)[it]/1000))}
    private val combR=Array(4){FloatArray(max(1,sampleRate*intArrayOf(31,39,47,53)[it]/1000))}
    private val combPos=IntArray(4)
    private var envelope=0f

    init { require(sampleRate in 8000..192000) }

    fun reset() {
        delayL.fill(0f); delayR.fill(0f); chorusL.fill(0f); chorusR.fill(0f)
        combL.forEach{it.fill(0f)}; combR.forEach{it.fill(0f)}
        delayWrite=0; chorusWrite=0; phase=0.0; envelope=0f
        lowL=0f;lowR=0f;midL=0f;midR=0f;combPos.fill(0)
    }

    fun process(samples: FloatArray, frameCount: Int = samples.size/2) {
        require(samples.size >= frameCount*2)
        val s=settings
        val lowA=(1.0-exp(-2*PI*180/sampleRate)).toFloat()
        val midA=(1.0-exp(-2*PI*1800/sampleRate)).toFloat()
        val delayFrames=(s.delayMs*sampleRate/1000f).roundToInt().coerceIn(1,delayCapacity-1)
        val attack=exp(-1.0/(sampleRate*s.compressorAttackMs/1000.0)).toFloat()
        val release=exp(-1.0/(sampleRate*s.compressorReleaseMs/1000.0)).toFloat()
        val threshold=10.0.pow(s.compressorThresholdDb/20.0).toFloat()
        val lowGain=10.0.pow(s.eqLowDb/20.0).toFloat()
        val midGain=10.0.pow(s.eqMidDb/20.0).toFloat()
        val highGain=10.0.pow(s.eqHighDb/20.0).toFloat()
        for (f in 0 until frameCount) {
            val i=f*2
            var l=samples[i]; var r=samples[i+1]
            lowL += lowA*(l-lowL); lowR += lowA*(r-lowR)
            midL += midA*(l-midL); midR += midA*(r-midR)
            val lowBandL=lowL; val lowBandR=lowR
            val midBandL=midL-lowL; val midBandR=midR-lowR
            val highBandL=l-midL; val highBandR=r-midR
            l=lowBandL*lowGain+midBandL*midGain+highBandL*highGain
            r=lowBandR*lowGain+midBandR*midGain+highBandR*highGain

            if (s.compressorEnabled) {
                val peak=max(abs(l),abs(r))
                val coeff=if(peak>envelope) attack else release
                envelope=coeff*envelope+(1-coeff)*peak
                if(envelope>threshold && envelope>1e-8f) {
                    val db=20*log10(envelope/threshold)
                    val reduction=10.0.pow((-db*(1f-1f/s.compressorRatio))/20.0).toFloat()
                    l*=reduction;r*=reduction
                }
            }
            if(s.delayMix>0f) {
                val read=(delayWrite-delayFrames+delayCapacity)%delayCapacity
                val dl=delayL[read];val dr=delayR[read]
                delayL[delayWrite]=(l+dl*s.delayFeedback).coerceIn(-2f,2f)
                delayR[delayWrite]=(r+dr*s.delayFeedback).coerceIn(-2f,2f)
                l=l*(1-s.delayMix)+dl*s.delayMix;r=r*(1-s.delayMix)+dr*s.delayMix
                delayWrite=(delayWrite+1)%delayCapacity
            }
            if(s.chorusMix>0f) {
                chorusL[chorusWrite]=l;chorusR[chorusWrite]=r
                val mod=(0.5+0.5*sin(phase)).toFloat()
                val d=(sampleRate*(1.5f+s.chorusDepthMs*mod)/1000f).toInt().coerceIn(1,chorusCapacity-2)
                val read=(chorusWrite-d+chorusCapacity)%chorusCapacity
                l=l*(1-s.chorusMix)+chorusL[read]*s.chorusMix
                r=r*(1-s.chorusMix)+chorusR[read]*s.chorusMix
                chorusWrite=(chorusWrite+1)%chorusCapacity
                phase += 2*PI*s.chorusRateHz/sampleRate
                if(phase>2*PI) phase-=2*PI
            }
            if(s.reverbMix>0f) {
                var wetL=0f;var wetR=0f
                for(k in 0..3) {
                    val p=combPos[k]
                    val a=combL[k][p];val b=combR[k][p]
                    combL[k][p]=(l+a*s.reverbRoom).coerceIn(-2f,2f)
                    combR[k][p]=(r+b*s.reverbRoom).coerceIn(-2f,2f)
                    combPos[k]=(p+1)%combL[k].size
                    wetL+=a;wetR+=b
                }
                l=l*(1-s.reverbMix)+(wetL*0.25f)*s.reverbMix
                r=r*(1-s.reverbMix)+(wetR*0.25f)*s.reverbMix
            }
            samples[i]=l.coerceIn(-1f,1f);samples[i+1]=r.coerceIn(-1f,1f)
        }
    }
}
