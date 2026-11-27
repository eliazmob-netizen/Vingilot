package com.example.threed.mesh

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

object VingilotHullBuilder {

    /**
     * Parametric hull station profile along Z in [-2.55, +2.70].
     * Returns (halfBeam, keelY, sheerY, deckY)
     */
    private fun hullStation(t: Float): FloatArray {
        // t = 0 (stern, z=-2.55) to t = 1 (bow, z=+2.70)
        val z = -2.55f + t * 5.25f

        // Graceful elven teardrop beam: slender at bow, full midship, tapered stern
        val beamEnv = sin(t.pow(0.82f) * PI.toFloat()).coerceAtLeast(0f).pow(0.78f)
        val halfBeam = (0.045f + 0.74f * beamEnv).coerceAtLeast(0.03f)

        // Keel line curves upward gently at bow & stern
        val keelRocker = if (t > 0.78f) {
            val u = (t - 0.78f) / 0.22f
            0.42f * u * u
        } else if (t < 0.18f) {
            val u = (0.18f - t) / 0.18f
            0.38f * u * u
        } else {
            0f
        }
        val keelY = -0.34f + keelRocker

        // Sheer line sweeps up gracefully at bow and rises higher into stern-castle
        val bowRise = (t - 0.48f).coerceAtLeast(0f).let { it * it * 1.45f }
        val sternRise = (0.45f - t).coerceAtLeast(0f).let { it * it * 2.15f }
        val sheerY = 0.44f + bowRise + sternRise

        // Main deck sits slightly below sheer (bulwark height)
        val deckY = if (t < 0.28f) {
            // Raised aft quarterdeck
            0.50f + (0.28f - t) * 0.95f
        } else if (t > 0.80f) {
            // Raised foredeck
            0.34f + (t - 0.80f) * 0.85f
        } else {
            0.32f + 0.04f * cos((t - 0.54f) * PI.toFloat())
        }

        return floatArrayOf(z, halfBeam, keelY, sheerY, deckY)
    }

    data class HullBuildResult(
        val subMeshes: List<SubMesh>,
        val lanternPositions: List<FloatArray>,
    )

    fun buildHullSubMeshes(): HullBuildResult {
        val woodHull = MeshBuilder("vingilot_hull_nimbrethil", MaterialType.NIMBRETHIL_WOOD)
        val deckMesh = MeshBuilder("vingilot_deck_planks", MaterialType.DECK_PLANKS)
        val goldMesh = MeshBuilder("vingilot_pure_gold_oars_trim", MaterialType.GILDED_TRIM)
        val silverMesh = MeshBuilder("vingilot_silver_lantern_frames", MaterialType.SILVER_MITHRIL)
        val lanternGlowMesh = MeshBuilder("vingilot_silver_lantern_cores", MaterialType.LANTERN_GLOW)
        val lanternPositions = ArrayList<FloatArray>()

        buildMainHullShell(woodHull)
        buildKeelAndSwanProw(woodHull, goldMesh, silverMesh)
        buildSwanWings(woodHull, silverMesh)
        buildSternTailAndLanterns(woodHull, silverMesh, lanternGlowMesh, lanternPositions)
        buildDeckAndFittings(deckMesh, woodHull, goldMesh, silverMesh)
        buildPureGoldOarsAndRudder(goldMesh, silverMesh)

        return HullBuildResult(
            subMeshes = listOf(
                woodHull.build(recomputeSmoothNormals = true),
                deckMesh.build(recomputeSmoothNormals = false),
                goldMesh.build(recomputeSmoothNormals = true),
                silverMesh.build(recomputeSmoothNormals = true),
                lanternGlowMesh.build(recomputeSmoothNormals = false),
            ),
            lanternPositions = lanternPositions,
        )
    }

