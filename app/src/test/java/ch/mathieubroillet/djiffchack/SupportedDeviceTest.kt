package ch.mathieubroillet.djiffchack

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SupportedDeviceTest {
    @Test
    fun requiresBothVendorAndProduct() {
        assertTrue(Constants.isSupportedDevice(11427, 4128))
        assertFalse(Constants.isSupportedDevice(1, 4128))
        assertFalse(Constants.isSupportedDevice(11427, 1))
    }
}
