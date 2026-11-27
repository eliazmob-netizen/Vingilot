package com.example.threed.mesh

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

internal object EarendilGearBuilder {

    fun buildPedestal(gear: MeshBuilder, silver: MeshBuilder) {
        // Two-stepped dark slate pedestal disc (Bottom-Right Slate quadrant [0.56..0.94, 0.56..0.94])
        val segs = 32
        addDiscCylinder(gear, yBottom = -0.14f, yTop = -0.06f, rBottom = 0.86f, rTop = 0.82f, segs = segs, uMin = 0.56f, uMax = 0.94f, vMin = 0.56f, vMax = 0.94f)
        addDiscCylinder(gear, yBottom = -0.06f, yTop = 0.0f, rBottom = 0.74f, rTop = 0.72f, segs = segs, uMin = 0.56f, uMax = 0.94f, vMin = 0.56f, vMax = 0.94f)

        // Silver star-compass rim ring around upper pedestal step
        val rimPts = ArrayList<Vec3>(segs + 1)
        val rimR = ArrayList<Float>(segs + 1)
        for (i in 0..segs) {
            val a = (i.toFloat() / segs) * PI.toFloat() * 2f
            rimPts.add(Vec3(sin(a) * 0.73f, 0.002f, cos(a) * 0.73f))
            rimR.add(0.016f)
        }
        silver.addTube(rimPts, rimR, sides = 6, capEnds = false)
    }

    fun buildSwordAndChalcedonyScabbard(
        gear: MeshBuilder,
        silver: MeshBuilder,
        yShift: Float = 0f,
        seated: Boolean = false,
    ) {
        // Angled from left hip (+X) down & backward along thigh (or gently aft when seated)
        val scabbardTop = Vec3(0.24f, 1.00f + yShift, 0.08f)
        val scabbardMid = if (seated) {
            Vec3(0.32f, 0.36f, -0.18f)
        } else {
            Vec3(0.32f, 0.66f, -0.08f)
        }
        val scabbardTip = if (seated) {
            Vec3(0.38f, 0.24f, -0.44f)
        } else {
            Vec3(0.38f, 0.30f, -0.24f)
        }

        // Pale translucent blue Chalcedony scabbard (Top-Right quadrant [0.56..0.94, 0.06..0.44])
        EarendilCharacterBuilder.addAtlasTube(
            gear,
            points = listOf(scabbardTop, scabbardMid, scabbardTip),
            radii = listOf(0.032f, 0.028f, 0.016f),
            sides = 8,
            uMin = 0.56f, uMax = 0.94f, vMin = 0.06f, vMax = 0.44f,
        )
        // Silver scabbard locket & tip chape
        silver.addTube(listOf(scabbardTop, scabbardTop + (scabbardMid - scabbardTop) * 0.14f), listOf(0.036f, 0.034f), sides = 8)
        silver.addTube(listOf(scabbardTip - (scabbardTip - scabbardMid) * 0.22f, scabbardTip), listOf(0.025f, 0.010f), sides = 8)

        // Sword Hilt rising upward-forward from scabbard mouth (with silver crossguard & pommel)
        val axis = (scabbardTop - scabbardTip).normalized()
        val guardPos = scabbardTop + axis * 0.03f
        val gripEnd = guardPos + axis * 0.17f
        val pommelPos = gripEnd + axis * 0.035f

        val guardSide = axis.cross(Vec3(0f, 1f, 0f)).normalized()
        silver.addTube(listOf(guardPos - guardSide * 0.105f, guardPos, guardPos + guardSide * 0.105f), listOf(0.012f, 0.020f, 0.012f), sides = 8)
        // Pale chalcedony/silver grip + silver pommel
        EarendilCharacterBuilder.addAtlasTube(gear, listOf(guardPos, gripEnd), listOf(0.018f, 0.016f), sides = 8, uMin = 0.56f, uMax = 0.94f, vMin = 0.06f, vMax = 0.44f)
        silver.addTube(listOf(gripEnd, pommelPos), listOf(0.026f, 0.020f), sides = 8)
    }

