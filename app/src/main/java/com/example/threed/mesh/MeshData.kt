package com.example.threed.mesh

import com.example.model.MeshStats
import kotlin.math.sqrt

enum class MaterialType(
    val mtlName: String,
    val albedoFile: String,
    val normalFile: String,
    val roughAoFile: String,
    val roughness: Float,
    val metallic: Float,
    val specular: Float,
    val doubleSided: Boolean = false,
    val emissiveBoost: Float = 0f,
) {
    NIMBRETHIL_WOOD(
        mtlName = "nimbrethil_wood",
        albedoFile = "nimbrethil_wood_albedo.png",
        normalFile = "nimbrethil_wood_normal.png",
        roughAoFile = "nimbrethil_wood_rough_ao.png",
        roughness = 0.36f,
        metallic = 0.04f,
        specular = 0.48f,
    ),
    DECK_PLANKS(
        mtlName = "deck_planks",
        albedoFile = "deck_planks_albedo.png",
        normalFile = "deck_planks_normal.png",
        roughAoFile = "deck_planks_rough_ao.png",
        roughness = 0.64f,
        metallic = 0.02f,
        specular = 0.24f,
    ),
    ELVEN_SAIL(
        mtlName = "elven_sail",
        albedoFile = "elven_sail_albedo.png",
        normalFile = "elven_sail_normal.png",
        roughAoFile = "elven_sail_rough_ao.png",
        roughness = 0.46f,
        metallic = 0.24f,
        specular = 0.62f,
        doubleSided = true,
    ),
    ELVEN_SAIL_PLAIN(
        mtlName = "elven_sail_plain",
        albedoFile = "elven_sail_plain_albedo.png",
        normalFile = "elven_sail_plain_normal.png",
        roughAoFile = "elven_sail_plain_rough_ao.png",
        roughness = 0.46f,
        metallic = 0.24f,
        specular = 0.62f,
        doubleSided = true,
    ),
    GILDED_TRIM(
        mtlName = "pure_gold",
        albedoFile = "gilded_trim_albedo.png",
        normalFile = "gilded_trim_normal.png",
        roughAoFile = "gilded_trim_rough_ao.png",
        roughness = 0.16f,
        metallic = 0.96f,
        specular = 1.15f,
    ),
    SILVER_MITHRIL(
        mtlName = "silver_mithril",
        albedoFile = "silver_mithril_albedo.png",
        normalFile = "silver_mithril_normal.png",
        roughAoFile = "silver_mithril_rough_ao.png",
        roughness = 0.14f,
        metallic = 0.94f,
        specular = 1.12f,
    ),
    LANTERN_GLOW(
        mtlName = "lantern_glow",
        albedoFile = "silver_mithril_albedo.png",
        normalFile = "silver_mithril_normal.png",
        roughAoFile = "silver_mithril_rough_ao.png",
        roughness = 0.08f,
        metallic = 0.10f,
        specular = 1.25f,
        emissiveBoost = 1.85f,
    ),
    RIGGING_ROPE(
        mtlName = "rigging_rope",
        albedoFile = "rigging_rope_albedo.png",
        normalFile = "rigging_rope_normal.png",
        roughAoFile = "rigging_rope_rough_ao.png",
        roughness = 0.84f,
        metallic = 0.0f,
        specular = 0.12f,
    ),
    SILMARIL_GEM(
        mtlName = "silmaril_gem",
        albedoFile = "silver_mithril_albedo.png",
        normalFile = "silver_mithril_normal.png",
        roughAoFile = "silver_mithril_rough_ao.png",
        roughness = 0.04f,
        metallic = 0.15f,
        specular = 1.65f,
        emissiveBoost = 3.4f,
    ),
    EARENDIL_SKIN_HAIR(
        mtlName = "earendil_skin_hair",
        albedoFile = "earendil_skin_hair_albedo.png",
        normalFile = "earendil_skin_hair_normal.png",
        roughAoFile = "earendil_skin_hair_rough_ao.png",
        roughness = 0.50f,
        metallic = 0.04f,
        specular = 0.42f,
    ),
    EARENDIL_HAIR(
        mtlName = "earendil_golden_hair",
        albedoFile = "earendil_hair_albedo.png",
        normalFile = "earendil_hair_normal.png",
        roughAoFile = "earendil_hair_rough_ao.png",
        roughness = 0.34f,
        metallic = 0.14f,
        specular = 0.76f,
        doubleSided = true,
    ),
    EARENDIL_CHAINMAIL(
        mtlName = "earendil_chainmail",
        albedoFile = "earendil_chainmail_albedo.png",
        normalFile = "earendil_chainmail_normal.png",
        roughAoFile = "earendil_chainmail_rough_ao.png",
        roughness = 0.22f,
        metallic = 0.92f,
        specular = 1.08f,
    ),
    EARENDIL_SURCOAT(
        mtlName = "earendil_surcoat",
        albedoFile = "earendil_surcoat_albedo.png",
        normalFile = "earendil_surcoat_normal.png",
        roughAoFile = "earendil_surcoat_rough_ao.png",
        roughness = 0.72f,
        metallic = 0.08f,
        specular = 0.36f,
        doubleSided = true,
    ),
    EARENDIL_CLOAK(
        mtlName = "earendil_cloak",
        albedoFile = "earendil_cloak_albedo.png",
        normalFile = "earendil_cloak_normal.png",
        roughAoFile = "earendil_cloak_rough_ao.png",
        roughness = 0.68f,
        metallic = 0.14f,
        specular = 0.46f,
        doubleSided = true,
    ),
    EARENDIL_GEAR(
        mtlName = "earendil_gear",
        albedoFile = "earendil_gear_albedo.png",
        normalFile = "earendil_gear_normal.png",
        roughAoFile = "earendil_gear_rough_ao.png",
        roughness = 0.38f,
        metallic = 0.12f,
        specular = 0.56f,
    ),
    EARENDIL_EMERALD(
        mtlName = "earendil_emerald",
        albedoFile = "earendil_emerald_albedo.png",
        normalFile = "earendil_emerald_normal.png",
        roughAoFile = "earendil_emerald_rough_ao.png",
        roughness = 0.06f,
        metallic = 0.25f,
        specular = 1.55f,
        emissiveBoost = 0.32f,
    ),
}

