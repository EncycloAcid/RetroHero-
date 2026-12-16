package com.retrohero.app.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.LightingColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.retrohero.app.R
import com.retrohero.app.data.ConsoleEditions
import com.retrohero.app.data.PhysicalMediaSpec
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * How a console's game goes in, taken from the 3D scene its picture was rendered from.
 *
 * [m] is the render camera as a 3x4 matrix from world units to pixels of the 720 px wide console
 * picture (row major, homogeneous). The media is a box [widthCm] x height x [thickCm]: [u] runs
 * along the label to the right, [v] from the leading edge (the end that goes in first) up the label,
 * [n] out of the label. [edge] is the middle of the leading edge once fully inserted; [path] lists
 * where that edge starts and passes through, as offsets from [edge], before it reaches the seat.
 * Every [clip] plane (point, normal) keeps what lies on its normal's side: the first one is the slot
 * mouth, so whatever has gone into the console is cut away. [front] draws the media over the
 * console picture (top-loaders); otherwise it goes behind (handheld rear slots).
 */
internal class MediaRig(
    val imgH: Float,
    val m: FloatArray,
    val k: Float,
    val u: FloatArray,
    val v: FloatArray,
    val n: FloatArray,
    val edge: FloatArray,
    val path: List<FloatArray>,
    val clip: List<FloatArray>,
    val widthCm: Float,
    val thickCm: Float,
    val front: Boolean,
    val flipLabel: Boolean,
    val led: FloatArray?,
)

internal fun mediaRigKey(systemId: String): String = when (val c = ConsoleEditions.consoleOf(systemId)) {
    "ngpc" -> "ngp"
    "wsc" -> "ws"
    "a7800" -> "atari7800"
    "a2600" -> "atari2600"
    "colecovision" -> "coleco"
    "virtualboy" -> "vb"
    else -> c
}

/** Pure geometry for [MediaRig]: posing the media along its path and projecting it. */
internal object MediaRigMath {
    /** Leading-edge position (world) at insertion [depth] 0..1 along the rig's path. */
    fun edgeAt(rig: MediaRig, depth: Float): FloatArray {
        val pts = ArrayList<FloatArray>(rig.path.size + 1)
        rig.path.forEach { o -> pts += floatArrayOf(rig.edge[0] + o[0], rig.edge[1] + o[1], rig.edge[2] + o[2]) }
        pts += rig.edge.copyOf()
        if (pts.size == 1) return pts[0]
        val seg = FloatArray(pts.size - 1) { i -> dist(pts[i], pts[i + 1]) }
        val total = seg.sum().coerceAtLeast(1e-6f)
        var want = depth.coerceIn(0f, 1f) * total
        for (i in seg.indices) {
            if (want <= seg[i] || i == seg.lastIndex) {
                val t = if (seg[i] > 1e-6f) (want / seg[i]).coerceIn(0f, 1f) else 1f
                return lerp(pts[i], pts[i + 1], t)
            }
            want -= seg[i]
        }
        return pts.last()
    }

    fun project(rig: MediaRig, p: FloatArray, out: FloatArray, o: Int) {
        val m = rig.m
        val w = m[8] * p[0] + m[9] * p[1] + m[10] * p[2] + m[11]
        out[o] = (m[0] * p[0] + m[1] * p[1] + m[2] * p[2] + m[3]) / w
        out[o + 1] = (m[4] * p[0] + m[5] * p[1] + m[6] * p[2] + m[7]) / w
    }

    /** Clips a convex 3D polygon by every clip plane (Sutherland-Hodgman). */
    fun clip(rig: MediaRig, poly: List<FloatArray>): List<FloatArray> {
        var cur = poly
        for (pl in rig.clip) {
            if (cur.isEmpty()) break
            val next = ArrayList<FloatArray>(cur.size + 2)
            fun side(p: FloatArray) = (p[0] - pl[0]) * pl[3] + (p[1] - pl[1]) * pl[4] + (p[2] - pl[2]) * pl[5]
            for (i in cur.indices) {
                val a = cur[i]
                val b = cur[(i + 1) % cur.size]
                val sa = side(a)
                val sb = side(b)
                if (sa >= 0f) next += a
                if ((sa >= 0f) != (sb >= 0f)) next += lerp(a, b, sa / (sa - sb))
            }
            cur = next
        }
        return cur
    }

