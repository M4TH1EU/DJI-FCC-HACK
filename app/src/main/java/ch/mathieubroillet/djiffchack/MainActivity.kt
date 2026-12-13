package ch.mathieubroillet.djiffchack

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import ch.mathieubroillet.djiffchack.ui.theme.DJI_FCC_HACK_Theme
import com.hoho.android.usbserial.driver.CdcAcmSerialDriver
import com.hoho.android.usbserial.driver.ProbeTable
import com.hoho.android.usbserial.driver.UsbSerialPort
import com.hoho.android.usbserial.driver.UsbSerialProber
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext


class MainActivity : ComponentActivity() {
    private lateinit var usbManager: UsbManager
    private var usbConnected by mutableStateOf(false)
    private var isPatching by mutableStateOf(false)
    private var statusMessage by mutableStateOf("Connect the remote's bottom USB port with an OTG data cable.")
    private var permissionPending = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        usbManager = getSystemService(Context.USB_SERVICE) as UsbManager

        val filter = IntentFilter().apply {
            addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED)
            addAction(UsbManager.ACTION_USB_DEVICE_DETACHED)
        }
        ContextCompat.registerReceiver(
            this, usbReceiver, filter, ContextCompat.RECEIVER_EXPORTED
        )
        ContextCompat.registerReceiver(
            this, permissionReceiver, IntentFilter(Constants.INTENT_ACTION_GRANT_USB_PERMISSION),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )

        setContent {
            DJI_FCC_HACK_Theme {
                MainScreen(usbConnected, { refreshUsbConnection(true) }, ::sendPatch, isPatching, statusMessage)
            }
        }
        refreshUsbConnection(savedInstanceState == null)
    }

    override fun onResume() {
        super.onResume()
        refreshUsbConnection(false)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        refreshUsbConnection(true)
    }

    override fun onDestroy() {
        unregisterReceiver(usbReceiver)
        unregisterReceiver(permissionReceiver)
        super.onDestroy()
    }

    private fun supportedDevice(): UsbDevice? = usbManager.deviceList.values.firstOrNull {
        Constants.isSupportedDevice(it.vendorId, it.productId)
    }

    private fun refreshUsbConnection(requestPermission: Boolean) {
        val device = supportedDevice()
        usbConnected = device != null && usbManager.hasPermission(device)
        statusMessage = when {
            device == null -> "Remote not detected. Check the bottom port, data cable and phone OTG setting, then refresh."
            usbConnected -> "Remote detected. A successful write does not confirm FCC mode."
            else -> "USB permission needed. Tap refresh to request it."
        }
        if (device != null && !usbConnected && requestPermission && !permissionPending) {
            permissionPending = true
            requestUsbPermission(device)
        }
    }

    private fun sendPatch() {
        if (isPatching) return
        val device = supportedDevice()
        if (device == null || !usbManager.hasPermission(device)) {
            refreshUsbConnection(false)
            return
        }
        isPatching = true
        lifecycleScope.launch {
            val error = withContext(Dispatchers.IO) {
                try {
                    val table = ProbeTable().apply {
                        addProduct(Constants.DJI_VENDOR_ID, Constants.DJI_PRODUCT_ID, CdcAcmSerialDriver::class.java)
                    }
                    val driver = UsbSerialProber(table).probeDevice(device)
                        ?: error("Unsupported USB device")
                    val port = driver.ports.firstOrNull() ?: error("No serial port found")
                    val connection = usbManager.openDevice(device) ?: error("Could not open USB device")
                    try {
                        port.open(connection)
                        port.setParameters(19200, 8, 1, UsbSerialPort.PARITY_NONE)
                        port.write(Constants.BYTES_1, 1000)
                        port.write(Constants.BYTES_2, 1000)
                    } finally {
                        try {
                            port.close()
                        } catch (e: Exception) {
                            Log.w("USB_PATCH", "Error closing serial port", e)
                        }
                        connection.close()
                    }
                    null
                } catch (e: Exception) {
                    Log.e("USB_PATCH", "USB write failed", e)
                    e.message ?: "Unknown USB error"
                }
            }
            isPatching = false
            refreshUsbConnection(false)
            statusMessage = if (error == null) {
                "Command sent. FCC mode is not verified; check DJI Fly's Transmission tab."
            } else {
                "Command failed: $error"
            }
        }
    }

    /**
     * Requests USB permission for the device
     */
    private fun requestUsbPermission(device: UsbDevice) {
        val permissionIntent = PendingIntent.getBroadcast(
            this,
            0,
            Intent(Constants.INTENT_ACTION_GRANT_USB_PERMISSION).apply { setPackage(packageName) },
            PendingIntent.FLAG_MUTABLE
        )

        usbManager.requestPermission(device, permissionIntent)
    }


    private val usbReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                UsbManager.ACTION_USB_DEVICE_ATTACHED -> {
                    refreshUsbConnection(true)
                }
                UsbManager.ACTION_USB_DEVICE_DETACHED -> {
                    permissionPending = false
                    refreshUsbConnection(false)
                }
            }
        }
    }

    private val permissionReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            permissionPending = false
            refreshUsbConnection(false)
            if (!intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false)) {
                statusMessage = "USB permission denied. Tap refresh to try again."
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    usbConnected: Boolean,
    onRefresh: () -> Unit,
    onSendPatch: () -> Unit,
    isPatching: Boolean = false,
    statusMessage: String = ""
) {
    val uriHandler = LocalUriHandler.current

    Scaffold(topBar = {
        TopAppBar(title = { Text("DJI FCC Hack") }, actions = {
            IconButton(onClick = onRefresh, enabled = !isPatching) {
                Icon(Icons.Default.Refresh, contentDescription = "Refresh USB Connection")
            }
        })
    }) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()), // Make the entire screen scrollable
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // App Logo
            Image(
                painter = painterResource(id = isSystemInDarkTheme().let { if (it) R.drawable.dji_light else R.drawable.dji_dark }),
                contentDescription = "DJI Logo",
                modifier = Modifier.size(75.dp),
            )

            // Disclaimer Section
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Disclaimer",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Not affiliated with DJI. Use at your own risk and obey local radio laws. FCC mode may persist after restarting; there is no known reliable undo.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            // Instructions Section
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Instructions",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Column {
                        listOf(
                            "Turn on the drone and remote and wait a few seconds for them to connect.",
                            "Connect your phone to the bottom USB port of the remote.",
                            "Click on 'Send FCC Patch'.",
                            "Disconnect your phone from the bottom USB port of the remote and connect it to the top USB port."
                        ).forEachIndexed { index, instruction ->
                            Text(
                                text = "${index + 1}. $instruction",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Results vary by firmware. FCC mode may persist after restarting and cannot be reliably undone by this app.",
                        style = MaterialTheme.typography.bodyMedium,
                        fontStyle = FontStyle.Italic
                    )
                }
            }

            // USB Connection Status
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (usbConnected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer
                )
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        if (usbConnected) Icons.Default.CheckCircle else Icons.Default.Clear,
                        contentDescription = "USB Status"
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (usbConnected) "Remote Connected" else "Remote Not Connected",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            Text(statusMessage, style = MaterialTheme.typography.bodyMedium)

            // Send Patch Button
            Button(
                onClick = onSendPatch,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                enabled = usbConnected && !isPatching
            ) {
                Icon(Icons.Default.Build, contentDescription = "Patch")
                Spacer(Modifier.width(8.dp))
                Text(if (isPatching) "Sending…" else "Send FCC Patch")
            }

            // Links
            Row {
                IconButton(onClick = { uriHandler.openUri(Constants.GITHUB_URL) }) {
                    Image(
                        painter = painterResource(id = isSystemInDarkTheme().let { if (it) R.drawable.github_light else R.drawable.github_dark }),
                        contentDescription = "GitHub",
                        modifier = Modifier.size(24.dp),
                    )
                }
            }

            // Footer
            Row {
                Text(
                    text = "Made with ❤️ by ",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
                Text(
                    text = "Mathieu Broillet",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }

            Text(
                text = "based on the work of @galbb on MavicPilots",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.tertiary,
                fontStyle = FontStyle.Italic
            )
        }
    }
}


@Preview(showBackground = true, device = "spec:width=411dp,height=891dp", apiLevel = 35, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Composable
fun PreviewMainScreen() {
    DJI_FCC_HACK_Theme{
        MainScreen(usbConnected = true, onRefresh = {}, onSendPatch = {}, isPatching = false)
    }
}
