package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.export.ObjExporter
import com.example.threed.mesh.MaterialType
import com.example.threed.texture.ProceduralTextureGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Vingilot 3D", appName)
  }

  @Test
  fun `procedural textures and obj export produce valid zip bundle`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val textures = ProceduralTextureGenerator.loadOrGenerateAll(context)
    assertEquals(512, textures[MaterialType.NIMBRETHIL_WOOD]?.albedo?.width)
    assertEquals(1024, textures[MaterialType.ELVEN_SAIL]?.albedo?.width)
    textures.values.forEach {
      it.albedo.recycle()
      it.normal.recycle()
      it.roughAo.recycle()
    }

    val baos = ByteArrayOutputStream()
    ObjExporter.writeZipBundle(context, baos)
    val bytes = baos.toByteArray()
    assertTrue("ZIP bundle should be non-empty", bytes.size > 50_000)

    val entries = mutableSetOf<String>()
    ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
      var entry = zis.nextEntry
      while (entry != null) {
        entries.add(entry.name)
        entry = zis.nextEntry
      }
    }
    assertTrue(entries.contains("vingilot.obj"))
    assertTrue(entries.contains("vingilot.mtl"))
    assertTrue(entries.contains("nimbrethil_wood_albedo.png"))
    assertTrue(entries.contains("nimbrethil_wood_normal.png"))
    assertTrue(entries.contains("nimbrethil_wood_rough_ao.png"))
    assertTrue(entries.contains("elven_sail_albedo.png"))
    assertTrue(entries.contains("elven_sail_normal.png"))
    assertTrue(entries.contains("elven_sail_rough_ao.png"))
  }
}