    private fun buildMainHullShell(hull: MeshBuilder) {
        val stations = 38
        val profileSteps = 11 // per side from keel -> sheer -> inner bulwark lip

        // Port (-1) and Starboard (+1) outer hull + inner bulwark
        for (side in intArrayOf(-1, 1)) {
            hull.addGrid(cols = stations, rows = profileSteps, flipWinding = side < 0) { c, r ->
                val t = c.toFloat() / (stations - 1)
                val (z, halfBeam, keelY, sheerY, deckY) = hullStation(t)

                // s from 0 (keel) to 1 (outer sheer), then r=10 turns inward to inner bulwark
                val p: Vec3
                val vCoord: Float
                if (r <= 8) {
                    val s = r / 8f
                    // Wineglass hull curve with subtle clinker strake ridges
                    val flare = sin(s * PI.toFloat() * 0.56f).coerceAtLeast(0f).pow(0.75f)
                    val tumblehome = if (s > 0.72f) (s - 0.72f) * 0.14f else 0f
                    val clinkerRidge = sin(s * PI.toFloat() * 8f) * 0.011f * sin(t * PI.toFloat())
                    val x = side * ((halfBeam * (flare - tumblehome) + clinkerRidge).coerceAtLeast(0.012f))
                    val y = keelY + (sheerY - keelY) * s.coerceAtLeast(0f).pow(1.12f)
                    p = Vec3(x, y, z)
                    vCoord = s * 1.4f
                } else if (r == 9) {
                    // Gunwale cap outer top
                    val x = side * (halfBeam * 0.96f + 0.025f)
                    p = Vec3(x, sheerY + 0.03f, z)
                    vCoord = 1.52f
                } else {
                    // Inner bulwark dropping down to deck level
                    val x = side * (halfBeam * 0.90f)
                    p = Vec3(x, deckY - 0.02f, z)
                    vCoord = 1.70f
                }
                hull.addVertex(
                    p = p,
                    n = Vec3(side.toFloat(), 0.15f, 0f).normalized(),
                    u = t * 4.5f,
                    v = vCoord,
                )
            }
        }
    }

    private fun buildKeelAndSwanProw(hull: MeshBuilder, gold: MeshBuilder, silver: MeshBuilder) {
        // Continuous keel spine from sternpost through bow into high curved Swan Neck
        val keelPts = ArrayList<Vec3>()
        val keelRadii = ArrayList<Float>()

        // Aft keel to midships to bow stem
        for (i in 0..24) {
            val t = i / 24f
            val (z, _, keelY, _, _) = hullStation(t)
            keelPts.add(Vec3(0f, keelY - 0.03f, z))
            keelRadii.add(0.055f + 0.015f * sin(t * PI.toFloat()))
        }

        // Rising graceful S-curve Swan Neck at bow (Z from 2.70 out to 3.40, Y up to 1.88)
        val neckSteps = 18
        for (i in 1..neckSteps) {
            val s = i.toFloat() / neckSteps
            val y = 0.40f + s * 1.52f
            val z = 2.70f + sin(s * PI.toFloat() * 0.85f) * 0.62f + (s * s) * 0.18f
            val r = 0.095f * (1f - 0.42f * s) + 0.025f * sin(s * PI.toFloat() * 2f)
            keelPts.add(Vec3(0f, y, z))
            keelRadii.add(r)
        }
        hull.addTube(keelPts, keelRadii, sides = 12, uScale = 1f, vScale = 0.8f)

        // Sculpted Swan Head & Curved Beak
        val headBase = keelPts.last()
        val headPts = listOf(
            headBase,
            headBase + Vec3(0f, 0.09f, 0.10f),
            headBase + Vec3(0f, 0.06f, 0.24f),
            headBase + Vec3(0f, -0.02f, 0.36f),
            headBase + Vec3(0f, -0.09f, 0.45f),
        )
        val headRadii = listOf(0.072f, 0.082f, 0.058f, 0.030f, 0.010f)
        hull.addTube(headPts, headRadii, sides = 12, uScale = 1f, vScale = 1.5f)

        // Silver-and-Gold Swan Crown & Neck Collar Ring
        val collarCenter = keelPts[keelPts.size - 12]
        silver.addTube(
            points = listOf(collarCenter + Vec3(0f, -0.04f, -0.01f), collarCenter + Vec3(0f, 0.04f, 0.01f)),
            radii = listOf(0.105f, 0.105f),
            sides = 14,
        )
        val crestPts = listOf(
            headBase + Vec3(0f, 0.06f, -0.04f),
            headBase + Vec3(0f, 0.18f, 0.03f),
            headBase + Vec3(0f, 0.13f, 0.18f),
        )
        gold.addTube(crestPts, listOf(0.024f, 0.032f, 0.010f), sides = 8)

        // Silver sheer rubbing strake along both gunwales
        for (side in intArrayOf(-1, 1)) {
            val strakePts = ArrayList<Vec3>()
            val strakeR = ArrayList<Float>()
            for (i in 0..30) {
                val t = i / 30f
                val (z, halfBeam, _, sheerY, _) = hullStation(t)
                strakePts.add(Vec3(side * (halfBeam * 0.98f + 0.028f), sheerY + 0.015f, z))
                strakeR.add(0.026f)
            }
            silver.addTube(strakePts, strakeR, sides = 8, uScale = 1f, vScale = 1.2f)
        }
    }

