package com.retrohero.app.ui

import androidx.test.core.app.ApplicationProvider
import com.retrohero.app.ui.components.Console3dModelLibrary
import com.retrohero.app.ui.components.Console3dRenderer
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Frame cost of the procedural vs real console meshes (JVM, for comparison only). PERF_IDS=n64,snes */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class Console3dPerfTest {
    @Test
    fun frames() {
        org.junit.Assume.assumeTrue(System.getenv("PERF_IDS") != null)
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val r = Console3dRenderer(540, 540)
        for (id in System.getenv("PERF_IDS")!!.split(",")) {
            for ((label, mesh) in listOf("procedural" to Console3dModelLibrary.meshFor(id), "real" to Console3dModelLibrary.meshFor(id, ctx))) {
                repeat(5) { r.render(mesh, it * 7f, 0f, 0f, null, true, 0f, true) }
                val t0 = System.nanoTime()
                val n = 30
                for (i in 0 until n) r.render(mesh, -26f + i * 3f, 0f, 0f, null, true, 0f, true)
                println("PERF $id $label tris=${mesh.triCount} ${"%.1f".format((System.nanoTime() - t0) / 1e6 / n)} ms/frame")
            }
        }
    }
}