    private fun dist(a: FloatArray, b: FloatArray): Float {
        val dx = a[0] - b[0]
        val dy = a[1] - b[1]
        val dz = a[2] - b[2]
        return kotlin.math.sqrt(dx * dx + dy * dy + dz * dz)
    }

    fun lerp(a: FloatArray, b: FloatArray, t: Float) =
        floatArrayOf(a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, a[2] + (b[2] - a[2]) * t)
}

/** A posed media box: leading-edge centre plus its three axes, all in world units. */
private class MediaPose(val e: FloatArray, val u: FloatArray, val v: FloatArray, val n: FloatArray, val w: Float, val h: Float, val t: Float) {
    /** World point at label coords (a = -1..1 across, b = 0..1 up, c = -1..1 through). */
    fun at(a: Float, b: Float, c: Float) = FloatArray(3) { i -> e[i] + u[i] * a * w / 2f + v[i] * b * h + n[i] * c * t / 2f }
}

private fun mediaPose(rig: MediaRig, depth: Float, yawDeg: Float, aspect: Float): MediaPose {
    val e = MediaRigMath.edgeAt(rig, depth)
    val r = Math.toRadians(yawDeg.toDouble())
    val c = cos(r).toFloat()
    val s = sin(r).toFloat()
    // Yaw turns the media about its insertion axis (v), so it squares up to the slot as it arrives.
    val u = FloatArray(3) { i -> rig.u[i] * c + rig.n[i] * s }
    val n = FloatArray(3) { i -> rig.n[i] * c - rig.u[i] * s }
    val w = rig.widthCm / rig.k
    return MediaPose(e, u, rig.v, n, w, w / aspect, rig.thickCm / rig.k)
}

private fun shade(argb: Int, f: Float): Int = AndroidColor.argb(
    AndroidColor.alpha(argb),
    (AndroidColor.red(argb) * f).roundToInt().coerceIn(0, 255),
    (AndroidColor.green(argb) * f).roundToInt().coerceIn(0, 255),
    (AndroidColor.blue(argb) * f).roundToInt().coerceIn(0, 255),
)

/**
 * Draws the media through the rig's camera: its solid shell walls through its thickness, then the
 * printed label (or the back) on the face turned toward the camera. Everything is cut to the part
 * still outside the console, so it really goes into the slot.
 */
