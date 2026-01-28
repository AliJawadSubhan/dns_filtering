package com.example.web_filter

import android.app.Activity
import android.content.Intent
import android.net.VpnService
import io.flutter.embedding.engine.plugins.FlutterPlugin
import io.flutter.embedding.engine.plugins.activity.ActivityAware
import io.flutter.embedding.engine.plugins.activity.ActivityPluginBinding
import io.flutter.plugin.common.MethodCall
import io.flutter.plugin.common.MethodChannel
import io.flutter.plugin.common.MethodChannel.MethodCallHandler
import io.flutter.plugin.common.MethodChannel.Result

/** WebFilterPlugin */
class WebFilterPlugin : FlutterPlugin, MethodCallHandler, ActivityAware {
    private lateinit var channel: MethodChannel
    private var activity: Activity? = null

    override fun onAttachedToEngine(binding: FlutterPlugin.FlutterPluginBinding) {
        channel = MethodChannel(binding.binaryMessenger, "web_filter")
        channel.setMethodCallHandler(this)
    }

    override fun onMethodCall(call: MethodCall, result: Result) {
        when (call.method) {
            "getPlatformVersion" -> {
                result.success("Android ${android.os.Build.VERSION.RELEASE}")
            }
            "startVpn" -> {
                val domains = call.argument<List<String>>("domains")
                if (activity == null) {
                    result.error("NO_ACTIVITY", "Activity is null", null)
                    return
                }

                // Check if Android allows us to start the VPN
                val intent = VpnService.prepare(activity)
                if (intent != null) {
                    // We need permission! Show the system dialog.
                    // Note: In a production app, you'd handle the result in onActivityResult
                    activity?.startActivityForResult(intent, 0)
                    result.success(false) // Not started yet, waiting for permission
                } else {
                    // Already have permission, start the engine!
                    startService(domains)
                    result.success(true)
                }
            }
            "stopVpn" -> {
                if (activity == null) {
                    result.error("NO_ACTIVITY", "Activity is null", null)
                    return
                }
                val intent = Intent(activity, MyVpnService::class.java).apply {
                    action = "STOP_VPN"
                }
                activity?.startService(intent)
                result.success(null)
            }
            else -> {
                result.notImplemented()
            }
        }
    }

    private fun startService(domains: List<String>?) {
        val intent = Intent(activity, MyVpnService::class.java).apply {
            putExtra("domains", domains?.toTypedArray())
        }
        activity?.startService(intent)
    }

    override fun onDetachedFromEngine(binding: FlutterPlugin.FlutterPluginBinding) {
        channel.setMethodCallHandler(null)
    }

    // --- ActivityAware Boilerplate ---
    override fun onAttachedToActivity(binding: ActivityPluginBinding) {
        activity = binding.activity
    }

    override fun onDetachedFromActivityForConfigChanges() {
        activity = null
    }

    override fun onReattachedToActivityForConfigChanges(binding: ActivityPluginBinding) {
        activity = binding.activity
    }

    override fun onDetachedFromActivity() {
        activity = null
    }
}