    private fun buildSwanWings(hull: MeshBuilder, silver: MeshBuilder) {
        // High sweeping crescent swan wings (matching classic Tolkien Vingilot painting):
        // 1. Solid sculpted wing arm / breast ridge hugging the upper fore-hull and arching steeply aft-upward
        // 2. Three shingled tiers of broad, flat, rounded-tip carved feather blades (Primary, Secondary Coverts, Shoulder Coverts)
        for (side in intArrayOf(-1, 1)) {
            val sF = side.toFloat()

            // Carved wing-shoulder arm sweeping from the bow breast (z=2.12) outward & upward along the sheer
            val armPts = ArrayList<Vec3>(14)
            val armRadii = ArrayList<Float>(14)
            for (i in 0..13) {
                val u = i / 13f
                val z = 2.12f - u * 2.02f // 2.12 -> +0.10
                val tHull = ((z + 2.55f) / 5.25f).coerceIn(0.05f, 0.96f)
                val (_, halfBeam, _, sheerY, _) = hullStation(tHull)
                val sweepUp = u.coerceAtLeast(0f).pow(1.40f)
                val x = sF * (halfBeam * 0.92f + 0.05f + sin(u * PI.toFloat() * 0.72f).coerceAtLeast(0f) * 0.18f)
                val y = sheerY - 0.05f + sweepUp * 0.52f + sin(u * PI.toFloat() * 0.5f) * 0.11f
                armPts.add(Vec3(x, y, z))
                armRadii.add(0.068f * (1f - 0.62f * u) + 0.017f)
            }
            hull.addTube(armPts, armRadii, sides = 10, uScale = 1f, vScale = 1.4f)

            // Slender silver trim accent along the inner-upper wing shoulder crease
            val trimPts = armPts.take(9).mapIndexed { idx, p ->
                val u = idx / 8f
                p + Vec3(sF * 0.02f, 0.036f + u * 0.015f, 0f)
            }
            silver.addTube(trimPts, List(trimPts.size) { i -> 0.014f * (1f - i / 12f) }, sides = 6)

            // Tier 1: 8 Sculpted Primary Flight Feathers flaring outward & sweeping aft (crest <= 1.32m, well below sails)
            val primaryCount = 8
            for (i in 0 until primaryCount) {
                val frac = i.toFloat() / (primaryCount - 1) // 0 (tallest outer tip) -> 1 (lower midship trailing feather)
                val rootZ = 1.25f - frac * 1.15f // 1.25 -> +0.10
                val tRoot = ((rootZ + 2.55f) / 5.25f).coerceIn(0.08f, 0.92f)
                val (_, beamRoot, _, sheerRoot, _) = hullStation(tRoot)

                val flareOut = 0.11f + (1f - frac) * 0.18f
                val shingleX = (primaryCount - 1 - i) * 0.008f
                val p0 = Vec3(
                    sF * (beamRoot * 0.94f + flareOut * 0.45f + shingleX),
                    sheerRoot + 0.05f + (1f - frac) * 0.24f,
                    rootZ + 0.16f,
                )

                val tipY = 1.32f - frac * 0.60f // cascades smoothly 1.32 -> 0.72 cleanly below the 1.46m sail foot
                val tipZ = rootZ - (1.26f - frac * 0.42f) // sweeps gracefully aft along the waist
                val tipX = sF * (beamRoot * 0.94f + flareOut + 0.16f - frac * 0.06f + shingleX)

                // Graceful concave-upward swan feather curve (Bezier p1, p2)
                val p1 = Vec3(
                    (p0.x + tipX) * 0.5f + sF * 0.05f,
                    p0.y + (tipY - p0.y) * 0.34f,
                    p0.z + (tipZ - p0.z) * 0.52f,
                )
                val p2 = Vec3(
                    tipX - sF * 0.015f,
                    p0.y + (tipY - p0.y) * 0.78f,
                    tipZ + 0.08f,
                )
                val p3 = Vec3(tipX, tipY, tipZ)

                addCarvedFeatherBlade(
                    builder = hull,
                    p0 = p0, p1 = p1, p2 = p2, p3 = p3,
                    outHint = Vec3(sF, 0.20f, 0.14f).normalized(),
                    bladeHalfWidth = 0.088f - frac * 0.014f,
                    bladeHalfThick = 0.019f,
                    lengthSteps = 10,
                    loopSteps = 10,
                )
            }

            // Tier 2: 7 Secondary Covert Feathers shingled over the middle of the wing
            val secCount = 7
            for (i in 0 until secCount) {
                val frac = i.toFloat() / (secCount - 1)
                val rootZ = 1.62f - frac * 1.12f
                val tRoot = ((rootZ + 2.55f) / 5.25f).coerceIn(0.10f, 0.92f)
                val (_, beamRoot, _, sheerRoot, _) = hullStation(tRoot)

                val shingleX = 0.044f + (secCount - 1 - i) * 0.006f
                val p0 = Vec3(sF * (beamRoot * 0.93f + 0.05f + shingleX), sheerRoot - 0.02f + (1f - frac) * 0.12f, rootZ + 0.12f)
                val tipY = sheerRoot + 0.16f + (1f - frac) * 0.34f
                val tipZ = rootZ - (0.76f - frac * 0.22f)
                val tipX = sF * (beamRoot * 0.94f + 0.17f + (1f - frac) * 0.07f + shingleX)

                val p1 = Vec3((p0.x + tipX) * 0.5f + sF * 0.03f, p0.y + (tipY - p0.y) * 0.38f, p0.z + (tipZ - p0.z) * 0.50f)
                val p2 = Vec3(tipX, p0.y + (tipY - p0.y) * 0.78f, tipZ + 0.06f)
                val p3 = Vec3(tipX, tipY, tipZ)

                addCarvedFeatherBlade(
                    builder = hull,
                    p0 = p0, p1 = p1, p2 = p2, p3 = p3,
                    outHint = Vec3(sF, 0.22f, 0.12f).normalized(),
                    bladeHalfWidth = 0.080f,
                    bladeHalfThick = 0.018f,
                    lengthSteps = 8,
                    loopSteps = 10,
                )
            }

            // Tier 3: 6 Plump Breast/Shoulder Coverts wrapping the fore-wing onto the bow planking
            val covCount = 6
            for (i in 0 until covCount) {
                val frac = i.toFloat() / (covCount - 1)
                val rootZ = 1.98f - frac * 0.96f
                val tRoot = ((rootZ + 2.55f) / 5.25f).coerceIn(0.15f, 0.94f)
                val (_, beamRoot, _, sheerRoot, _) = hullStation(tRoot)

                val shingleX = 0.062f + (covCount - 1 - i) * 0.005f
                val p0 = Vec3(sF * (beamRoot * 0.91f + 0.03f + shingleX), sheerRoot - 0.08f + (1f - frac) * 0.06f, rootZ + 0.08f)
                val tipY = sheerRoot + 0.03f + (1f - frac) * 0.17f
                val tipZ = rootZ - (0.44f - frac * 0.08f)
                val tipX = sF * (beamRoot * 0.93f + 0.11f + (1f - frac) * 0.05f + shingleX)

                val p1 = Vec3((p0.x + tipX) * 0.5f, p0.y + (tipY - p0.y) * 0.42f, (p0.z + tipZ) * 0.5f)
                val p2 = Vec3(tipX, p0.y + (tipY - p0.y) * 0.80f, tipZ + 0.04f)
                val p3 = Vec3(tipX, tipY, tipZ)

                addCarvedFeatherBlade(
                    builder = hull,
                    p0 = p0, p1 = p1, p2 = p2, p3 = p3,
                    outHint = Vec3(sF, 0.24f, 0.10f).normalized(),
                    bladeHalfWidth = 0.072f,
                    bladeHalfThick = 0.017f,
                    lengthSteps = 7,
                    loopSteps = 8,
                )
            }
        }
    }

