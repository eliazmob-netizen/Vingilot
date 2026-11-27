package com.example.export

import android.content.Context
import android.graphics.Bitmap
import com.example.model.ViewerSubject
import com.example.threed.mesh.EarendilCharacterBuilder
import com.example.threed.mesh.MaterialType
import com.example.threed.mesh.MiniVingilotBuilder
import com.example.threed.mesh.SubMesh
import com.example.threed.mesh.VingilotRiggingBuilder
import com.example.threed.texture.ProceduralTextureGenerator
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object ObjExporter {

    fun writeZipBundle(
        context: Context,
        outStream: OutputStream,
        subject: ViewerSubject = ViewerSubject.SHIP_VINGILOT,
    ) {
        val model = when (subject) {
            ViewerSubject.HERO_EARENDIL -> EarendilCharacterBuilder.buildCompleteEarendil()
            ViewerSubject.SHIP_MINI_VINGILOT -> MiniVingilotBuilder.buildCompleteMiniVingilot()
            ViewerSubject.SHIP_VINGILOT -> VingilotRiggingBuilder.buildCompleteVingilot()
        }
        val baseName = when (subject) {
            ViewerSubject.HERO_EARENDIL -> "earendil"
            ViewerSubject.SHIP_MINI_VINGILOT -> "mini_vingilot"
            ViewerSubject.SHIP_VINGILOT -> "vingilot"
        }
        val textures = ProceduralTextureGenerator.loadOrGenerateAll(context)

        ZipOutputStream(BufferedOutputStream(outStream)).use { zip ->
            // 1. Write MTL file
            zip.putNextEntry(ZipEntry("$baseName.mtl"))
            zip.write(buildMtlText().toByteArray(Charsets.UTF_8))
            zip.closeEntry()

            // 2. Write OBJ file
            zip.putNextEntry(ZipEntry("$baseName.obj"))
            zip.write(buildObjText(model.subMeshes, baseName).toByteArray(Charsets.UTF_8))
            zip.closeEntry()

            // 3. Write all Albedo + Normal + Roughness/AO PNG textures
            for ((mat, texSet) in textures) {
                zip.putNextEntry(ZipEntry(mat.albedoFile))
                texSet.albedo.compress(Bitmap.CompressFormat.PNG, 100, zip)
                zip.closeEntry()

                zip.putNextEntry(ZipEntry(mat.normalFile))
                texSet.normal.compress(Bitmap.CompressFormat.PNG, 100, zip)
                zip.closeEntry()

                zip.putNextEntry(ZipEntry(mat.roughAoFile))
                texSet.roughAo.compress(Bitmap.CompressFormat.PNG, 100, zip)
                zip.closeEntry()

                texSet.albedo.recycle()
                texSet.normal.recycle()
                texSet.roughAo.recycle()
            }
        }
    }

    fun exportToShareCacheFile(
        context: Context,
        subject: ViewerSubject = ViewerSubject.SHIP_VINGILOT,
    ): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val fileName = when (subject) {
            ViewerSubject.HERO_EARENDIL -> "earendil_3d_model.zip"
            ViewerSubject.SHIP_MINI_VINGILOT -> "mini_vingilot_3d_model.zip"
            ViewerSubject.SHIP_VINGILOT -> "vingilot_3d_model.zip"
        }
        val file = File(dir, fileName)
        FileOutputStream(file).use { out ->
            writeZipBundle(context, out, subject)
        }
        return file
    }

    private fun buildMtlText(): String = buildString {
        appendLine("# Vingilot & Earendil 3D Models (The Silmarillion)")
        appendLine("# Exported with PBR-ready Albedo (map_Kd) and Tangent-Space Normal Maps (map_Bump)")
        appendLine()
        for (mat in MaterialType.entries) {
            appendLine("newmtl ${mat.mtlName}")
            appendLine("Ka 0.18 0.18 0.22")
            appendLine(
                if (mat == MaterialType.SILMARIL_GEM) "Kd 1.00 0.94 0.78" else "Kd 0.92 0.92 0.92"
            )
            val ks = mat.specular.coerceIn(0f, 1f)
            appendLine(String.format(Locale.US, "Ks %.3f %.3f %.3f", ks, ks, ks))
            val ns = ((1f - mat.roughness) * 180f).coerceIn(8f, 200f)
            appendLine(String.format(Locale.US, "Ns %.1f", ns))
            if (mat.emissiveBoost > 0f) {
                appendLine("Ke 1.00 0.92 0.65")
            }
            appendLine("d 1.0")
            appendLine("illum 2")
            appendLine("map_Kd ${mat.albedoFile}")
            appendLine("map_Bump -bm 1.0 ${mat.normalFile}")
            appendLine("map_Pr ${mat.roughAoFile}")
            appendLine()
        }
    }

    private fun buildObjText(subMeshes: List<SubMesh>, baseName: String): String = buildString(1024 * 256) {
        appendLine("# $baseName 3D Model (.OBJ)")
        appendLine("# Coordinate system: +Y up, +Z bow (forward)")
        appendLine("mtllib $baseName.mtl")
        appendLine()

        var vertexOffset = 1
        for (sub in subMeshes) {
            appendLine("o ${sub.name}")
            appendLine("usemtl ${sub.material.mtlName}")

            val vCount = sub.vertexCount
            val verts = sub.vertices
            for (v in 0 until vCount) {
                val b = v * SubMesh.FLOATS_PER_VERTEX
                appendLine(
                    String.format(
                        Locale.US,
                        "v %.5f %.5f %.5f",
                        verts[b],
                        verts[b + 1],
                        verts[b + 2],
                    )
                )
            }
            for (v in 0 until vCount) {
                val b = v * SubMesh.FLOATS_PER_VERTEX
                appendLine(
                    String.format(
                        Locale.US,
                        "vt %.5f %.5f",
                        verts[b + 6],
                        1f - verts[b + 7], // standard OBJ bottom-left UV origin
                    )
                )
            }
            for (v in 0 until vCount) {
                val b = v * SubMesh.FLOATS_PER_VERTEX
                appendLine(
                    String.format(
                        Locale.US,
                        "vn %.5f %.5f %.5f",
                        verts[b + 3],
                        verts[b + 4],
                        verts[b + 5],
                    )
                )
            }

            val idx = sub.indices
            for (i in 0 until idx.size step 3) {
                val a = idx[i] + vertexOffset
                val b = idx[i + 1] + vertexOffset
                val c = idx[i + 2] + vertexOffset
                appendLine("f $a/$a/$a $b/$b/$b $c/$c/$c")
            }
            appendLine()
            vertexOffset += vCount
        }
    }
}
