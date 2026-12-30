package com.zaneschepke.wireguardautotunnel.desktop.apps

import com.sun.jna.Memory
import com.sun.jna.platform.win32.GDI32
import com.sun.jna.platform.win32.Shell32
import com.sun.jna.platform.win32.User32
import com.sun.jna.platform.win32.WinDef
import com.sun.jna.platform.win32.WinGDI
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.math.abs

internal object WinIcons {
    fun render(exe: File, out: File): Boolean {
        val large = arrayOfNulls<WinDef.HICON>(1)
        if (Shell32.INSTANCE.ExtractIconEx(exe.path, 0, large, null, 1) < 1) return false
        val icon = large[0] ?: return false
        try {
            val image = iconImage(icon) ?: return false
            return ImageIO.write(image, "png", out)
        } finally {
            User32.INSTANCE.DestroyIcon(icon)
        }
    }

    private fun iconImage(icon: WinDef.HICON): BufferedImage? {
        val info = WinGDI.ICONINFO()
        if (!User32.INSTANCE.GetIconInfo(icon, info)) return null
        val hdc = User32.INSTANCE.GetDC(null)
        try {
            val color = info.hbmColor ?: return null
            val [w, h, px] = pixels(hdc, color) ?: return null
            // Icons without an alpha channel carry their transparency in the mask
            if (px.none { it ushr 24 != 0 }) {
                val mask = info.hbmMask?.let { pixels(hdc, it) }?.third
                for (i in px.indices) {
                    val opaque = mask == null || (mask.getOrElse(i) { 0 } and 0xFFFFFF) == 0
                    px[i] = if (opaque) px[i] or (0xFF shl 24) else 0
                }
            }
            return BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB).apply {
                setRGB(0, 0, w, h, px, 0, w)
            }
        } finally {
            User32.INSTANCE.ReleaseDC(null, hdc)
            info.hbmColor?.let { GDI32.INSTANCE.DeleteObject(it) }
            info.hbmMask?.let { GDI32.INSTANCE.DeleteObject(it) }
        }
    }

    private fun pixels(hdc: WinDef.HDC, bitmap: WinDef.HBITMAP): Triple<Int, Int, IntArray>? {
        val bmi = WinGDI.BITMAPINFO()
        bmi.bmiHeader.biSize = bmi.bmiHeader.size()
        if (GDI32.INSTANCE.GetDIBits(hdc, bitmap, 0, 0, null, bmi, WinGDI.DIB_RGB_COLORS) == 0) {
            return null
        }
        val w = bmi.bmiHeader.biWidth
        val h = abs(bmi.bmiHeader.biHeight)
        if (w <= 0 || h <= 0 || w > 1024 || h > 1024) return null
        bmi.bmiHeader.biBitCount = 32
        bmi.bmiHeader.biCompression = WinGDI.BI_RGB
        bmi.bmiHeader.biHeight = -h
        bmi.bmiHeader.biPlanes = 1
        bmi.bmiHeader.biSizeImage = 0
        bmi.bmiHeader.biClrUsed = 0
        val buf = Memory(w.toLong() * h * 4)
        if (GDI32.INSTANCE.GetDIBits(hdc, bitmap, 0, h, buf, bmi, WinGDI.DIB_RGB_COLORS) == 0) {
            return null
        }
        return Triple(w, h, buf.getIntArray(0, w * h))
    }
}