    private fun buildSternTailAndLanterns(
        hull: MeshBuilder,
        silver: MeshBuilder,
        lanternGlow: MeshBuilder,
        lanternPositions: MutableList<FloatArray>,
    ) {
        // High S-curved Swan Sternpost rising seamlessly out of the stern planking (matching the painting)
        val postPts = ArrayList<Vec3>(16)
        val postRadii = ArrayList<Float>(16)
        for (i in 0..15) {
            val s = i / 15f
            val y = 0.52f + s * 1.38f // rises from 0.52 up to 1.90
            val z = -2.26f - sin(s * PI.toFloat() * 0.82f).coerceAtLeast(0f) * 0.62f + s * s * 0.06f
            val r = 0.110f * (1f - 0.68f * s) + 0.022f * sin(s * PI.toFloat())
            postPts.add(Vec3(0f, y, z))
            postRadii.add(r)
        }
        hull.addTube(postPts, postRadii, sides = 12, uScale = 1f, vScale = 1.2f)

        // Slender silver collar encircling the sternpost just beneath the carved tail plumage
        val collarP = postPts[9]
        silver.addTube(
            points = listOf(collarP + Vec3(0f, -0.02f, 0.01f), collarP + Vec3(0f, 0.03f, -0.01f)),
            radii = listOf(0.064f, 0.060f),
            sides = 12,
        )

        // Upright Sculpted Swan Tail Plume: 5 tightly layered overlapping carved tail feathers fanning up & aft
        val tailConfigs = listOf(
            // (sideOffset, rootY, rootZ, tipX, tipY, tipZ, width)
            floatArrayOf(0.00f, 1.44f, -2.76f, 0.00f, 1.98f, -2.92f, 0.078f),
            floatArrayOf(-0.022f, 1.38f, -2.73f, -0.055f, 1.86f, -2.98f, 0.068f),
            floatArrayOf(+0.022f, 1.38f, -2.73f, +0.055f, 1.86f, -2.98f, 0.068f),
            floatArrayOf(-0.036f, 1.30f, -2.69f, -0.082f, 1.70f, -3.02f, 0.060f),
            floatArrayOf(+0.036f, 1.30f, -2.69f, +0.082f, 1.70f, -3.02f, 0.060f),
        )
        for ((idx, cfg) in tailConfigs.withIndex()) {
            val p0 = Vec3(cfg[0], cfg[1], cfg[2])
            val p3 = Vec3(cfg[3], cfg[4], cfg[5])
            val p1 = Vec3(p0.x + (p3.x - p0.x) * 0.35f, p0.y + (p3.y - p0.y) * 0.42f, p0.z - 0.10f)
            val p2 = Vec3(p3.x, p0.y + (p3.y - p0.y) * 0.80f, p3.z - 0.03f)
            val outHint = Vec3(cfg[3] * 1.5f, 0.30f, -1.0f).normalized()
            addCarvedFeatherBlade(
                builder = hull,
                p0 = p0, p1 = p1, p2 = p2, p3 = p3,
                outHint = outHint,
                bladeHalfWidth = cfg[6],
                bladeHalfThick = 0.022f - idx * 0.0015f,
                lengthSteps = 9,
                loopSteps = 10,
            )
        }

        // Stern silver lantern post rising cleanly from the aft counter behind the helmsman
        val sternBase = Vec3(0f, 0.78f, -2.32f)
        val sternHook = Vec3(0f, 1.54f, -2.52f)
        silver.addTube(
            points = listOf(sternBase, Vec3(0f, 1.26f, -2.44f), sternHook),
            radii = listOf(0.022f, 0.018f, 0.014f),
            sides = 8,
        )
        addSilverLantern(silver, lanternGlow, sternHook + Vec3(0f, -0.06f, 0f), scale = 1.15f, lanternPositions)

        // 3 pairs of silver rail lanterns mounted along port & starboard bulwarks
        val railTs = floatArrayOf(0.16f, 0.52f, 0.82f)
        for (side in intArrayOf(-1, 1)) {
            for (t in railTs) {
                val (z, halfBeam, _, sheerY, _) = hullStation(t)
                val postBase = Vec3(side * (halfBeam * 0.94f), sheerY + 0.01f, z)
                val postTop = postBase + Vec3(side * 0.05f, 0.22f, 0f)
                silver.addTube(listOf(postBase, postTop), listOf(0.015f, 0.012f), sides = 6)
                addSilverLantern(silver, lanternGlow, postTop + Vec3(0f, -0.04f, 0f), scale = 0.88f, lanternPositions)
            }
        }
    }

