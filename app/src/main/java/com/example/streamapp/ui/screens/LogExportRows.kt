package com.example.streamapp.ui.screens

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import com.example.streamapp.applog.AppLog
import com.example.streamapp.applog.LogExporter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

private const val ZIP_NAME = "streamapp-logs.zip"

private fun writeZip(ctx: Context, out: java.io.OutputStream) {
    AppLog.flush()
    LogExporter.zip(File(ctx.filesDir, "applog"), out)
}

private fun fail(ctx: Context, e: Exception) {
    AppLog.e("LogExport", "export failed", e)
    Toast.makeText(ctx, "লগ এক্সপোর্ট করা যায়নি", Toast.LENGTH_SHORT).show()
}

@Composable
fun LogExportRows() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()

    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val out = ctx.contentResolver.openOutputStream(uri) ?: throw IOException("cannot open $uri")
                    out.use { writeZip(ctx, it) }
                }
                Toast.makeText(ctx, "লগ সেভ হয়েছে", Toast.LENGTH_SHORT).show()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                fail(ctx, e)
            }
        }
    }

    DropdownMenuItem(text = { Text("Save logs") }, onClick = { save.launch(ZIP_NAME) })
    DropdownMenuItem(text = { Text("Share logs") }, onClick = {
        scope.launch {
            try {
                val file = withContext(Dispatchers.IO) {
                    File(ctx.cacheDir, "log_export").apply { mkdirs() }.resolve(ZIP_NAME)
                        .also { f -> f.outputStream().use { writeZip(ctx, it) } }
                }
                val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.logs", file)
                val send = Intent(Intent.ACTION_SEND)
                    .setType("application/zip")
                    .putExtra(Intent.EXTRA_STREAM, uri)
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                send.clipData = ClipData.newRawUri(ZIP_NAME, uri)
                ctx.startActivity(Intent.createChooser(send, "Share logs"))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                fail(ctx, e)
            }
        }
    })
}
