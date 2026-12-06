package com.droidbubble.app.sources

import org.junit.Assert.assertEquals
import org.junit.Test

/** A7.3 */
class BluetoothClassMappingTest {
    private val audio = 1024
    private val phone = 512
    private val peripheral = 1280
    private val wearable = 1792

    private fun t(major: Int, device: Int) = BluetoothClassMapping.classify(major, device)

    @Test fun headphones() {
        assertEquals(BtDeviceType.HEADPHONES, t(audio, 1048))
        assertEquals(BtDeviceType.HEADPHONES, t(audio, 1028)) // wearable headset
        assertEquals(BtDeviceType.HEADPHONES, t(audio, 1032)) // handsfree
    }

    @Test fun speakers() {
        assertEquals(BtDeviceType.SPEAKER, t(audio, 1044))
        assertEquals(BtDeviceType.SPEAKER, t(audio, 1052))
        assertEquals(BtDeviceType.SPEAKER, t(audio, 1064))
    }

    @Test fun car() = assertEquals(BtDeviceType.CAR, t(audio, 1056))

    @Test fun watch() = assertEquals(BtDeviceType.WATCH, t(wearable, 1796))

    @Test fun keyboards() {
        assertEquals(BtDeviceType.KEYBOARD, t(peripheral, 1344))
        assertEquals(BtDeviceType.KEYBOARD, t(peripheral, 1472))
    }

    @Test fun gamepads() {
        assertEquals(BtDeviceType.GAMEPAD, t(peripheral, 1288))
        assertEquals(BtDeviceType.GAMEPAD, t(peripheral, 1284))
    }

    @Test fun `any phone minor class is a phone`() {
        assertEquals(BtDeviceType.PHONE, t(phone, 524))
        assertEquals(BtDeviceType.PHONE, t(phone, 512))
        assertEquals(BtDeviceType.PHONE, t(phone, 0))
    }

    @Test fun `unknown and unavailable are other`() {
        assertEquals(BtDeviceType.OTHER, t(0, 0))
        assertEquals(BtDeviceType.OTHER, t(-1, -1))
        assertEquals(BtDeviceType.OTHER, t(audio, 1024)) // uncategorized audio
        assertEquals(BtDeviceType.OTHER, t(audio, 1040)) // microphone
        assertEquals(BtDeviceType.OTHER, t(wearable, 1792))
        assertEquals(BtDeviceType.OTHER, t(peripheral, 1408)) // mouse
        assertEquals(BtDeviceType.OTHER, t(256, 268)) // laptop
    }

    @Test fun `minor class wins over major`() {
        assertEquals(BtDeviceType.HEADPHONES, t(phone, 1048))
    }
}
