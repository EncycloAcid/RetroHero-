package com.retrohero.app.ui

import androidx.test.core.app.ApplicationProvider
import com.retrohero.app.ui.components.Console3dModelLibrary
import com.retrohero.app.ui.components.Console3dRenderer
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Times the software console renderer. Runs only when asked:
 * BENCH=1 ./gradlew testDebugUnitTest --tests '*Console3dRenderBenchTest*' --rerun -i | grep BENCH
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class Console3dRenderBenchTest {
    @Test
    fun bench() {
        org.junit.Assume.assumeTrue(System.getenv("BENCH") != null)
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val ids = (System.getenv("BENCH_IDS") ?: "ps2,gc,psx,atarist,n64,snes").split(",")
        for (id in ids) {
            val mesh = Console3dModelLibrary.meshFor(id, ctx)
            val r = Console3dRenderer(540, 540)
            repeat(15) { r.render(mesh, it * 24f, 25f, 0f, null, true, 0.9f, true) }
            val n = 40
            val t0 = System.nanoTime()
            for (i in 0 until n) r.render(mesh, i * 9f, 25f, 0f, null, true, 0.9f, true)
            val ms = (System.nanoTime() - t0) / 1e6 / n
            println("BENCH $id tris=${mesh.triCount} verts=${mesh.vertexCount} ${"%.1f".format(ms)} ms/frame")
        }
    }
}