    internal fun addCarvedFeatherBlade(
        builder: MeshBuilder,
        p0: Vec3,
        p1: Vec3,
        p2: Vec3,
        p3: Vec3,
        outHint: Vec3,
        bladeHalfWidth: Float,
        bladeHalfThick: Float,
        lengthSteps: Int,
        loopSteps: Int,
    ) {
        fun bezier(s: Float): Vec3 {
            val inv = 1f - s
            return p0 * (inv * inv * inv) +
                p1 * (3f * inv * inv * s) +
                p2 * (3f * inv * s * s) +
                p3 * (s * s * s)
        }

        fun bezierDeriv(s: Float): Vec3 {
            val inv = 1f - s
            return (p1 - p0) * (3f * inv * inv) +
                (p2 - p1) * (6f * inv * s) +
                (p3 - p2) * (3f * s * s)
        }

        // Right-handed (W, U, T) with W = U x T ensures W x U = T -> flipWinding = false always faces outward
        builder.addGrid(cols = loopSteps + 1, rows = lengthSteps + 1, flipWinding = false) { c, r ->
            val s = r.toFloat() / lengthSteps
            val theta = (c.toFloat() / loopSteps) * (PI.toFloat() * 2f)

            val center = bezier(s)
            val tangent = bezierDeriv(s).normalized()
            val uProj = outHint - tangent * outHint.dot(tangent)
            val upVec = (if (uProj.length() > 1e-4f) uProj else Vec3(0f, 1f, 0f).cross(tangent)).normalized()
            val widthVec = upVec.cross(tangent).normalized()

            // Broad elliptical-tip feather contour (rounded oval tip at s=1, never a needle point)
            val tipRound = sqrt((1f - s * s).coerceAtLeast(0f))
            val widthEnv = (0.76f + 0.28f * sin(s * PI.toFloat() * 0.65f).coerceAtLeast(0f)) * tipRound
            val thickEnv = (1.0f - 0.35f * s) * tipRound

            val cosT = cos(theta)
            val sinT = sin(theta)

            // Subtle raised central feather shaft (rachis) ridge on outer carved face
            val rachis = if (sinT > 0f) {
                val centerBump = kotlin.math.exp(-cosT * cosT * 7.5f)
                centerBump * bladeHalfThick * 0.28f * thickEnv
            } else {
                0f
            }

            val wOff = cosT * bladeHalfWidth * widthEnv
            val uOff = sinT * bladeHalfThick * thickEnv + rachis
            val pos = center + widthVec * wOff + upVec * uOff
            val norm = (widthVec * cosT + upVec * sinT).normalized()

            builder.addVertex(
                p = pos,
                n = norm,
                u = (cosT * 0.5f + 0.5f),
                v = s * 1.4f,
            )
        }
    }

