package com.test.ar_core_bug.camera

import android.view.View
import android.view.ViewGroup
import io.flutter.plugin.platform.PlatformView

class NativeView(view: View) : PlatformView {

    private var _view: View? = null

    init {
        _view = view
    }


    override fun getView(): View {
        return _view!!
    }


    override fun dispose() {
        _view.removeSelf()
    }
}

fun View?.removeSelf() {
    this ?: return
    val parent = parent as? ViewGroup ?: return
    parent.removeView(this)
}