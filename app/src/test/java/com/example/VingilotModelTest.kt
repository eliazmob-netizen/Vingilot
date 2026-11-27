package com.example

import com.example.threed.mesh.EarendilCharacterBuilder
import com.example.threed.mesh.MaterialType
import com.example.threed.mesh.MiniVingilotBuilder
import com.example.threed.mesh.SubMesh
import com.example.threed.mesh.VingilotRiggingBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VingilotModelTest {

    @Test
    fun buildCompleteVingilot_hasValidGeometryAndMaterials() {
        val model = VingilotRiggingBuilder.buildCompleteVingilot()

        assertTrue("Expected at least 6 submeshes", model.subMeshes.size >= 6)
        assertTrue("Expected rich vertex count", model.stats.vertexCount > 3000)
        assertTrue("Expected rich triangle count", model.stats.triangleCount > 5000)

        val materialsPresent = model.subMeshes.map { it.material }.toSet()
        assertTrue(materialsPresent.contains(MaterialType.NIMBRETHIL_WOOD))
        assertTrue(materialsPresent.contains(MaterialType.ELVEN_SAIL))
        assertTrue(materialsPresent.contains(MaterialType.ELVEN_SAIL_PLAIN))
        assertTrue(materialsPresent.contains(MaterialType.DECK_PLANKS))
        assertTrue(materialsPresent.contains(MaterialType.GILDED_TRIM))
        assertTrue(materialsPresent.contains(MaterialType.SILVER_MITHRIL))
        assertTrue(materialsPresent.contains(MaterialType.LANTERN_GLOW))
        assertTrue(materialsPresent.contains(MaterialType.RIGGING_ROPE))
        assertTrue(materialsPresent.contains(MaterialType.SILMARIL_GEM))
        assertTrue("Expected silver lanterns along rails & rigging", model.lanternPositions.size >= 10)

        val helmsmanMeshes = model.subMeshes.filter { it.name.startsWith("ship_helmsman_") }
        assertTrue("Expected Earendil helmsman submeshes aboard Vingilot", helmsmanMeshes.size >= 9)
        val helmsmanSkin = helmsmanMeshes.firstOrNull { it.material == MaterialType.EARENDIL_SKIN_HAIR }
        assertTrue("Expected helmsman skin/hands mesh aboard Vingilot", helmsmanSkin != null)
        var maxSkinZ = Float.NEGATIVE_INFINITY
        for (v in 0 until helmsmanSkin!!.vertexCount) {
            val z = helmsmanSkin.vertices[v * SubMesh.FLOATS_PER_VERTEX + 2]
            if (z > maxSkinZ) maxSkinZ = z
        }
        assertTrue("Helmsman hands should reach forward to the ship wheel (z ~ -1.69), maxZ=$maxSkinZ", maxSkinZ > -1.72f)

        val shipHull = model.subMeshes.firstOrNull { it.name == "vingilot_hull_nimbrethil" }
        val heraldicSails = model.subMeshes.firstOrNull { it.name == "vingilot_heraldic_sails" }
        assertTrue(shipHull != null && heraldicSails != null)
        var maxWingY = Float.NEGATIVE_INFINITY
        for (v in 0 until shipHull!!.vertexCount) {
            val x = shipHull.vertices[v * SubMesh.FLOATS_PER_VERTEX]
            val y = shipHull.vertices[v * SubMesh.FLOATS_PER_VERTEX + 1]
            val z = shipHull.vertices[v * SubMesh.FLOATS_PER_VERTEX + 2]
            if (z in 0.0f..2.1f && kotlin.math.abs(x) > 0.65f && y > maxWingY) {
                maxWingY = y
            }
        }
        var minSquareSailY = Float.POSITIVE_INFINITY
        for (v in 0 until heraldicSails!!.vertexCount) {
            val y = heraldicSails.vertices[v * SubMesh.FLOATS_PER_VERTEX + 1]
            if (y < minSquareSailY) minSquareSailY = y
        }
        assertTrue("Swan wing crest ($maxWingY) must clear lower heraldic sails ($minSquareSailY)", maxWingY <= 1.34f && minSquareSailY >= 1.37f)

        for (sub in model.subMeshes) {
            assertEquals(0, sub.vertices.size % SubMesh.FLOATS_PER_VERTEX)
            assertEquals(0, sub.indices.size % 3)
            for (f in sub.vertices) {
                assertFalse("Vertex attribute contains NaN in ${sub.name}", f.isNaN())
            }
            for (idx in sub.indices) {
                assertTrue("Index out of bounds in ${sub.name}", idx in 0 until sub.vertexCount)
            }
        }
    }

    @Test
    fun buildCompleteEarendil_hasValidGeometryAndWindCloak() {
        val hero = EarendilCharacterBuilder.buildCompleteEarendil()

        assertTrue("Expected at least 10 submeshes", hero.subMeshes.size >= 10)
        assertTrue("Expected detailed hero vertex count", hero.stats.vertexCount > 3500)
        assertTrue("Expected detailed hero triangle count", hero.stats.triangleCount > 5000)

        val materialsPresent = hero.subMeshes.map { it.material }.toSet()
        assertTrue(materialsPresent.contains(MaterialType.EARENDIL_SKIN_HAIR))
        assertTrue(materialsPresent.contains(MaterialType.EARENDIL_HAIR))
        assertTrue(materialsPresent.contains(MaterialType.EARENDIL_CHAINMAIL))
        assertTrue(materialsPresent.contains(MaterialType.EARENDIL_SURCOAT))
        assertTrue(materialsPresent.contains(MaterialType.EARENDIL_CLOAK))
        assertTrue(materialsPresent.contains(MaterialType.EARENDIL_GEAR))
        assertTrue(materialsPresent.contains(MaterialType.EARENDIL_EMERALD))
        assertTrue(materialsPresent.contains(MaterialType.SILMARIL_GEM))
        assertTrue(materialsPresent.contains(MaterialType.ELVEN_SAIL))

        val cloak = hero.subMeshes.firstOrNull { it.material == MaterialType.EARENDIL_CLOAK }
        assertTrue("Cloak submesh must exist", cloak != null)
        assertTrue("Cloak must animate with wind shader", cloak!!.isSail)

        val hair = hero.subMeshes.firstOrNull { it.material == MaterialType.EARENDIL_HAIR }
        assertTrue("Hair submesh must exist", hair != null)
        assertTrue("Hair must animate with wind shader", hair!!.isSail)
        var maxHairWeight = 0f
        var backHairChecked = 0
        for (v in 0 until hair.vertexCount) {
            val base = v * SubMesh.FLOATS_PER_VERTEX
            val y = hair.vertices[base + 1]
            val z = hair.vertices[base + 2]
            val nz = hair.vertices[base + 5]
            val w = hair.vertices[base + 11]
            if (w > maxHairWeight) maxHairWeight = w
            if (z < -0.10f && y < 1.56f) {
                backHairChecked++
                assertTrue("Back hair must flow aft of torso/cloak (z=$z, y=$y)", z < -0.18f)
                assertTrue("Back hair wind normals must point aft (-Z), nz=$nz", nz < -0.5f)
            }
        }
        assertTrue("Hair tips must have strong clothWeight for wind billows", maxHairWeight > 0.8f)
        assertTrue("Expected back hair vertices below shoulders to be validated", backHairChecked > 20)

        var maxClothWeight = 0f
        for (v in 0 until cloak.vertexCount) {
            val w = cloak.vertices[v * SubMesh.FLOATS_PER_VERTEX + 11]
            if (w > maxClothWeight) maxClothWeight = w
        }
        assertTrue("Cloak hem must have positive clothWeight for wind billows", maxClothWeight > 0.7f)

        for (sub in hero.subMeshes) {
            assertEquals(0, sub.vertices.size % SubMesh.FLOATS_PER_VERTEX)
            assertEquals(0, sub.indices.size % 3)
            for (f in sub.vertices) {
                assertFalse("Vertex attribute contains NaN in ${sub.name}", f.isNaN())
            }
            for (idx in sub.indices) {
                assertTrue("Index out of bounds in ${sub.name}", idx in 0 until sub.vertexCount)
            }
        }
    }

    @Test
    fun buildCompleteMiniVingilot_hasSingleSailAndSeatedHelmsman() {
        val mini = MiniVingilotBuilder.buildCompleteMiniVingilot()

        assertTrue("Expected at least 16 submeshes", mini.subMeshes.size >= 16)
        assertTrue("Expected rich vertex count", mini.stats.vertexCount > 3500)
        assertTrue("Expected rich triangle count", mini.stats.triangleCount > 5000)

        val sails = mini.subMeshes.filter { it.material == MaterialType.ELVEN_SAIL && it.isSail }
        assertEquals("Mini Vingilot must have exactly one main heraldic sail", 1, sails.size)

        val miniHull = mini.subMeshes.firstOrNull { it.name == "mini_vingilot_hull_nimbrethil" }
        assertTrue(miniHull != null)
        var maxMiniWingY = Float.NEGATIVE_INFINITY
        for (v in 0 until miniHull!!.vertexCount) {
            val x = miniHull.vertices[v * SubMesh.FLOATS_PER_VERTEX]
            val y = miniHull.vertices[v * SubMesh.FLOATS_PER_VERTEX + 1]
            val z = miniHull.vertices[v * SubMesh.FLOATS_PER_VERTEX + 2]
            if (z in -0.5f..1.7f && kotlin.math.abs(x) > 0.45f && y < 2.0f && y > maxMiniWingY) {
                maxMiniWingY = y
            }
        }
        var minMiniSailY = Float.POSITIVE_INFINITY
        val mainMiniSail = sails.first()
        for (v in 0 until mainMiniSail.vertexCount) {
            val y = mainMiniSail.vertices[v * SubMesh.FLOATS_PER_VERTEX + 1]
            if (y < minMiniSailY) minMiniSailY = y
        }
        assertTrue("Mini Vingilot wing crest ($maxMiniWingY) must clear sail foot ($minMiniSailY)", maxMiniWingY <= 1.16f && minMiniSailY >= 1.23f)

        val seatedMeshes = mini.subMeshes.filter { it.name.startsWith("mini_helmsman_") }
        assertTrue("Expected seated Earendil submeshes aboard Mini Vingilot", seatedMeshes.size >= 9)

        val seatedSkin = seatedMeshes.firstOrNull { it.material == MaterialType.EARENDIL_SKIN_HAIR }
        assertTrue("Expected seated Earendil skin/hands mesh", seatedSkin != null)
        var maxHandZ = Float.NEGATIVE_INFINITY
        var minHandY = Float.POSITIVE_INFINITY
        for (v in 0 until seatedSkin!!.vertexCount) {
            val y = seatedSkin.vertices[v * SubMesh.FLOATS_PER_VERTEX + 1]
            val z = seatedSkin.vertices[v * SubMesh.FLOATS_PER_VERTEX + 2]
            if (z > maxHandZ) maxHandZ = z
            if (y < minHandY) minHandY = y
        }
        assertTrue("Seated hands should reach forward to tiller/steering oar (z ~ -1.00), maxZ=$maxHandZ", maxHandZ > -1.06f)
        assertTrue("Seated Earendil height should stay compact above bench, minY=$minHandY", minHandY > 0.48f)

        val goldMesh = mini.subMeshes.firstOrNull { it.name == "mini_vingilot_pure_gold_oars_trim" }
        assertTrue("Expected gold trim/oars submesh", goldMesh != null)
        for (v in 0 until goldMesh!!.vertexCount) {
            val x = goldMesh.vertices[v * SubMesh.FLOATS_PER_VERTEX]
            val y = goldMesh.vertices[v * SubMesh.FLOATS_PER_VERTEX + 1]
            val z = goldMesh.vertices[v * SubMesh.FLOATS_PER_VERTEX + 2]
            if (z in -0.8f..1.4f && y < 1.2f) {
                assertTrue("Stowed oars midship must stay inboard (|x|<0.45), x=$x, y=$y, z=$z", kotlin.math.abs(x) < 0.45f)
                assertTrue("Stowed oars midship must stay above thwarts (y>0.48), x=$x, y=$y, z=$z", y > 0.48f)
            }
        }

        for (sub in mini.subMeshes) {
            assertEquals(0, sub.vertices.size % SubMesh.FLOATS_PER_VERTEX)
            assertEquals(0, sub.indices.size % 3)
            for (f in sub.vertices) {
                assertFalse("Vertex attribute contains NaN in ${sub.name}", f.isNaN())
            }
            for (idx in sub.indices) {
                assertTrue("Index out of bounds in ${sub.name}", idx in 0 until sub.vertexCount)
            }
        }
    }
}