data class SubMesh(
    val name: String,
    val material: MaterialType,
    val vertices: FloatArray,
    val indices: IntArray,
    val wireIndices: IntArray,
    val isSail: Boolean = false,
) {
    val vertexCount: Int get() = vertices.size / FLOATS_PER_VERTEX
    val triangleCount: Int get() = indices.size / 3

    companion object {
        // pos(3) + normal(3) + uv(2) + tangent(3) + clothWeight(1) = 12 floats
        const val FLOATS_PER_VERTEX = 12
    }
}

data class VingilotModel(
    val subMeshes: List<SubMesh>,
    val silmarilPos: FloatArray,
    val lanternPositions: List<FloatArray>,
    val stats: MeshStats,
)

data class Vec3(val x: Float, val y: Float, val z: Float) {
    operator fun plus(o: Vec3) = Vec3(x + o.x, y + o.y, z + o.z)
    operator fun minus(o: Vec3) = Vec3(x - o.x, y - o.y, z - o.z)
    operator fun times(s: Float) = Vec3(x * s, y * s, z * s)
    fun dot(o: Vec3): Float = x * o.x + y * o.y + z * o.z
    fun cross(o: Vec3) = Vec3(
        y * o.z - z * o.y,
        z * o.x - x * o.z,
        x * o.y - y * o.x,
    )
    fun length(): Float = sqrt(x * x + y * y + z * z)
    fun normalized(): Vec3 {
        val len = length()
        return if (len > 1e-6f) Vec3(x / len, y / len, z / len) else Vec3(0f, 1f, 0f)
    }
}

