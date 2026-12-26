// Minecraft 1.20.1 has other rules for TrueType fonts than 1.21, for which the calculator's clean fonts are made:
// "size" is the height from ascent to descent instead of the em, the baseline depends on the ascent instead of being
// 7 below the line's top, "shift" counts twice, and so does the space left of each glyph. This gives the 1.20.1
// targets the same fonts with values that put every glyph where 1.21 has it. Applied by mod-common.gradle.kts.
import groovy.json.JsonOutput
import groovy.json.JsonSlurper
import java.nio.ByteBuffer
import kotlin.math.roundToInt

val OVERSAMPLE = 6.0

/** The positions of the tables in a TrueType file. */
fun tables(font: ByteBuffer): Map<String, Int> = (0 until font.getShort(4)).associate { index ->
    val entry = 12 + 16 * index
    String(font.array(), entry, 4, Charsets.US_ASCII) to font.getInt(entry + 8)
}

tasks.named<ProcessResources>("processResources") {
    doLast {
        val directory = destinationDir.resolve("assets/mi84_calc/font")
        val fonts = directory.listFiles { file -> file.extension == "ttf" }!!.associate { file ->
            file.name to ByteBuffer.wrap(file.readBytes())
        }

        directory.listFiles { file -> file.extension == "json" }!!.forEach { file ->
            @Suppress("UNCHECKED_CAST")
            val definition = JsonSlurper().parse(file) as Map<String, List<MutableMap<String, Any>>>
            val trueType = definition.getValue("providers").filter { it["type"] == "ttf" }
            trueType.forEach { provider ->
                val font = fonts.getValue(provider["file"].toString().substringAfter(':'))
                val tables = tables(font)
                val em = font.getShort(tables.getValue("head") + 18).toDouble()
                val ascent = font.getShort(tables.getValue("hhea") + 4) / em
                val descent = font.getShort(tables.getValue("hhea") + 6) / em
                val oversample = (provider["oversample"] as Number).toDouble()
                val size = ((provider["size"] as Number).toDouble() * oversample).roundToInt() / oversample
                val (shiftX, shiftY) = (provider["shift"] as List<*>).map { (it as Number).toDouble() }
                provider["size"] = size * (ascent - descent)
                // Unlike 1.21 it does not fit thin strokes to whole texels: with more of them none falls between two pixels.
                provider["oversample"] = OVERSAMPLE
                provider["shift"] = listOf(shiftX / 2, (10 + shiftY - size * ascent) / 2)
            }
            if (trueType.isNotEmpty()) file.writeText(JsonOutput.toJson(definition))
        }

        // The game adds the left bearing to an outline that already starts there.
        fonts.forEach { (name, font) ->
            val tables = tables(font)
            val metrics = tables.getValue("hmtx")
            val glyphs = font.getShort(tables.getValue("maxp") + 4).toInt()
            val withAdvance = font.getShort(tables.getValue("hhea") + 34).toInt()
            repeat(glyphs) { glyph ->
                val bearing = if (glyph < withAdvance) metrics + 4 * glyph + 2 else metrics + 4 * withAdvance + 2 * (glyph - withAdvance)
                font.putShort(bearing, 0)
            }
            directory.resolve(name).writeBytes(font.array())
        }
    }
}