private fun drawRiggedMedia(
    canvas: AndroidCanvas,
    rig: MediaRig,
    pose: MediaPose,
    face: Bitmap,
    back: Bitmap,
    silhouette: Bitmap,
    shellArgb: Int,
    left: Float,
    top: Float,
    scale: Float,
    paint: Paint,
) {
    val tmp = FloatArray(8)
    fun quad(c: Float, back: Boolean): List<FloatArray> {
        // TL, TR, BR, BL of the bitmap as seen from that side
        val s = if (rig.flipLabel) -1f else 1f
        val tl = if (!back) floatArrayOf(-s, if (rig.flipLabel) 0f else 1f) else floatArrayOf(s, if (rig.flipLabel) 0f else 1f)
        val tr = floatArrayOf(-tl[0], tl[1])
        val bl = floatArrayOf(tl[0], 1f - tl[1])
        val br = floatArrayOf(-tl[0], 1f - tl[1])
        return listOf(pose.at(tl[0], tl[1], c), pose.at(tr[0], tr[1], c), pose.at(br[0], br[1], c), pose.at(bl[0], bl[1], c))
    }
    fun toPx(p: FloatArray, out: FloatArray, o: Int) {
        MediaRigMath.project(rig, p, out, o)
        out[o] = left + out[o] * scale
        out[o + 1] = top + out[o + 1] * scale
    }
    // Which face looks at the camera: the label quad winds clockwise on screen when it does.
    val q = quad(1f, back = false)
    for (i in 0..3) toPx(q[i], tmp, i * 2)
    val area = (tmp[2] - tmp[0]) * (tmp[5] - tmp[1]) - (tmp[4] - tmp[0]) * (tmp[3] - tmp[1]) +
        (tmp[4] - tmp[0]) * (tmp[7] - tmp[1]) - (tmp[6] - tmp[0]) * (tmp[5] - tmp[1])
    val labelUp = area > 0f
    // Shade the visible face by how squarely it faces the camera (a cheap key light).
    val facing = (abs(area) / max(1f, quadAreaFlat(pose, rig, left, top, scale))).coerceIn(0f, 1f)

    val matrix = Matrix()
    val clipPath = AndroidPath()
    val polyPx = FloatArray(32)
    fun layer(c: Float, isBack: Boolean, draw: (Matrix) -> Unit) {
        val corners = quad(c, isBack)
        val kept = MediaRigMath.clip(rig, corners)
        if (kept.size < 3) return
        clipPath.reset()
        for ((i, p) in kept.withIndex()) {
            if (i >= 16) break
            toPx(p, polyPx, i * 2)
            if (i == 0) clipPath.moveTo(polyPx[0], polyPx[1]) else clipPath.lineTo(polyPx[i * 2], polyPx[i * 2 + 1])
        }
        clipPath.close()
        for (i in 0..3) toPx(corners[i], tmp, i * 2)
        canvas.save()
        canvas.clipPath(clipPath)
        draw(matrix.also { it.reset() })
        canvas.restore()
    }
    fun mapTo(bmp: Bitmap, mx: Matrix): Boolean {
        val w = bmp.width.toFloat()
        val h = bmp.height.toFloat()
        return mx.setPolyToPoly(floatArrayOf(0f, 0f, w, 0f, w, h, 0f, h), 0, tmp, 0, 4)
    }

    // Thickness: solid walls from the outline of the near face back to the far one.
    CartridgeShell.outlineOf(silhouette)?.let { outline ->
        drawRiggedWalls(canvas, rig, pose, outline, labelUp, shellArgb, left, top, scale, paint)
    }
    // Printed face.
    val tex = if (labelUp) face else back
    layer(if (labelUp) 1f else -1f, isBack = !labelUp) { mx ->
        if (mapTo(tex, mx)) {
            canvas.concat(mx)
            val mul = (255f * (0.80f + 0.20f * facing)).roundToInt().coerceIn(180, 255)
            paint.colorFilter = LightingColorFilter(AndroidColor.rgb(mul, mul, mul), 0)
            canvas.drawBitmap(tex, 0f, 0f, paint)
        }
    }
    paint.colorFilter = null
}

/**
 * The shell's side walls: the cartridge outline at the near face joined to the same outline at the
 * far face, each wall lit by the way it faces and cut where it has gone into the console.
 */
