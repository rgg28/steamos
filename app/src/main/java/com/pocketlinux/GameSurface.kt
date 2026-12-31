package com.pocketlinux

import android.content.Context
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView

class GameSurface(
    context: Context,
    private val onEvent: (String) -> Unit
) : SurfaceView(context), SurfaceHolder.Callback {

    init {
        holder.addCallback(this)
        isFocusable = true
        isFocusableInTouchMode = true
        keepScreenOn = true
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        NativeBridge.attachSurface(holder.surface)
        onEvent("Superficie gráfica conectada")
    }

    override fun surfaceChanged(
        holder: SurfaceHolder,
        format: Int,
        width: Int,
        height: Int
    ) {
        NativeBridge.resize(width, height)
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        NativeBridge.detachSurface()
        onEvent("Superficie gráfica desconectada")
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val pointer = if (event.pointerCount > 0) {
            event.getPointerId(
                event.actionIndex.coerceAtMost(event.pointerCount - 1)
            )
        } else 0

        NativeBridge.touch(
            event.actionMasked,
            event.x,
            event.y,
            pointer
        )
        return true
    }

    override fun onGenericMotionEvent(event: MotionEvent): Boolean {
        if (event.source and InputDevice.SOURCE_JOYSTICK ==
            InputDevice.SOURCE_JOYSTICK
        ) {
            NativeBridge.axis(
                event.getAxisValue(MotionEvent.AXIS_X),
                event.getAxisValue(MotionEvent.AXIS_Y),
                event.getAxisValue(MotionEvent.AXIS_Z),
                event.getAxisValue(MotionEvent.AXIS_RZ)
            )
            return true
        }

        return super.onGenericMotionEvent(event)
    }

    override fun onKeyDown(
        keyCode: Int,
        event: KeyEvent
    ): Boolean {
        return NativeBridge.key(keyCode, true) ||
            super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(
        keyCode: Int,
        event: KeyEvent
    ): Boolean {
        return NativeBridge.key(keyCode, false) ||
            super.onKeyUp(keyCode, event)
    }
}
