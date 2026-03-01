package com.test.ar_core_bug.camera

import android.content.Context
import android.view.View
import io.flutter.plugin.common.StandardMessageCodec
import io.flutter.plugin.platform.PlatformView
import io.flutter.plugin.platform.PlatformViewFactory

class NativeViewFactory(view: View) : PlatformViewFactory(StandardMessageCodec.INSTANCE) {
    private var _view: View? = null

    init {
        _view = view
    }

    override fun create(context: Context, id: Int, args: Any?): PlatformView {
        return NativeView(_view!!)
    }
}