    fun addSilverLantern(
        silver: MeshBuilder,
        lanternGlow: MeshBuilder,
        center: Vec3,
        scale: Float = 1f,
        lanternPositions: MutableList<FloatArray>,
    ) {
        // Silver cap & base ring
        silver.addTube(
            points = listOf(center + Vec3(0f, 0.08f * scale, 0f), center + Vec3(0f, 0.13f * scale, 0f)),
            radii = listOf(0.068f * scale, 0.015f * scale),
            sides = 8,
        )
        silver.addTube(
            points = listOf(center + Vec3(0f, -0.09f * scale, 0f), center + Vec3(0f, -0.06f * scale, 0f)),
            radii = listOf(0.036f * scale, 0.060f * scale),
            sides = 8,
        )
        // 4 slender silver cage struts
        for (k in 0 until 4) {
            val a = (k / 4f) * PI.toFloat() * 2f + 0.4f
            val r = 0.054f * scale
            val ox = cos(a) * r
            val oz = sin(a) * r
            silver.addTube(
                points = listOf(center + Vec3(ox, -0.06f * scale, oz), center + Vec3(ox, 0.08f * scale, oz)),
                radii = listOf(0.006f * scale, 0.006f * scale),
                sides = 5,
            )
        }
        // Luminous lantern glass core
        lanternGlow.addBox(center + Vec3(0f, 0.01f * scale, 0f), Vec3(0.038f * scale, 0.058f * scale, 0.038f * scale))
        lanternPositions.add(floatArrayOf(center.x, center.y + 0.01f * scale, center.z))
    }

