import com.musicstyleai.app.korg.*
import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream
fun main() {
 val p = KorgStyleProject(settings=KorgStyleSettings(name="Cumbia prueba",tempoBpm=96))
 val bytes=KorgStyleInterchangeExporter.export(p)
 val entries=mutableMapOf<String,ByteArray>()
 ZipInputStream(ByteArrayInputStream(bytes)).use { z -> while(true) { val e=z.nextEntry ?: break; entries[e.name]=z.readBytes() } }
 check(entries.keys.containsAll(listOf("style.mid","manifest.json","LEEME.txt")))
 check(String(entries.getValue("style.mid"),0,4)=="MThd")
 check(String(entries.getValue("manifest.json")).contains("\"nativeKorgSty\": false"))
 println("OK ZIP=${bytes.size} MIDI=${entries.getValue("style.mid").size} entries=${entries.keys}")
}