class MeshBuilder(
    private val name: String,
    private val material: MaterialType,
    private val isSail: Boolean = false,
) {
    private val posList = ArrayList<Float>(1024)
    private val normList = ArrayList<Float>(1024)
    private val uvList = ArrayList<Float>(512)
    private val clothList = ArrayList<Float>(256)
    private val indices = ArrayList<Int>(2048)

    fun addVertex(
        p: Vec3,
        n: Vec3 = Vec3(0f, 1f, 0f),
        u: Float,
        v: Float,
        clothWeight: Float = 0f,
    ): Int {
        val idx = posList.size / 3
        posList.add(p.x); posList.add(p.y); posList.add(p.z)
        normList.add(n.x); normList.add(n.y); normList.add(n.z)
        uvList.add(u); uvList.add(v)
        clothList.add(clothWeight)
        return idx
    }

    fun addTriangle(a: Int, b: Int, c: Int) {
        if (a == b || b == c || a == c) return
        indices.add(a); indices.add(b); indices.add(c)
    }

    fun addQuad(a: Int, b: Int, c: Int, d: Int) {
        addTriangle(a, b, c)
        addTriangle(a, c, d)
    }

    fun addGrid(
        cols: Int,
        rows: Int,
        flipWinding: Boolean = false,
        vertexAt: (col: Int, row: Int) -> Int,
    ) {
        val grid = Array(rows) { r -> IntArray(cols) { c -> vertexAt(c, r) } }
        for (r in 0 until rows - 1) {
            for (c in 0 until cols - 1) {
                val a = grid[r][c]
                val b = grid[r][c + 1]
                val d = grid[r + 1][c]
                val e = grid[r + 1][c + 1]
                if (!flipWinding) {
                    addQuad(a, b, e, d)
                } else {
                    addQuad(a, d, e, b)
                }
            }
        }
    }

    fun addTube(
        points: List<Vec3>,
        radii: List<Float>,
        sides: Int = 10,
        uScale: Float = 1f,
        vScale: Float = 1f,
        capEnds: Boolean = true,
        clothWeights: List<Float>? = null,
    ) {
        if (points.size < 2) return
        val rings = ArrayList<IntArray>(points.size)
        var prevUp = Vec3(0f, 1f, 0f)
        var accumDist = 0f

        for (i in points.indices) {
            val p = points[i]
            if (i > 0) accumDist += (p - points[i - 1]).length()
            val tangent = when (i) {
                0 -> (points[1] - points[0]).normalized()
                points.lastIndex -> (points[i] - points[i - 1]).normalized()
                else -> (points[i + 1] - points[i - 1]).normalized()
            }
            if (kotlin.math.abs(tangent.dot(prevUp)) > 0.96f) {
                prevUp = Vec3(1f, 0f, 0f)
            }
            val right = tangent.cross(prevUp).normalized()
            val up = right.cross(tangent).normalized()
            prevUp = up

            val r = radii[i]
            val cw = clothWeights?.getOrNull(i) ?: 0f
            val ring = IntArray(sides + 1)
            for (s in 0..sides) {
                val angle = (s.toFloat() / sides) * (Math.PI.toFloat() * 2f)
                val cosA = kotlin.math.cos(angle)
                val sinA = kotlin.math.sin(angle)
                val normal = (right * cosA + up * sinA).normalized()
                val pos = p + normal * r
                ring[s] = addVertex(
                    p = pos,
                    n = normal,
                    u = (s.toFloat() / sides) * uScale,
                    v = accumDist * vScale,
                    clothWeight = cw,
                )
            }
            rings.add(ring)
        }

        for (i in 0 until rings.size - 1) {
            val r0 = rings[i]
            val r1 = rings[i + 1]
            for (s in 0 until sides) {
                addQuad(r0[s], r0[s + 1], r1[s + 1], r1[s])
            }
        }

        if (capEnds && points.size >= 2) {
            val startT = (points[0] - points[1]).normalized()
            val cStart = addVertex(points.first(), startT, 0.5f, 0.5f)
            for (s in 0 until sides) {
                addTriangle(cStart, rings[0][s + 1], rings[0][s])
            }
            val endT = (points.last() - points[points.lastIndex - 1]).normalized()
            val cEnd = addVertex(points.last(), endT, 0.5f, 0.5f)
            val lastRing = rings.last()
            for (s in 0 until sides) {
                addTriangle(cEnd, lastRing[s], lastRing[s + 1])
            }
        }
    }

    fun addBox(
        center: Vec3,
        halfExtents: Vec3,
        yawRad: Float = 0f,
        uvScale: Float = 1f,
    ) {
        val cy = kotlin.math.cos(yawRad)
        val sy = kotlin.math.sin(yawRad)
        fun rot(v: Vec3) = Vec3(
            v.x * cy + v.z * sy + center.x,
            v.y + center.y,
            -v.x * sy + v.z * cy + center.z,
        )
        fun rotN(v: Vec3) = Vec3(v.x * cy + v.z * sy, v.y, -v.x * sy + v.z * cy).normalized()

        val hx = halfExtents.x
        val hy = halfExtents.y
        val hz = halfExtents.z
        val faces = listOf(
            Triple(Vec3(0f, 0f, 1f), listOf(Vec3(-hx, -hy, hz), Vec3(hx, -hy, hz), Vec3(hx, hy, hz), Vec3(-hx, hy, hz)), Pair(hx * 2, hy * 2)),
            Triple(Vec3(0f, 0f, -1f), listOf(Vec3(hx, -hy, -hz), Vec3(-hx, -hy, -hz), Vec3(-hx, hy, -hz), Vec3(hx, hy, -hz)), Pair(hx * 2, hy * 2)),
            Triple(Vec3(1f, 0f, 0f), listOf(Vec3(hx, -hy, hz), Vec3(hx, -hy, -hz), Vec3(hx, hy, -hz), Vec3(hx, hy, hz)), Pair(hz * 2, hy * 2)),
            Triple(Vec3(-1f, 0f, 0f), listOf(Vec3(-hx, -hy, -hz), Vec3(-hx, -hy, hz), Vec3(-hx, hy, hz), Vec3(-hx, hy, -hz)), Pair(hz * 2, hy * 2)),
            Triple(Vec3(0f, 1f, 0f), listOf(Vec3(-hx, hy, hz), Vec3(hx, hy, hz), Vec3(hx, hy, -hz), Vec3(-hx, hy, -hz)), Pair(hx * 2, hz * 2)),
            Triple(Vec3(0f, -1f, 0f), listOf(Vec3(-hx, -hy, -hz), Vec3(hx, -hy, -hz), Vec3(hx, -hy, hz), Vec3(-hx, -hy, hz)), Pair(hx * 2, hz * 2)),
        )
        for ((n, corners, dims) in faces) {
            val rn = rotN(n)
            val uMax = dims.first * uvScale
            val vMax = dims.second * uvScale
            val v0 = addVertex(rot(corners[0]), rn, 0f, 0f)
            val v1 = addVertex(rot(corners[1]), rn, uMax, 0f)
            val v2 = addVertex(rot(corners[2]), rn, uMax, vMax)
            val v3 = addVertex(rot(corners[3]), rn, 0f, vMax)
            addQuad(v0, v1, v2, v3)
        }
    }

    fun build(recomputeSmoothNormals: Boolean = false): SubMesh {
        val vCount = posList.size / 3
        val normals = FloatArray(vCount * 3)
        val tangents = FloatArray(vCount * 3)

        if (!recomputeSmoothNormals) {
            for (i in normals.indices) normals[i] = normList[i]
        }

        // Accumulate smooth normals (if requested) and tangent-space tangents from triangles
        for (i in 0 until indices.size step 3) {
            val i0 = indices[i]
            val i1 = indices[i + 1]
            val i2 = indices[i + 2]

            val x0 = posList[i0 * 3]; val y0 = posList[i0 * 3 + 1]; val z0 = posList[i0 * 3 + 2]
            val x1 = posList[i1 * 3]; val y1 = posList[i1 * 3 + 1]; val z1 = posList[i1 * 3 + 2]
            val x2 = posList[i2 * 3]; val y2 = posList[i2 * 3 + 1]; val z2 = posList[i2 * 3 + 2]

            val e1x = x1 - x0; val e1y = y1 - y0; val e1z = z1 - z0
            val e2x = x2 - x0; val e2y = y2 - y0; val e2z = z2 - z0

            if (recomputeSmoothNormals) {
                val nx = e1y * e2z - e1z * e2y
                val ny = e1z * e2x - e1x * e2z
                val nz = e1x * e2y - e1y * e2x
                for (vi in intArrayOf(i0, i1, i2)) {
                    normals[vi * 3] += nx
                    normals[vi * 3 + 1] += ny
                    normals[vi * 3 + 2] += nz
                }
            }

            val u0 = uvList[i0 * 2]; val v0 = uvList[i0 * 2 + 1]
            val u1 = uvList[i1 * 2]; val v1 = uvList[i1 * 2 + 1]
            val u2 = uvList[i2 * 2]; val v2 = uvList[i2 * 2 + 1]

            val du1 = u1 - u0; val dv1 = v1 - v0
            val du2 = u2 - u0; val dv2 = v2 - v0
            val det = du1 * dv2 - du2 * dv1
            val tx: Float
            val ty: Float
            val tz: Float
            if (kotlin.math.abs(det) > 1e-7f) {
                val invDet = 1f / det
                tx = invDet * (dv2 * e1x - dv1 * e2x)
                ty = invDet * (dv2 * e1y - dv1 * e2y)
                tz = invDet * (dv2 * e1z - dv1 * e2z)
            } else {
                tx = e1x; ty = e1y; tz = e1z
            }
            for (vi in intArrayOf(i0, i1, i2)) {
                tangents[vi * 3] += tx
                tangents[vi * 3 + 1] += ty
                tangents[vi * 3 + 2] += tz
            }
        }

        // Normalize normals & orthogonalize tangents (Gram-Schmidt)
        val packed = FloatArray(vCount * SubMesh.FLOATS_PER_VERTEX)
        for (v in 0 until vCount) {
            var nx = normals[v * 3]
            var ny = normals[v * 3 + 1]
            var nz = normals[v * 3 + 2]
            val nLen = sqrt(nx * nx + ny * ny + nz * nz)
            if (nLen > 1e-6f) {
                nx /= nLen; ny /= nLen; nz /= nLen
            } else {
                nx = 0f; ny = 1f; nz = 0f
            }

            var tx = tangents[v * 3]
            var ty = tangents[v * 3 + 1]
            var tz = tangents[v * 3 + 2]
            val nDotT = nx * tx + ny * ty + nz * tz
            tx -= nx * nDotT
            ty -= ny * nDotT
            tz -= nz * nDotT
            val tLen = sqrt(tx * tx + ty * ty + tz * tz)
            if (tLen > 1e-6f) {
                tx /= tLen; ty /= tLen; tz /= tLen
            } else {
                // Fallback tangent perpendicular to normal
                val upX = if (kotlin.math.abs(ny) < 0.9f) 0f else 1f
                val upY = if (kotlin.math.abs(ny) < 0.9f) 1f else 0f
                val upZ = 0f
                tx = upY * nz - upZ * ny
                ty = upZ * nx - upX * nz
                tz = upX * ny - upY * nx
                val fLen = sqrt(tx * tx + ty * ty + tz * tz).coerceAtLeast(1e-6f)
                tx /= fLen; ty /= fLen; tz /= fLen
            }

            val base = v * SubMesh.FLOATS_PER_VERTEX
            packed[base] = posList[v * 3]
            packed[base + 1] = posList[v * 3 + 1]
            packed[base + 2] = posList[v * 3 + 2]
            packed[base + 3] = nx
            packed[base + 4] = ny
            packed[base + 5] = nz
            packed[base + 6] = uvList[v * 2]
            packed[base + 7] = uvList[v * 2 + 1]
            packed[base + 8] = tx
            packed[base + 9] = ty
            packed[base + 10] = tz
            packed[base + 11] = clothList[v]
        }

        // Build unique wireframe edge indices
        val edgeSet = HashSet<Long>(indices.size)
        val wireList = ArrayList<Int>(indices.size * 2)
        fun addEdge(a: Int, b: Int) {
            val lo = minOf(a, b).toLong()
            val hi = maxOf(a, b).toLong()
            val key = (lo shl 32) or (hi and 0xFFFFFFFFL)
            if (edgeSet.add(key)) {
                wireList.add(a); wireList.add(b)
            }
        }
        for (i in 0 until indices.size step 3) {
            val a = indices[i]; val b = indices[i + 1]; val c = indices[i + 2]
            addEdge(a, b); addEdge(b, c); addEdge(c, a)
        }

        return SubMesh(
            name = name,
            material = material,
            vertices = packed,
            indices = indices.toIntArray(),
            wireIndices = wireList.toIntArray(),
            isSail = isSail,
        )
    }
}
