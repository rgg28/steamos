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
        val attached = runCatching {
            NativeBridge.attachSurface(holder.surface)
        }.getOrDefault(false)

        onEvent(
            if (attached) {
                "Superficie Android conectada al presentador Vulkan"
            } else {
                "Error: no se pudo iniciar la presentación Vulkan"
            }
        )
    }

    override fun surfaceChanged(
        holder: SurfaceHolder,
        format: Int,
        width: Int,
        height: Int
    ) {
        NativeBridge.resize(width, height)
        onEvent("Superficie: ${width}x${height}")
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        NativeBridge.detachSurface()
        onEvent("Superficie Vulkan desconectada")
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val index = event.actionIndex.coerceIn(
            0,
            (event.pointerCount - 1).coerceAtLeast(0)
        )

        val pointer = if (event.pointerCount > 0) {
            event.getPointerId(index)
        } else {
            0
        }

        NativeBridge.touch(
            event.actionMasked,
            event.x,
            event.y,
            pointer
        )

        return true
    }

    override fun onGenericMotionEvent(event: MotionEvent): Boolean {
        val joystick =
            event.source and InputDevice.SOURCE_JOYSTICK ==
                InputDevice.SOURCE_JOYSTICK

        if (
            joystick &&
            event.action == MotionEvent.ACTION_MOVE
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
