import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import io.github.mihraiz.kswatch.sample.App
import java.awt.Dimension
import org.jetbrains.skia.Image

fun main() = application {
    val icon = remember { BitmapPainter(loadWindowIcon()) }
    Window(
        title = "KSwatch",
        icon = icon,
        state = rememberWindowState(width = 800.dp, height = 600.dp),
        onCloseRequest = ::exitApplication,
    ) {
        window.minimumSize = Dimension(350, 600)
        App()
    }
}

private fun loadWindowIcon() =
    checkNotNull(Thread.currentThread().contextClassLoader.getResourceAsStream("kswatch-icon.png")) {
        "Missing window icon resource kswatch-icon.png"
    }.use { Image.makeFromEncoded(it.readBytes()).toComposeImageBitmap() }
