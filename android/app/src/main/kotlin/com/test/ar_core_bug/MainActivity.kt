package com.test.ar_core_bug

import android.annotation.SuppressLint
import android.opengl.GLSurfaceView
import android.util.Log
import android.view.LayoutInflater
import android.view.View

import io.flutter.embedding.android.FlutterActivity
import io.flutter.embedding.engine.FlutterEngine
import io.flutter.plugin.common.MethodCall
import io.flutter.plugin.common.MethodChannel

import com.test.ar_core_bug.camera.NativeViewFactory
import com.test.ar_core_bug.ArController

class MainActivity : FlutterActivity() {

    private var arController: ArController? = null

    override fun onPause() {
        super.onPause()
        arController?.pause()
    }

    override fun onDestroy() {
        super.onDestroy()
        arController?.dispose()
    }

    @SuppressLint("MissingPermission")
    override fun configureFlutterEngine(flutterEngine: FlutterEngine) {
        super.configureFlutterEngine(flutterEngine)

        val view: View = LayoutInflater.from(this).inflate(R.layout.surface_view, null)

        flutterEngine
            .platformViewsController
            .registry
            .registerViewFactory("AndroidCameraView", NativeViewFactory(view))

        Log.d("ConfigureFlutterEngine", "Start")

        val surfaceView = view.findViewById<GLSurfaceView>(R.id.surfaceView)
        arController = ArController(this, surfaceView, assets)

        val messenger = flutterEngine.dartExecutor.binaryMessenger
        MethodChannel(messenger, "CameraService").setMethodCallHandler { call: MethodCall, result: MethodChannel.Result ->
            when (call.method) {
                "initialize" -> { arController?.resume(); result.success(null) }
                "dispose" -> { arController?.dispose(); result.success(null) }
                "pause" -> { arController?.pause(); result.success(null) }
                "resume" -> { arController?.resume(); result.success(null) }
                else -> result.notImplemented()
            }
        }
    }
}