package com.example.motogyro

import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder

/**
 * Android wallpaper lifecycle bridge. The renderer is created lazily from either
 * surface callback so preview implementations that deliver a redraw/change first
 * still get a live surface.
 */
class GyroWallpaperService : WallpaperService() {
    override fun onCreateEngine(): Engine = GyroEngine()

    private inner class GyroEngine : Engine() {
        private var renderer: WallpaperRenderer? = null
        private var visible = false

        private fun ensureRenderer(holder: SurfaceHolder) {
            if (renderer == null) {
                renderer = WallpaperRenderer(this@GyroWallpaperService, holder)
            }
            val frame = holder.surfaceFrame
            renderer?.resize(frame.width(), frame.height())
        }

        private fun syncRenderer(holder: SurfaceHolder = surfaceHolder) {
            if (!holder.surface.isValid) return
            ensureRenderer(holder)
            val current = renderer ?: return
            if (visible) current.start() else current.stop()
        }

        override fun onVisibilityChanged(visible: Boolean) {
            super.onVisibilityChanged(visible)
            this.visible = visible
            syncRenderer()
        }

        override fun onSurfaceCreated(holder: SurfaceHolder) {
            super.onSurfaceCreated(holder)
            ensureRenderer(holder)
            renderer?.renderOnce()
            syncRenderer(holder)
        }

        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
            super.onSurfaceChanged(holder, format, width, height)
            ensureRenderer(holder)
            renderer?.resize(width, height)
            renderer?.renderOnce()
            syncRenderer(holder)
        }

        override fun onSurfaceRedrawNeeded(holder: SurfaceHolder) {
            super.onSurfaceRedrawNeeded(holder)
            ensureRenderer(holder)
            renderer?.renderOnce()
            syncRenderer(holder)
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder) {
            renderer?.stop()
            renderer = null
            super.onSurfaceDestroyed(holder)
        }

        override fun onDestroy() {
            renderer?.stop()
            renderer = null
            super.onDestroy()
        }
    }
}