    fun buildDragonHornBowAndQuiver(
        gear: MeshBuilder,
        silver: MeshBuilder,
        fletching: MeshBuilder,
        yShift: Float = 0f,
    ) {
        // 1. Curved Ivory Dragon-Horn Recurve Bow across back (top tip above left shoulder +X, bottom tip -X)
        // Mapped to Bottom-Left Ivory sub-quadrant [0.04..0.22, 0.56..0.94]
        val bowPts = ArrayList<Vec3>(15)
        val bowR = ArrayList<Float>(15)
        for (i in 0..14) {
            val s = (i / 14f) * 2f - 1f // -1 (lower right tip) -> +1 (upper left tip)
            val x = s * 0.40f + 0.06f
            val y = (1.56f + s * 0.66f + yShift).coerceAtLeast(0.14f)
            // Classic recurve profile: belly forward toward back, tips sweeping gracefully aft
            val recurveZ = -0.255f - 0.10f * sin(s * PI.toFloat() * 0.5f).let { it * it } + 0.05f * (1f - s * s)
            bowPts.add(Vec3(x, y, recurveZ))
            bowR.add(0.024f * (1f - 0.58f * s * s) + 0.007f)
        }
        EarendilCharacterBuilder.addAtlasTube(gear, bowPts, bowR, sides = 8, uMin = 0.04f, uMax = 0.22f, vMin = 0.56f, vMax = 0.94f)
        // Silver grip & tip nocks + taut silver bowstring
        silver.addTube(listOf(bowPts[6], bowPts[8]), listOf(0.027f, 0.027f), sides = 8)
        silver.addTube(listOf(bowPts.first(), bowPts.last()), listOf(0.004f, 0.004f), sides = 5, capEnds = false)

        // 2. Leather Quiver behind right shoulder (-X) with 5 Black Ebony Arrows & White Swan Fletching
        val qBase = Vec3(-0.08f, 1.18f + yShift, -0.245f)
        val qTop = Vec3(-0.24f, 1.66f + yShift, -0.225f)
        EarendilCharacterBuilder.addAtlasTube(gear, listOf(qBase, qTop), listOf(0.046f, 0.060f), sides = 10, uMin = 0.06f, uMax = 0.44f, vMin = 0.06f, vMax = 0.44f)
        silver.addTube(listOf(qTop - (qTop - qBase) * 0.12f, qTop), listOf(0.063f, 0.064f), sides = 10)

        val arrowOffsets = listOf(
            Vec3(-0.020f, 0f, -0.015f),
            Vec3(0.018f, 0f, -0.010f),
            Vec3(-0.005f, 0f, 0.020f),
            Vec3(0.026f, 0f, 0.016f),
            Vec3(-0.025f, 0f, 0.012f),
        )
        val qAxis = (qTop - qBase).normalized()
        for (off in arrowOffsets) {
            val aStart = qTop - qAxis * 0.04f + off
            val aEnd = qTop + qAxis * 0.26f + off * 1.4f
            // Ebony shaft (Bottom-Left Ebony sub-quadrant [0.28..0.46, 0.56..0.94])
            EarendilCharacterBuilder.addAtlasTube(gear, listOf(aStart, aEnd), listOf(0.006f, 0.006f), sides = 5, uMin = 0.28f, uMax = 0.46f, vMin = 0.56f, vMax = 0.94f)
            // White swan-feather fletching fins
            val fStart = aEnd - qAxis * 0.11f
            val sideV = qAxis.cross(Vec3(0f, 0f, 1f)).normalized()
            for (fin in intArrayOf(-1, 1)) {
                val p0 = fletching.addVertex(fStart, Vec3(0f, 0f, 1f), 0.1f, 0.1f)
                val p1 = fletching.addVertex(aEnd, Vec3(0f, 0f, 1f), 0.1f, 0.9f)
                val p2 = fletching.addVertex(aEnd - qAxis * 0.01f + sideV * (fin * 0.026f), Vec3(0f, 0f, 1f), 0.9f, 0.9f)
                val p3 = fletching.addVertex(fStart + qAxis * 0.02f + sideV * (fin * 0.022f), Vec3(0f, 0f, 1f), 0.9f, 0.1f)
                fletching.addQuad(p0, p1, p2, p3)
                fletching.addQuad(p0, p3, p2, p1) // double-sided vane
            }
        }
    }

