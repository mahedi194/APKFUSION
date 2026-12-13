package com.apk.fusion

import android.content.ContentResolver
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.util.zip.ZipInputStream

private val Bg = Color(0xFF080612)
private val Panel = Color(0xFF151025)
private val Purple = Color(0xFF7C3AED)
private val Neon = Color(0xFFA855F7)
private val Muted = Color(0xFFA9A4B8)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { ApkFusionApp(contentResolver) }
    }
}

data class ApkItem(val name: String, val uri: Uri, val bytes: Long)
data class LogItem(val name: String, val status: String, val count: Int)

@Composable
fun ApkFusionApp(resolver: ContentResolver) {
    val scope = rememberCoroutineScope()
    var selected by remember { mutableStateOf<Uri?>(null) }
    var selectedName by remember { mutableStateOf("") }
    var entries by remember { mutableStateOf<List<ApkItem>>(emptyList()) }
    var logs by remember { mutableStateOf(listOf<LogItem>()) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("Choose an XAPK or APKS archive to begin.") }
    var screen by remember { mutableStateOf("Home") }
    var outputUri by remember { mutableStateOf<Uri?>(null) }
    var progress by remember { mutableFloatStateOf(0f) }
    var saveTarget by remember { mutableStateOf<Uri?>(null) }

    val pickArchive = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            selected = uri
            selectedName = uri.lastPathSegment?.substringAfterLast('/') ?: "Selected archive"
            entries = emptyList()
            message = "Archive selected. Inspect its APK contents."
            screen = "Inspector"
        }
    }
    val pickOutput = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            saveTarget = uri
            message = "Output folder selected."
        }
    }

    MaterialTheme(colorScheme = darkColorScheme(
        background = Bg, surface = Panel, primary = Neon, secondary = Color(0xFF22D3EE),
        onBackground = Color.White, onSurface = Color.White
    )) {
        Scaffold(containerColor = Bg, bottomBar = {
            NavigationBar(containerColor = Color(0xFF100B20)) {
                listOf("Home", "History", "Settings").forEach { item ->
                    NavigationBarItem(selected = screen == item, onClick = { screen = item },
                        icon = { Icon(when(item) { "Home" -> Icons.Default.Home; "History" -> Icons.Default.History; else -> Icons.Default.Settings }, null) },
                        label = { Text(item) })
                }
            }
        }) { padding ->
            Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 18.dp)) {
                Spacer(Modifier.height(18.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(42.dp).background(Brush.linearGradient(listOf(Purple, Color(0xFFD946EF))), RoundedCornerShape(14.dp)), Alignment.Center) {
                        Icon(Icons.Default.Archive, null, tint = Color.White)
                    }
                    Spacer(Modifier.width(11.dp))
                    Column(Modifier.weight(1f)) {
                        Text("APKFUSION", fontSize = 20.sp, fontWeight = FontWeight.Black, letterSpacing = 1.2.sp)
                        Text("APKS & XAPK CONVERTER", fontSize = 9.sp, color = Muted, letterSpacing = 1.5.sp)
                    }
                    Surface(color = Color(0xFF29164A), shape = RoundedCornerShape(50)) { Text("PRO", Modifier.padding(horizontal=12.dp, vertical=6.dp), color=Color(0xFFE9D5FF), fontSize=11.sp, fontWeight=FontWeight.Bold) }
                }
                Spacer(Modifier.height(24.dp))
                when (screen) {
                    "Home" -> {
                        Text("Small Size. Big Power.", fontSize = 27.sp, fontWeight = FontWeight.Bold)
                        Text("Extract and inspect Android split packages.", color = Muted, fontSize = 13.sp)
                        Spacer(Modifier.height(22.dp))
                        SelectCard("Select XAPK", "Extract APK files from an XAPK archive", Icons.Default.Android) { pickArchive.launch(arrayOf("application/zip", "application/octet-stream", "*/*")) }
                        SelectCard("Select APKS", "Inspect base and split APK entries", Icons.Default.FolderZip) { pickArchive.launch(arrayOf("application/zip", "application/octet-stream", "*/*")) }
                        Spacer(Modifier.height(18.dp))
                        SectionTitle("RECENT CONVERSIONS")
                        if (logs.isEmpty()) EmptyText("Your recent operations will appear here.")
                        logs.take(4).forEach { HistoryRow(it) }
                        Spacer(Modifier.height(14.dp))
                        Text("SUPPORTED: .XAPK  •  .APKS  •  ZIP archives", color=Muted, fontSize=10.sp)
                    }
                    "Inspector" -> {
                        SectionTitle("FILE INSPECTOR")
                        Text(selectedName, fontWeight=FontWeight.SemiBold, fontSize=17.sp)
                        Text("Archive contents are read without loading the full file into memory.", color=Muted, fontSize=12.sp)
                        Spacer(Modifier.height(14.dp))
                        Button(onClick = {
                            val uri = selected ?: return@Button
                            busy = true; progress = 0f; message = "Scanning archive…"
                            scope.launch {
                                val result = withContext(Dispatchers.IO) { scanArchive(resolver, uri) }
                                entries = result
                                busy = false
                                message = if (result.isEmpty()) "No APK entries found. Check that this is a valid XAPK/APKS ZIP archive." else "Found ${result.size} APK file(s)."
                            }
                        }, enabled = !busy && selected != null, modifier=Modifier.fillMaxWidth(), colors=ButtonDefaults.buttonColors(containerColor=Purple)) {
                            Icon(Icons.Default.Search, null); Spacer(Modifier.width(8.dp)); Text("Inspect archive")
                        }
                        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth(), color=Neon)
                        Text(message, color=Muted, fontSize=12.sp)
                        entries.forEach { item ->
                            CardRow(item.name, formatSize(item.bytes), if (item.name.substringAfterLast('/').startsWith("base")) "BASE APK" else "APK / SPLIT")
                        }
                        if (entries.isNotEmpty()) {
                            Spacer(Modifier.height(12.dp))
                            Text("Split APKs are separate package components. They are not merged into one universal APK.", color=Color(0xFF67E8F9), fontSize=12.sp)
                            Button(onClick = { pickOutput.launch(null) }, modifier=Modifier.fillMaxWidth(), colors=ButtonDefaults.buttonColors(containerColor=Purple)) { Text("Choose output folder") }
                            Button(onClick = {
                                val tree = saveTarget
                                if (tree == null) { message = "Choose an output folder first."; return@Button }
                                val source = selected ?: return@Button
                                busy = true; message = "Extracting APK files…"
                                scope.launch {
                                    val count = withContext(Dispatchers.IO) { extractApks(resolver, source, tree) }
                                    busy = false
                                    message = "Extracted $count APK file(s)."
                                    logs = listOf(LogItem(selectedName, "Completed", count)) + logs
                                    screen = "Result"
                                }
                            }, enabled=!busy && saveTarget != null, modifier=Modifier.fillMaxWidth(), colors=ButtonDefaults.buttonColors(containerColor=Color(0xFF3B2363))) { Text("Extract APK files") }
                        }
                    }
                    "Result" -> {
                        SectionTitle("EXTRACTION RESULT")
                        Icon(Icons.Default.CheckCircle, null, tint=Color(0xFF22D3EE), modifier=Modifier.size(44.dp))
                        Text(message, fontSize=19.sp, fontWeight=FontWeight.Bold)
                        Text("Files were written to the folder you selected. Open that folder in your file manager to view or share them.", color=Muted, fontSize=13.sp)
                        Button(onClick = { screen = "Home" }, modifier=Modifier.fillMaxWidth(), colors=ButtonDefaults.buttonColors(containerColor=Purple)) { Text("Back to Home") }
                    }
                    "History" -> {
                        SectionTitle("CONVERSION HISTORY")
                        if (logs.isEmpty()) EmptyText("No conversion history yet.")
                        logs.forEach { HistoryRow(it) }
                        TextButton(onClick = { logs = emptyList() }) { Text("Clear history", color=Color(0xFFF0ABFC)) }
                    }
                    else -> {
                        SectionTitle("SETTINGS")
                        CardRow("Output folder", if (saveTarget == null) "Not selected" else "Selected", "STORAGE ACCESS FRAMEWORK")
                        CardRow("Theme", "Dark futuristic", "APPEARANCE")
                        CardRow("About APKFUSION", "Version 1.0", "SMALL SIZE. BIG POWER.")
                        Text("No broad storage permission is requested. Files are accessed only after you select them.", color=Muted, fontSize=12.sp)
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

@Composable private fun SelectCard(title: String, subtitle: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().padding(bottom=12.dp).clickable(onClick=onClick), shape=RoundedCornerShape(22.dp), colors=CardDefaults.cardColors(containerColor=Panel)) {
        Row(Modifier.padding(18.dp), verticalAlignment=Alignment.CenterVertically) {
            Box(Modifier.size(48.dp).background(Brush.linearGradient(listOf(Purple, Color(0xFF581C87))), RoundedCornerShape(15.dp)), Alignment.Center) { Icon(icon, null, tint=Color.White) }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) { Text(title, fontWeight=FontWeight.Bold, fontSize=16.sp); Text(subtitle, color=Muted, fontSize=11.sp) }
            Icon(Icons.Default.ChevronRight, null, tint=Neon)
        }
    }
}
@Composable private fun SectionTitle(s: String) { Text(s, color=Color(0xFFC4B5FD), fontSize=11.sp, fontWeight=FontWeight.Bold, letterSpacing=1.5.sp); Spacer(Modifier.height(12.dp)) }
@Composable private fun EmptyText(s: String) { Text(s, color=Muted, fontSize=12.sp, modifier=Modifier.padding(vertical=12.dp)) }
@Composable private fun CardRow(a: String, b: String, c: String) {
    Card(Modifier.fillMaxWidth().padding(bottom=8.dp), colors=CardDefaults.cardColors(containerColor=Panel), shape=RoundedCornerShape(15.dp)) {
        Column(Modifier.padding(14.dp)) { Text(a, fontWeight=FontWeight.SemiBold); Text("$b  •  $c", color=Muted, fontSize=11.sp) }
    }
}
@Composable private fun HistoryRow(it: LogItem) = CardRow(it.name, "${it.status} • ${it.count} APK(s)", "RECENT OPERATION")

