package com.pocketlinux

import android.view.Surface

object NativeBridge {

    init {
        System.loadLibrary("pocketlinux")
    }

    external fun attachSurface(surface: Surface): Boolean

    external fun detachSurface()

    external fun resize(width: Int, height: Int)

    external fun vulkanInfo(): String

    external fun runtimeInfo(): String

    external fun touch(
        action: Int,
        x: Float,
        y: Float,
        pointer: Int
    )

    external fun axis(
        x: Float,
        y: Float,
        rx: Float,
        ry: Float
    )

    external fun key(
        code: Int,
        down: Boolean
    ): Boolean
}
