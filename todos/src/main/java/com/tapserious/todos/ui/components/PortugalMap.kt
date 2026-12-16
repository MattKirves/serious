package com.tapserious.todos.ui.components

import android.content.Context
import android.graphics.Matrix
import android.graphics.Region
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.vector.PathParser
import com.tapserious.todos.game.Portugal

/** Um distrito / região: contornos (coordenadas do mapa 424×480) e região de toque. */
class District(val chapter: Int, val paths: List<Path>, private val hit: Region, val marker: Offset) {
    fun contains(x: Float, y: Float): Boolean = hit.contains((x * HIT_SCALE).toInt(), (y * HIT_SCALE).toInt())

    companion object {
        const val HIT_SCALE = 4f
    }
}

/**
 * Mapa de Portugal por distritos (continente) e regiões autónomas (Açores e Madeira em caixa).
 * Contornos: react-map-portugal-svg 0.2.6 (MIT, © Orivelton César), em assets/districts.txt.
 */
object PortugalMap {
    const val WIDTH = 424f
    const val HEIGHT = 480f

    /** Posição do marcador de cada distrito (sede), nas coordenadas do mapa. */
    private val markers = mapOf(
        "Viana do Castelo" to Offset(161.3f, 44.5f),
        "Braga" to Offset(190.3f, 60.4f),
        "Porto" to Offset(174.6f, 96.3f),
        "Vila Real" to Offset(232f, 81.6f),
        "Bragança" to Offset(290.1f, 57.6f),
        "Guarda" to Offset(269f, 143f),
        "Viseu" to Offset(226.7f, 138f),
        "Aveiro" to Offset(170.9f, 141.9f),
        "Coimbra" to Offset(186f, 177.7f),
        "Leiria" to Offset(156.8f, 221f),
        "Castelo Branco" to Offset(252f, 213f),
        "Lisboa" to Offset(139f, 309f),
        "Santarém" to Offset(173.5f, 267.6f),
        "Portalegre" to Offset(256.8f, 255.8f),
        "Évora" to Offset(221.3f, 328.1f),
        "Setúbal" to Offset(156.3f, 328.1f),
        "Beja" to Offset(231.9f, 376f),
        "Faro" to Offset(227.5f, 461.9f),
        "Açores" to Offset(93.2f, 89.2f),
        "Madeira" to Offset(33.2f, 170.9f),
    )

    @Volatile
    private var cache: List<District>? = null

    /** Carrega e interpreta os contornos (chamar fora da thread principal). */
    fun load(context: Context): List<District> {
        cache?.let { return it }
        val raw = LinkedHashMap<String, MutableList<Path>>()
        context.assets.open("districts.txt").bufferedReader(Charsets.UTF_8).useLines { lines ->
            lines.forEach { line ->
                if (line.isBlank() || line.startsWith("#")) return@forEach
                val i = line.indexOf('|')
                if (i <= 0) return@forEach
                val name = line.substring(0, i).trim()
                val path = PathParser().parsePathString(line.substring(i + 1)).toPath()
                raw.getOrPut(name) { ArrayList() }.add(path)
            }
        }
        val scale = Matrix().apply { setScale(District.HIT_SCALE, District.HIT_SCALE) }
        val clip = Region(0, 0, (WIDTH * District.HIT_SCALE).toInt(), (HEIGHT * District.HIT_SCALE).toInt())
        val result = Portugal.chapters.mapIndexed { ci, ch ->
            val paths = raw[ch.key].orEmpty()
            val region = Region()
            paths.forEach { p ->
                val ap = android.graphics.Path(p.asAndroidPath())
                ap.transform(scale)
                val r = Region()
                r.setPath(ap, clip)
                region.op(r, Region.Op.UNION)
            }
            District(ci, paths, region, markers[ch.key] ?: Offset(WIDTH / 2, HEIGHT / 2))
        }
        cache = result
        return result
    }

    /** Distrito tocado: o que contém o ponto, senão o marcador mais próximo (até 28 unidades). */
    fun hitTest(districts: List<District>, x: Float, y: Float): Int? {
        districts.firstOrNull { it.contains(x, y) }?.let { return it.chapter }
        val near = districts.minByOrNull { (it.marker - Offset(x, y)).getDistance() } ?: return null
        return if ((near.marker - Offset(x, y)).getDistance() < 28f) near.chapter else null
    }
}