private fun scanArchive(resolver: ContentResolver, uri: Uri): List<ApkItem> {
    val found = mutableListOf<ApkItem>()
    resolver.openInputStream(uri)?.use { input ->
        ZipInputStream(BufferedInputStream(input)).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                val safe = entry.name.replace('\\', '/')
                if (!entry.isDirectory && safe.lowercase().endsWith(".apk") && !safe.startsWith("/") && safe.split('/').none { it == ".." }) {
                    found.add(ApkItem(safe, uri, entry.size.coerceAtLeast(0)))
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }
    }
    return found
}

private fun extractApks(resolver: ContentResolver, source: Uri, tree: Uri): Int {
    val root = android.provider.DocumentsContract.buildDocumentUriUsingTree(tree, android.provider.DocumentsContract.getTreeDocumentId(tree))
    val resolverContext = resolver
    var count = 0
    resolver.openInputStream(source)?.use { input ->
        ZipInputStream(BufferedInputStream(input)).use { zip ->
            var entry = zip.nextEntry
            val seen = mutableSetOf<String>()
            while (entry != null) {
                val raw = entry.name.replace('\\', '/')
                if (!entry.isDirectory && raw.lowercase().endsWith(".apk") && !raw.startsWith("/") && raw.split('/').none { it == ".." }) {
                    var name = raw.substringAfterLast('/').replace(Regex("[^A-Za-z0-9._-]"), "_")
                    if (name.isBlank() || name == "." || name == "..") name = "extracted.apk"
                    var finalName = name
                    var n = 1
                    while (!seen.add(finalName.lowercase())) {
                        finalName = "${name.substringBeforeLast(".apk")}_$n.apk"; n++
                    }
                    val doc = android.provider.DocumentsContract.createDocument(resolverContext, root, "application/vnd.android.package-archive", finalName)
                    if (doc != null) {
                        resolverContext.openOutputStream(doc, "w")?.use { out ->
                            BufferedOutputStream(out).use { buffered -> zip.copyTo(buffered) }
                        }
                        count++
                    }
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }
    }
    return count
}
private fun formatSize(bytes: Long): String = if (bytes <= 0) "Size unavailable" else if (bytes < 1024*1024) "${bytes/1024} KB" else "%.2f MB".format(bytes / 1024.0 / 1024.0)