private fun drawRiggedWalls(
    canvas: AndroidCanvas,
    rig: MediaRig,
    pose: MediaPose,
    outline: CartridgeShell.Outline,
    labelUp: Boolean,
    shellArgb: Int,
    left: Float,
    top: Float,
    scale: Float,
    paint: Paint,
) {
    val n = outline.size
    if (n < 3) return
    val s = if (rig.flipLabel) -1f else 1f
    val tlB = if (rig.flipLabel) 0f else 1f
    // Outline point (0..1 of the picture) at depth c, on the same mapping the label uses.
    fun world(fx: Float, fy: Float, c: Float): FloatArray {
        val a = -s + 2f * s * fx
        val b = tlB + (1f - 2f * tlB) * fy
        return pose.at(a, b, c)
    }
    val cNear = if (labelUp) 1f else -1f
    val nearW = Array(n) { world(outline.pts[it * 2], outline.pts[it * 2 + 1], cNear) }
    val farW = Array(n) { world(outline.pts[it * 2], outline.pts[it * 2 + 1], -cNear) }
    val m = rig.m
    fun px(p: FloatArray, out: FloatArray, o: Int) {
        MediaRigMath.project(rig, p, out, o)
        out[o] = left + out[o] * scale
        out[o + 1] = top + out[o + 1] * scale
    }
    fun depth(p: FloatArray) = m[8] * p[0] + m[9] * p[1] + m[10] * p[2] + m[11]
    val nearPx = FloatArray(n * 2)
    val farPx = FloatArray(n * 2)
    for (i in 0 until n) { px(nearW[i], nearPx, i * 2); px(farW[i], farPx, i * 2) }
    if (abs(nearPx[0] - farPx[0]) + abs(nearPx[1] - farPx[1]) < 0.3f && n > 0) return
    val capSign = if (CartridgeShell.area(nearPx) >= 0f) 1f else -1f
    val normals = CartridgeShell.smoothNormals(nearPx, capSign)
    val order = (0 until n).sortedByDescending { i ->
        val j = (i + 1) % n
        depth(nearW[i]) + depth(nearW[j]) + depth(farW[i]) + depth(farW[j])
    }
    val fill = CartridgeShell.fillPaint()
    val stroke = CartridgeShell.strokePaint()
    val path = AndroidPath()
    val q = FloatArray(8)
    val poly = FloatArray(32)
    for (i in order) {
        val j = (i + 1) % n
        q[0] = nearPx[i * 2]; q[1] = nearPx[i * 2 + 1]
        q[2] = nearPx[j * 2]; q[3] = nearPx[j * 2 + 1]
        q[4] = farPx[j * 2]; q[5] = farPx[j * 2 + 1]
        q[6] = farPx[i * 2]; q[7] = farPx[i * 2 + 1]
        if (!CartridgeShell.facesCamera(q, capSign)) continue
        val color = CartridgeShell.wallColor(shellArgb, normals[i * 2], normals[i * 2 + 1])
        val kept = MediaRigMath.clip(rig, listOf(nearW[i], nearW[j], farW[j], farW[i]))
        if (kept.size < 3) continue
        path.reset()
        for ((k, p) in kept.withIndex()) {
            if (k >= 16) break
            px(p, poly, k * 2)
            if (k == 0) path.moveTo(poly[0], poly[1]) else path.lineTo(poly[k * 2], poly[k * 2 + 1])
        }
        path.close()
        fill.color = color
        canvas.drawPath(path, fill)
        stroke.color = color
        stroke.strokeWidth = 1.2f
        canvas.drawPath(path, stroke)
        // Parting seam round the middle of the shell.
        val a = MediaRigMath.lerp(nearW[i], farW[i], 0.5f)
        val b = MediaRigMath.lerp(nearW[j], farW[j], 0.5f)
        clipSegment(rig, a, b)?.let { (ca, cb) ->
            val seg = FloatArray(4)
            px(ca, seg, 0)
            px(cb, seg, 2)
            stroke.color = CartridgeShell.shade(color, 0.72f)
            stroke.strokeWidth = 1.1f
            canvas.drawLine(seg[0], seg[1], seg[2], seg[3], stroke)
        }
    }
    paint.colorFilter = null
}

/** The part of segment [a]-[b] on the kept side of every clip plane, or null. */
private fun clipSegment(rig: MediaRig, a: FloatArray, b: FloatArray): Pair<FloatArray, FloatArray>? {
    var p = a
    var q = b
    for (pl in rig.clip) {
        fun side(x: FloatArray) = (x[0] - pl[0]) * pl[3] + (x[1] - pl[1]) * pl[4] + (x[2] - pl[2]) * pl[5]
        val sp = side(p)
        val sq = side(q)
        if (sp < 0f && sq < 0f) return null
        if (sp < 0f) p = MediaRigMath.lerp(p, q, sp / (sp - sq))
        else if (sq < 0f) q = MediaRigMath.lerp(p, q, sp / (sp - sq))
    }
    return p to q
}

