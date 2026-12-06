package app.meloa.player.feature.permission

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.meloa.player.R
import app.meloa.player.ui.theme.MeloaSpacing

@Composable
fun PermissionScreen(denied: Boolean, onRequest: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    Column(
        modifier.fillMaxSize().padding(MeloaSpacing.XL),
        verticalArrangement = Arrangement.spacedBy(MeloaSpacing.M, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(painterResource(R.drawable.meloa_logo), contentDescription = stringResource(R.string.logo_description), modifier = Modifier.width(200.dp))
        Text("Meloa needs access to your music", style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Text(
            "Meloa plays the audio files already on your device. It only reads them, never changes or deletes anything, and never connects to the internet.",
            style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
        )
        Button(onClick = onRequest) { Text("Allow access to music") }
        if (denied) {
            Text("Permission is turned off. You can enable it in the app's system settings.",
                style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
            OutlinedButton(onClick = {
                context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)))
            }) { Text("Open app settings") }
        }
    }
}