    fun buildRuneShield(shieldFace: MeshBuilder, silver: MeshBuilder) {
        // Large convex round shield resting upright beside right leg (-X) at x=-0.50, y=0.45, z=-0.04
        val center = Vec3(-0.50f, 0.46f, -0.02f)
        val radius = 0.45f
        val normalDir = Vec3(-0.78f, 0.12f, 0.62f).normalized()
        val rightDir = Vec3(0f, 1f, 0f).cross(normalDir).normalized()
        val upDir = normalDir.cross(rightDir).normalized()

        val rings = 8
        val segs = 24
        // Front face with Tolkien Earendil diamond star emblem mapped cleanly across [0..1, 0..1]
        shieldFace.addGrid(cols = segs + 1, rows = rings + 1, flipWinding = true) { c, r ->
            val rho = r.toFloat() / rings
            val ang = (c.toFloat() / segs) * PI.toFloat() * 2f
            val lx = cos(ang) * rho * radius
            val ly = sin(ang) * rho * radius
            val bulge = (1f - rho * rho) * 0.075f
            val pos = center + rightDir * lx + upDir * ly + normalDir * bulge
            val u = 0.5f + (cos(ang) * rho) * 0.48f
            val v = 0.5f - (sin(ang) * rho) * 0.48f
            shieldFace.addVertex(pos, normalDir, u, v)
        }
        // Back face
        shieldFace.addGrid(cols = segs + 1, rows = rings + 1, flipWinding = false) { c, r ->
            val rho = r.toFloat() / rings
            val ang = (c.toFloat() / segs) * PI.toFloat() * 2f
            val lx = cos(ang) * rho * radius
            val ly = sin(ang) * rho * radius
            val bulge = (1f - rho * rho) * 0.055f - 0.025f
            val pos = center + rightDir * lx + upDir * ly + normalDir * bulge
            shieldFace.addVertex(pos, normalDir * -1f, 0.05f, 0.05f)
        }

        // Silver rune-scored outer rim & central shield boss
        val rimPts = ArrayList<Vec3>(segs + 1)
        val rimR = ArrayList<Float>(segs + 1)
        for (i in 0..segs) {
            val ang = (i.toFloat() / segs) * PI.toFloat() * 2f
            rimPts.add(center + rightDir * (cos(ang) * radius) + upDir * (sin(ang) * radius))
            rimR.add(0.024f)
        }
        silver.addTube(rimPts, rimR, sides = 8, capEnds = false)
        silver.addTube(
            points = listOf(center + normalDir * 0.06f, center + normalDir * 0.135f),
            radii = listOf(0.085f, 0.018f),
            sides = 14,
        )
    }

