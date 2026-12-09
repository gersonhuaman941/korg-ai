package com.musicstyleai.app.audio

import org.junit.Assert.*
import org.junit.Test

class StereoDspProcessorTest {
 @Test fun silentBufferRemainsFinite() {
  val p=StereoDspProcessor(44100,DspSettings(reverbMix=.3f,delayMix=.2f,chorusMix=.2f))
  val b=FloatArray(44100*2);p.process(b)
  assertTrue(b.all { it.isFinite() })
 }
 @Test fun eqProcessesStereoWithoutChangingLength() {
  val p=StereoDspProcessor(44100,DspSettings(eqLowDb=6f,eqHighDb=-3f))
  val b=FloatArray(2048){if(it%2==0).2f else -.2f};val n=b.size
  p.process(b);assertEquals(n,b.size);assertTrue(b.all{it in -1f..1f})
 }
}