    private fun buildDeckAndFittings(
        deck: MeshBuilder,
        wood: MeshBuilder,
        gold: MeshBuilder,
        silver: MeshBuilder,
    ) {
        val stations = 32
        val across = 11

        deck.addGrid(cols = across, rows = stations, flipWinding = true) { c, r ->
            val t = r.toFloat() / (stations - 1)
            val u = (c.toFloat() / (across - 1)) * 2f - 1f // -1..+1
            val (z, halfBeam, _, _, deckY) = hullStation(t)
            val camber = (1f - u * u) * 0.045f
            val x = u * (halfBeam * 0.90f)
            deck.addVertex(
                p = Vec3(x, deckY + camber, z),
                n = Vec3(0f, 1f, 0f),
                u = (x + 0.8f) * 1.8f,
                v = z * 1.4f,
            )
        }

        // Midship cargo hatch coaming & silver frame
        wood.addBox(Vec3(0f, 0.42f, -0.45f), Vec3(0.32f, 0.08f, 0.42f))
        silver.addBox(Vec3(0f, 0.505f, -0.45f), Vec3(0.30f, 0.018f, 0.40f))

        // Foredeck step & mast partners
        wood.addBox(Vec3(0f, 0.44f, 0.15f), Vec3(0.18f, 0.05f, 0.18f))
        wood.addBox(Vec3(0f, 0.46f, 1.45f), Vec3(0.15f, 0.05f, 0.15f))

        // Aft quarterdeck helm binnacle & sculpted ship's wheel (wheel at z=-1.69, y=1.24 facing helmsman aft)
        val binnacleBase = Vec3(0f, 0.62f, -1.60f)
        val binnacleTop = Vec3(0f, 1.31f, -1.60f)
        wood.addTube(
            points = listOf(binnacleBase, Vec3(0f, 1.02f, -1.60f), binnacleTop),
            radii = listOf(0.095f, 0.062f, 0.072f),
            sides = 10,
        )
        silver.addTube(
            points = listOf(Vec3(0f, 1.28f, -1.60f), Vec3(0f, 1.35f, -1.60f)),
            radii = listOf(0.078f, 0.044f),
            sides = 10,
        )
        gold.addBox(Vec3(0f, 1.36f, -1.60f), Vec3(0.032f, 0.018f, 0.032f))

        val wheelCenter = Vec3(0f, 1.24f, -1.69f)
        val wheelRadius = 0.165f
        // Axle connecting binnacle to wheel hub
        silver.addTube(
            points = listOf(Vec3(0f, 1.24f, -1.60f), wheelCenter + Vec3(0f, 0f, -0.025f)),
            radii = listOf(0.020f, 0.026f),
            sides = 8,
        )
        wood.addTube(
            points = listOf(wheelCenter + Vec3(0f, 0f, 0.022f), wheelCenter + Vec3(0f, 0f, -0.022f)),
            radii = listOf(0.042f, 0.042f),
            sides = 10,
        )
        // Outer pure gold wheel rim
        val wheelPts = ArrayList<Vec3>(25)
        val wheelR = ArrayList<Float>(25)
        for (i in 0..24) {
            val a = (i / 24f) * PI.toFloat() * 2f
            wheelPts.add(Vec3(cos(a) * wheelRadius, wheelCenter.y + sin(a) * wheelRadius, wheelCenter.z))
            wheelR.add(0.016f)
        }
        gold.addTube(wheelPts, wheelR, sides = 8, capEnds = false)
        // 8 wooden spokes & protruding golden-tipped grip handles
        for (k in 0 until 8) {
            val a = (k / 8f) * PI.toFloat() * 2f
            val dirX = cos(a)
            val dirY = sin(a)
            val hubPt = Vec3(dirX * 0.036f, wheelCenter.y + dirY * 0.036f, wheelCenter.z)
            val rimPt = Vec3(dirX * wheelRadius, wheelCenter.y + dirY * wheelRadius, wheelCenter.z)
            val handleTip = Vec3(dirX * (wheelRadius + 0.052f), wheelCenter.y + dirY * (wheelRadius + 0.052f), wheelCenter.z)
            wood.addTube(listOf(hubPt, rimPt), listOf(0.011f, 0.010f), sides = 6)
            gold.addTube(listOf(rimPt, handleTip), listOf(0.011f, 0.013f), sides = 6)
        }
    }