    fun buildSwanHelmAtFeet(silver: MeshBuilder, swanPlume: MeshBuilder) {
        // Tall silver & adamant helm resting on the pedestal in front of his boots (x=0.0, y=0.0, z=+0.34)
        val base = Vec3(0f, 0.0f, 0.34f)
        val rows = 10
        val segs = 20
        silver.addGrid(cols = segs + 1, rows = rows + 1, flipWinding = true) { c, r ->
            val v = r.toFloat() / rows // 0 (bottom rim) -> 1 (pointed crown)
            val ang = (c.toFloat() / segs) * PI.toFloat() * 2f
            // Leave front face-opening gap for |ang| < 0.55 on lower half (v < 0.52)
            val openFace = if (v < 0.52f) 0.42f * (1f - v / 0.52f) else 0f
            val a = openFace + (c.toFloat() / segs) * (PI.toFloat() * 2f - openFace * 2f)
            val radius = (0.115f - 0.030f * v * v) * (if (v > 0.72f) (1f - ((v - 0.72f) / 0.28f).pow(1.6f) * 0.85f) else 1f)
            val y = base.y + v * 0.25f
            val x = base.x + sin(a) * radius
            val z = base.z + cos(a) * radius * 1.12f
            silver.addVertex(Vec3(x, y, z), Vec3(sin(a), 0.3f * v, cos(a)).normalized(), c.toFloat() / segs, v)
        }
        // Sculpted miniature silver swan body & curved neck crowning the helm
        val swanNeck = listOf(
            base + Vec3(0f, 0.23f, 0.01f),
            base + Vec3(0f, 0.30f, -0.02f),
            base + Vec3(0f, 0.39f, 0.02f),
            base + Vec3(0f, 0.43f, 0.06f),
            base + Vec3(0f, 0.40f, 0.095f),
        )
        silver.addTube(swanNeck, listOf(0.034f, 0.024f, 0.018f, 0.020f, 0.008f), sides = 8)
        // Twin delicate swan-wing crest blades rising off the helm
        for (side in intArrayOf(-1, 1)) {
            val sF = side.toFloat()
            swanPlume.addTube(
                points = listOf(
                    base + Vec3(sF * 0.03f, 0.23f, 0.00f),
                    base + Vec3(sF * 0.07f, 0.35f, -0.06f),
                    base + Vec3(sF * 0.09f, 0.45f, -0.11f),
                ),
                radii = listOf(0.024f, 0.018f, 0.005f),
                sides = 6,
            )
        }
    }

    private fun addDiscCylinder(
        builder: MeshBuilder,
        yBottom: Float,
        yTop: Float,
        rBottom: Float,
        rTop: Float,
        segs: Int,
        uMin: Float,
        uMax: Float,
        vMin: Float,
        vMax: Float,
    ) {
        val uMid = (uMin + uMax) * 0.5f
        val vMid = (vMin + vMax) * 0.5f
        val uRad = (uMax - uMin) * 0.45f
        val vRad = (vMax - vMin) * 0.45f

        val topCenter = builder.addVertex(Vec3(0f, yTop, 0f), Vec3(0f, 1f, 0f), uMid, vMid)
        val botCenter = builder.addVertex(Vec3(0f, yBottom, 0f), Vec3(0f, -1f, 0f), uMid, vMid)
        val topRing = IntArray(segs + 1)
        val botRing = IntArray(segs + 1)
        val sideTopRing = IntArray(segs + 1)
        val sideBotRing = IntArray(segs + 1)

        for (i in 0..segs) {
            val a = (i.toFloat() / segs) * PI.toFloat() * 2f
            val sx = sin(a)
            val cz = cos(a)
            val uC = uMid + sx * uRad
            val vC = vMid + cz * vRad
            topRing[i] = builder.addVertex(Vec3(sx * rTop, yTop, cz * rTop), Vec3(0f, 1f, 0f), uC, vC)
            botRing[i] = builder.addVertex(Vec3(sx * rBottom, yBottom, cz * rBottom), Vec3(0f, -1f, 0f), uC, vC)
            val sNorm = Vec3(sx, 0.1f, cz).normalized()
            sideTopRing[i] = builder.addVertex(Vec3(sx * rTop, yTop, cz * rTop), sNorm, uMin + (i.toFloat() / segs) * (uMax - uMin), vMin)
            sideBotRing[i] = builder.addVertex(Vec3(sx * rBottom, yBottom, cz * rBottom), sNorm, uMin + (i.toFloat() / segs) * (uMax - uMin), vMax)
        }
        for (i in 0 until segs) {
            builder.addTriangle(topCenter, topRing[i], topRing[i + 1])
            builder.addTriangle(botCenter, botRing[i + 1], botRing[i])
            builder.addQuad(sideTopRing[i], sideBotRing[i], sideBotRing[i + 1], sideTopRing[i + 1])
        }
    }
}
