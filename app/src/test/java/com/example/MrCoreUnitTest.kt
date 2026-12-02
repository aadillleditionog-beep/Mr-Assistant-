package com.example

import com.example.core.MrIdentity
import com.example.core.SettingsRegistry
import com.example.voice.AudioEnvelopeProcessor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MrCoreUnitTest {

    @Test
    fun mrIdentityConstantsAreImmutable() {
        assertEquals("Mr", MrIdentity.APP_NAME)
        assertEquals("Mr", MrIdentity.ASSISTANT_NAME)
        assertEquals("Hey Mr", MrIdentity.WAKE_PHRASE)
    }

    @Test
    fun audioEnvelopeIsDeterministicallyDerivedFromSamples() {
        val processorA = AudioEnvelopeProcessor()
        val processorB = AudioEnvelopeProcessor()

        // Silent PCM buffer produces 0 amplitude
        val silence = ByteArray(128)
        assertEquals(0f, processorA.processPcm16(silence), 0.0001f)

        // Loud deterministic square wave PCM produces higher identical amplitude on both instances
        val loud = ByteArray(128) { idx -> if (idx % 2 == 1) 0x40 else 0x00 }
        val levelA = processorA.processPcm16(loud)
        val levelB = processorB.processPcm16(loud)

        assertTrue("Expected positive amplitude from loud PCM samples", levelA > 0.2f)
        assertEquals("Envelope must be deterministic with zero randomness", levelA, levelB, 0.0001f)
    }

    @Test
    fun settingsRegistryHasNoEmptyConsumers() {
        assertTrue(SettingsRegistry.specs.isNotEmpty())
        SettingsRegistry.specs.forEach { spec ->
            assertTrue("Setting ${spec.key} must have a consumer", spec.consumer.isNotBlank())
        }
    }
}
