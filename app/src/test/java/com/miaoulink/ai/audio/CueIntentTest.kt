package com.miaoulink.ai.audio

import org.junit.Assert.assertEquals
import org.junit.Test

class CueIntentTest {
    @Test
    fun negationNeverTriggersPlay() {
        assertEquals("pause", inferCue("arrête de jouer"))
        assertEquals("pause", inferCue("stop playing"))
        assertEquals("food", inferCue("viens manger"))
    }
}
