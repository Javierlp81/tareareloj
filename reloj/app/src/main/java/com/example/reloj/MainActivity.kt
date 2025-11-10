package com.example.reloj

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { RelojScreen() } }
    }
}

@Composable
fun RelojScreen() {
    val ctx = androidx.compose.ui.platform.LocalContext.current

    val player = remember {
        ExoPlayer.Builder(ctx).build().apply {
            volume = 1.0f
            playWhenReady = true
        }
    }
    DisposableEffect(Unit) { onDispose { player.release() } }

    // Reloj en vivo
    var now by remember { mutableStateOf(Calendar.getInstance()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = Calendar.getInstance()
            delay(1000)
        }
    }

    val h24 = now.get(Calendar.HOUR_OF_DAY)
    val m = now.get(Calendar.MINUTE)
    val am = now.get(Calendar.AM_PM) == Calendar.AM
    val h12 = ((h24 + 11) % 12) + 1
    val ampm = if (am) "am" else "pm"
    val relojLinea = String.format(Locale.getDefault(), "%d:%02d %s", h12, m, ampm)

    var ultimo by remember { mutableStateOf("—") }

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(relojLinea, style = MaterialTheme.typography.headlineLarge)
        Spacer(Modifier.height(16.dp))

        Button(onClick = {
            ultimo = relojLinea
            val clips = buildDigitalClips(h12, m, am)
            playClips(player, ctx.packageName, clips)
        }) { Text("Decir en voz (digital)") }

        Spacer(Modifier.height(16.dp))
        Text("Último dicho: $ultimo")
    }
}


private fun buildDigitalClips(hour12: Int, minute: Int, isAM: Boolean): List<Int> {
    val list = mutableListOf<Int>()
    list += clipsNumero(hour12)   // 1..12
    list += clipsNumero(minute)   // 0..59
    list += if (isAM) R.raw.am else R.raw.pm
    return list
}


private fun clipsNumero(n: Int): List<Int> = when (n) {
    in 0..9   -> listOf(unitClip(n))                    // 0..9
    10        -> listOf(R.raw.diez)
    11        -> listOf(R.raw.once)
    12        -> listOf(R.raw.doce)
    13        -> listOf(R.raw.trece)
    14        -> listOf(R.raw.catorce)
    15        -> listOf(R.raw.quince)
    16        -> listOf(R.raw.dieci, unitClip(6))       // dieci + seis
    17        -> listOf(R.raw.dieci, unitClip(7))
    18        -> listOf(R.raw.dieci, unitClip(8))
    19        -> listOf(R.raw.dieci, unitClip(9))
    20        -> listOf(R.raw.veinte)
    in 21..29 -> listOf(R.raw.veinti, unitClip(n - 20)) // veinti + uno..nueve
    30        -> listOf(R.raw.treinta)
    in 31..39 -> listOf(R.raw.treinta, R.raw.y, unitClip(n - 30))
    40        -> listOf(R.raw.cuarenta)
    in 41..49 -> listOf(R.raw.cuarenta, R.raw.y, unitClip(n - 40))
    50        -> listOf(R.raw.cincuenta)
    in 51..59 -> listOf(R.raw.cincuenta, R.raw.y, unitClip(n - 50))
    else      -> listOf(unitClip(0)) // fallback
}


private fun unitClip(u: Int): Int = when (u) {
    0 -> R.raw.u_0
    1 -> R.raw.u_1
    2 -> R.raw.u_2
    3 -> R.raw.u_3
    4 -> R.raw.u_4
    5 -> R.raw.u_5
    6 -> R.raw.u_6
    7 -> R.raw.u_7
    8 -> R.raw.u_8
    else -> R.raw.u_9
}


private fun playClips(player: androidx.media3.exoplayer.ExoPlayer, pkg: String, clips: List<Int>) {
    player.stop()
    player.clearMediaItems()
    clips.forEach { resId ->
        val uri = Uri.parse("android.resource://$pkg/$resId")
        player.addMediaItem(MediaItem.fromUri(uri))
    }
    player.prepare()
    player.play()
}