/** Screen area the label would have if seen square-on at the same distance (for face shading). */
private fun quadAreaFlat(pose: MediaPose, rig: MediaRig, left: Float, top: Float, scale: Float): Float {
    val a = FloatArray(4)
    fun px(p: FloatArray, o: Int) {
        MediaRigMath.project(rig, p, a, o)
        a[o] = left + a[o] * scale
        a[o + 1] = top + a[o + 1] * scale
    }
    px(pose.at(-1f, 0.5f, 0f), 0)
    px(pose.at(1f, 0.5f, 0f), 2)
    val wPx = kotlin.math.hypot(a[2] - a[0], a[3] - a[1])
    return wPx * wPx * (pose.h / pose.w)
}

@Composable
internal fun RiggedMediaStage(
    rig: MediaRig,
    consoleKey: String,
    spec: PhysicalMediaSpec,
    hwSpec: ConsoleHardwareSpec,
    textures: ResolvedPhysicalTextures,
    frame: ConsoleInsertionFrame,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val edition = LocalConsoleEdition.current
    val photo: ImageBitmap? = remember(consoleKey, edition?.id) {
        ConsoleDrawings.appContext = context.applicationContext
        val bmp = if (consoleKey in ConsoleDrawings.consoles) {
            ConsoleArt.drawn(consoleKey, edition)
        } else {
            rigPhotoRes(consoleKey)?.let { ConsoleArt.photo(context, it, edition) }
        }
        bmp?.asImageBitmap()
    }
    val nesDoor: ImageBitmap? = remember(consoleKey, edition?.id) {
        if (consoleKey == "nes") ConsoleArt.photo(context, R.drawable.console_nes_door, edition)?.asImageBitmap() else null
    }
    val shellArgb = remember(textures.mediaFront, textures.hasRealMedia, spec.mediaShellColor) {
        val fallback = AndroidColor.argb(255, (spec.mediaShellColor.red * 255).roundToInt(), (spec.mediaShellColor.green * 255).roundToInt(), (spec.mediaShellColor.blue * 255).roundToInt())
        if (textures.hasRealMedia) sampleRealCartShellArgb(textures.mediaFront, fallback) else fallback
    }
    val aspect = (textures.mediaFront.width.toFloat() / textures.mediaFront.height.toFloat().coerceAtLeast(1f)).coerceIn(0.55f, 1.8f)
    val paint = remember { Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG) }
    // The media should start square to the slot only once it's about to go in.
    val yaw = frame.mediaYawDeg * 0.9f
    // Fit the console plus the media's whole approach into the stage, standing on its floor.
    val bounds = remember(rig, aspect) {
        var x0 = 0f
        var y0 = 0f
        var x1 = 720f
        var y1 = rig.imgH
        val p = FloatArray(2)
        for (d in floatArrayOf(0f, 0.25f, 0.5f)) {
            val pose = mediaPose(rig, d, 0f, aspect)
            for (a in floatArrayOf(-1f, 1f)) for (b in floatArrayOf(0f, 1f)) for (c in floatArrayOf(-1f, 1f)) {
                MediaRigMath.project(rig, pose.at(a, b, c), p, 0)
                x0 = min(x0, p[0]); x1 = max(x1, p[0]); y0 = min(y0, p[1]); y1 = max(y1, p[1])
            }
        }
        floatArrayOf(x0, y0, x1, y1)
    }

    Canvas(modifier.fillMaxSize()) {
        val floor = 340.dp.toPx()
        val maxW = min(size.width - 24.dp.toPx(), 336.dp.toPx())
        val maxH = floor - 8.dp.toPx()
        // Console no taller than ~62% of the stage, and the whole scene inside it.
        val s = minOf(
            maxW / (bounds[2] - bounds[0]),
            maxH / (bounds[3] - bounds[1]),
            (maxH * 0.66f) / rig.imgH,
            maxW / 720f,
        )
        val cw = 720f * s
        val ch = rig.imgH * s
        val sceneCx = (bounds[0] + bounds[2]) * 0.5f
        // Centre the console itself unless the approach would leave the stage.
        var left = size.width * 0.5f - cw * 0.5f
        val sceneLeft = left + bounds[0] * s
        val sceneRight = left + bounds[2] * s
        if (sceneLeft < 8.dp.toPx()) left += 8.dp.toPx() - sceneLeft
        if (sceneRight > size.width - 8.dp.toPx()) left -= sceneRight - (size.width - 8.dp.toPx())
        if (sceneCx.isNaN()) left = size.width * 0.5f - cw * 0.5f
        val top = floor - ch
        drawConsoleShadow(left + cw * 0.5f, floor + 4.dp.toPx(), cw * 1.02f, 26.dp.toPx())

        val pose = mediaPose(rig, frame.insertDepth, yaw, aspect)
        val silhouette = if (textures.hasRealMedia) textures.mediaFront else textures.mediaFront
        fun media() = drawIntoCanvas {
            drawRiggedMedia(it.nativeCanvas, rig, pose, textures.mediaFront, textures.maskedMediaBack, silhouette, shellArgb, left, top, s, paint)
        }
        fun console() {
            photo?.let { drawImage(it, dstOffset = androidx.compose.ui.unit.IntOffset(left.roundToInt(), top.roundToInt()), dstSize = androidx.compose.ui.unit.IntSize(cw.roundToInt(), ch.roundToInt())) }
        }
        if (rig.front) { console(); media() } else { media(); console() }
        // NES: the cartridge door swings back down once the Game Pak is in.
        if (nesDoor != null && frame.seated && frame.lidOpen < 0.98f) {
            drawImage(
                nesDoor,
                dstOffset = androidx.compose.ui.unit.IntOffset(left.roundToInt(), top.roundToInt()),
                dstSize = androidx.compose.ui.unit.IntSize(cw.roundToInt(), ch.roundToInt()),
                alpha = (1f - frame.lidOpen).coerceIn(0f, 1f),
            )
        }
        rig.led?.let { l ->
            drawRigLed(Offset(left + cw * l[0], top + ch * l[1]), hwSpec, frame)
        }
    }
}

