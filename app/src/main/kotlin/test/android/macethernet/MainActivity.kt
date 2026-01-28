package test.android.macethernet

import android.app.admin.DevicePolicyManager
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Bundle
import android.util.Log
import android.view.Gravity
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.ComponentActivity
import java.net.Inet4Address
import java.net.NetworkInterface

internal class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val context: Context = this
        val root = LinearLayout(context)
        root.layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT,
        )
        root.orientation = LinearLayout.VERTICAL
        root.gravity = Gravity.CENTER_VERTICAL
        val messages = mutableListOf<String>()
        val dm = context.getSystemService(DevicePolicyManager::class.java)
        val isDeviceOwnerApp = dm.isDeviceOwnerApp(context.packageName)
        messages += "isDeviceOwnerApp: $isDeviceOwnerApp"
        val cm = context.getSystemService(ConnectivityManager::class.java)
        val nc = cm.getNetworkCapabilities(cm.activeNetwork)
        if (nc != null) {
            messages += "nc:ethernet: ${nc.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)}"
        }
        val lp = cm.getLinkProperties(cm.activeNetwork)
        if (lp != null) {
            messages += "lp:interfaceName: ${lp.interfaceName}"
            val address = lp.linkAddresses.firstOrNull { it.address is Inet4Address }
            messages += "lp:address: ${address?.address?.hostAddress}"
        }
        for (network in cm.allNetworks) {
            messages += "network: ${network?.networkHandle}"
            val networkInfo = cm.getNetworkInfo(network) ?: continue
            messages += "networkInfo:isConnected: ${networkInfo.isConnected}"
            messages += "networkInfo:isConnectedOrConnecting: ${networkInfo.isConnectedOrConnecting}"
            val type = when (networkInfo.type) {
                ConnectivityManager.TYPE_ETHERNET -> "ethernet"
                ConnectivityManager.TYPE_WIFI -> "wifi"
                else -> "unknown"
            }
            messages += "networkInfo:type: $type"
            messages += "networkInfo:extraInfo: ${networkInfo.extraInfo}"
        }
        val eth = cm.allNetworks.firstOrNull { cm.getNetworkInfo(it)!!.type == ConnectivityManager.TYPE_ETHERNET }
        cm.bindProcessToNetwork(null)
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                val message = """
                    on available: ${network.networkHandle}
                """.trimIndent()
                Log.i("[Main]", message)
            }

            override fun onCapabilitiesChanged(
                network: Network,
                networkCapabilities: NetworkCapabilities,
            ) {
                val message = """
                    on capabilities changed: ${network.networkHandle}
                """.trimIndent()
                Log.i("[Main]", message)
            }

            override fun onLinkPropertiesChanged(network: Network, linkProperties: LinkProperties) {
                val message = """
                    on link properties changed: ${network.networkHandle}
                    interfaceName: ${linkProperties.interfaceName}
                """.trimIndent()
                Log.i("[Main]", message)
                linkProperties.linkAddresses.forEachIndexed { index, address ->
                    Log.i("[Main]", "$index] ${address.address.hostAddress}")
                }
                linkProperties.dhcpServerAddress?.also { address ->
                    Log.i("[Main]", "hostAddress: ${address.hostAddress}")
                }
            }
        }
        val request = NetworkRequest.Builder()
            .addTransportType(NetworkCapabilities.TRANSPORT_ETHERNET)
            .build()
        cm.registerNetworkCallback(request, callback)
        val nis = NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
        messages += "nis: ${nis.size}"
        for (ni in nis) {
            messages += "ni: ${ni.name}"
        }
        val ni = NetworkInterface.getByName("eth0")
        messages += "ni: ${ni?.name}"
        val text = messages.joinToString(separator = "\n")
        Log.d("[Main]", text)
        TextView(context).also { view ->
            view.layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            )
            view.text = text
            view.setTextColor(Color.BLACK)
            root.addView(view)
        }
        setContentView(root)
    }
}