    private fun buildPureGoldOarsAndRudder(gold: MeshBuilder, silver: MeshBuilder) {
        // 7 pairs of Pure Gold Oars with sculpted shafts and flattened oar blades
        val oarCount = 7
        for (side in intArrayOf(-1, 1)) {
            for (i in 0 until oarCount) {
                val t = 0.34f + (i.toFloat() / (oarCount - 1)) * 0.38f
                val (z, halfBeam, _, sheerY, _) = hullStation(t)
                val inboard = Vec3(side * (halfBeam * 0.65f), sheerY - 0.04f, z + 0.07f)
                val pivot = Vec3(side * (halfBeam * 0.94f), sheerY - 0.10f, z)
                val bladeStart = Vec3(side * (halfBeam + 0.82f), 0.12f, z - 0.25f)
                val tip = Vec3(side * (halfBeam + 1.24f), -0.02f, z - 0.38f)

                // Pure gold oar shaft
                gold.addTube(
                    points = listOf(inboard, pivot, bladeStart),
                    radii = listOf(0.017f, 0.020f, 0.016f),
                    sides = 8,
                )
                // Sculpted flattened pure gold oar blade
                val dir = (tip - bladeStart).normalized()
                val bladeMid = (bladeStart + tip) * 0.5f
                val yaw = kotlin.math.atan2(dir.x, dir.z)
                gold.addBox(
                    center = bladeMid,
                    halfExtents = Vec3(0.055f, 0.009f, (tip - bladeStart).length() * 0.52f),
                    yawRad = yaw,
                )
                // Silver oarlock collar
                silver.addBox(pivot, Vec3(0.028f, 0.028f, 0.028f))
            }
        }

        // Large pure gold steering rudder oar at the stern quarter
        val rTop = Vec3(0.38f, 0.85f, -2.02f)
        val rMid = Vec3(0.46f, 0.25f, -2.32f)
        val rTip = Vec3(0.49f, -0.34f, -2.62f)
        gold.addTube(
            points = listOf(rTop, rMid, rTip),
            radii = listOf(0.032f, 0.040f, 0.056f),
            sides = 8,
        )
        gold.addBox(Vec3(0.48f, -0.10f, -2.48f), Vec3(0.018f, 0.24f, 0.11f), yawRad = 0.25f)
        silver.addTube(
            points = listOf(rTop + Vec3(0f, 0.06f, 0.04f), rTop - Vec3(0.28f, -0.02f, -0.08f)),
            radii = listOf(0.022f, 0.016f),
            sides = 6,
        )
    }
}