private fun DrawScope.drawRigLed(at: Offset, hwSpec: ConsoleHardwareSpec, frame: ConsoleInsertionFrame) {
    val glow = frame.ledGlow
    if (glow <= 0.04f) return
    drawCircle(
        brush = androidx.compose.ui.graphics.Brush.radialGradient(
            0f to hwSpec.ledColor.copy(alpha = 0.9f * glow),
            0.42f to hwSpec.ledColor.copy(alpha = 0.34f * glow),
            1f to androidx.compose.ui.graphics.Color.Transparent,
            center = at,
            radius = 18.dp.toPx(),
        ),
        radius = 18.dp.toPx(),
        center = at,
    )
    drawCircle(color = hwSpec.ledColor.copy(alpha = (0.45f + glow * 0.55f).coerceIn(0f, 1f)), radius = 3.2.dp.toPx(), center = at)
    drawCircle(color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.7f * glow), radius = 1.4.dp.toPx(), center = at)
}

private fun rigPhotoRes(console: String): Int? = when (console) {
    "nes" -> R.drawable.console_nes
    "snes" -> R.drawable.console_snes
    "n64" -> R.drawable.console_n64
    "genesis" -> R.drawable.console_genesis
    "switch" -> R.drawable.console_switch
    "gb" -> R.drawable.console_gb
    "gbc" -> R.drawable.console_gbc
    "gba" -> R.drawable.console_gba
    "nds" -> R.drawable.console_nds
    "3ds" -> R.drawable.console_3ds
    "pce" -> R.drawable.console_pce
    else -> null
}
