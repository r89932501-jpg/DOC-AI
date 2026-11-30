package com.docai.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult

private val Navy = Color(0xFF080F1E)
private val Panel = Color(0xFF111D31)
private val Blue = Color(0xFF55B9FF)
private val Muted = Color(0xFF91A2B9)

data class DocItem(val name: String, val uri: Uri, val date: String)

class MainActivity : ComponentActivity() {
    private val documents = mutableStateListOf<DocItem>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            DocAiApp(
                documents = documents,
                onScan = { startScanner() },
                onImport = { importLauncher.launch(arrayOf("application/pdf", "image/*")) },
                onOpen = { openDocument(it) }
            )
        }
    }

    private val importLauncher = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let {
            contentResolver.takePersistableUriPermission(it, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            documents.add(0, DocItem("Импортированный документ", it, "Только что"))
        }
    }

    private fun startScanner() {
        val options = GmsDocumentScanningOptions.Builder()
            .setGalleryImportAllowed(true)
            .setPageLimit(20)
            .setResultFormats(
                GmsDocumentScanningOptions.RESULT_FORMAT_PDF,
                GmsDocumentScanningOptions.RESULT_FORMAT_JPEG
            )
            .setScannerMode(GmsDocumentScanningOptions.SCANNER_MODE_FULL)
            .build()
        GmsDocumentScanning.getClient(options)
            .getStartScanIntent(this)
            .addOnSuccessListener { sender ->
                scanLauncher.launch(IntentSenderRequest.Builder(sender).build())
            }
    }

    private val scanLauncher = registerForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        if (result.resultCode == RESULT_OK) {
            val scan = GmsDocumentScanningResult.fromActivityResultIntent(result.data)
            scan?.pdf?.uri?.let { uri ->
                documents.add(0, DocItem("Сканированный документ", uri, "Только что"))
            }
        }
    }

    private fun openDocument(item: DocItem) {
        val mime = if (item.uri.toString().contains(".pdf")) "application/pdf" else "*/*"
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(item.uri, mime)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching { startActivity(intent) }
    }
}

@Composable
private fun DocAiApp(
    documents: List<DocItem>,
    onScan: () -> Unit,
    onImport: () -> Unit,
    onOpen: (DocItem) -> Unit
) {
    var tab by remember { mutableStateOf(0) }
    var showAiInfo by remember { mutableStateOf(false) }

    MaterialTheme(
        colorScheme = darkColorScheme(
            background = Navy,
            surface = Panel,
            primary = Blue,
            onBackground = Color.White,
            onSurface = Color.White
        )
    ) {
        Scaffold(
            containerColor = Navy,
            bottomBar = {
                NavigationBar(containerColor = Panel, contentColor = Muted) {
                    NavigationBarItem(selected = tab == 0, onClick = { tab = 0 }, icon = { Icon(Icons.Default.Home, null) }, label = { Text("Главная") })
                    NavigationBarItem(selected = tab == 1, onClick = { tab = 1 }, icon = { Icon(Icons.Default.Folder, null) }, label = { Text("Документы") })
                    NavigationBarItem(selected = tab == 2, onClick = { tab = 2 }, icon = { Icon(Icons.Default.AutoAwesome, null) }, label = { Text("ИИ") })
                }
            }
        ) { padding ->
            when (tab) {
                0 -> HomeScreen(Modifier.padding(padding), documents.size, onScan, onImport, { tab = 1 })
                1 -> LibraryScreen(Modifier.padding(padding), documents, onOpen)
                else -> AiScreen(Modifier.padding(padding), documents.isNotEmpty(), { showAiInfo = true })
            }
        }
    }
    if (showAiInfo) {
        AlertDialog(
            onDismissRequest = { showAiInfo = false },
            title = { Text("ИИ-помощник DOC AI") },
            text = { Text("Подключение ИИ появится после настройки защищённого серверного API. Документы пока остаются на устройстве.") },
            confirmButton = { TextButton(onClick = { showAiInfo = false }) { Text("Понятно") } },
            containerColor = Panel
        )
    }
}

@Composable
private fun HomeScreen(
    modifier: Modifier,
    count: Int,
    onScan: () -> Unit,
    onImport: () -> Unit,
    onLibrary: () -> Unit
) {
    Column(modifier.fillMaxSize().padding(22.dp), verticalArrangement = Arrangement.spacedBy(22.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).background(Blue, CircleShape), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.DocumentScanner, null, tint = Navy)
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text("DOC AI", fontSize = 23.sp, fontWeight = FontWeight.Bold)
                Text("ТВОИ ДОКУМЕНТЫ. ПОД КОНТРОЛЕМ.", fontSize = 9.sp, color = Muted, letterSpacing = 1.sp)
            }
            Spacer(Modifier.weight(1f))
            Icon(Icons.Default.Shield, null, tint = Blue)
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Добро пожаловать", fontSize = 27.sp, fontWeight = FontWeight.Bold)
            Text("Сканируй, сохраняй и разбирай документы с помощью ИИ.", color = Muted)
        }
        Card(
            colors = CardDefaults.cardColors(containerColor = Panel),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("БЫСТРОЕ ДЕЙСТВИЕ", color = Blue, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Сканировать документ", fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
                        Text("Автообрезка и многостраничный PDF", color = Muted, fontSize = 12.sp)
                    }
                    Icon(Icons.Default.DocumentScanner, null, tint = Blue, modifier = Modifier.size(34.dp))
                }
                Button(onClick = onScan, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(15.dp)) {
                    Icon(Icons.Default.CameraAlt, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Начать сканирование")
                }
                OutlinedButton(onClick = onImport, modifier = Modifier.fillMaxWidth().height(50.dp), shape = RoundedCornerShape(15.dp)) {
                    Icon(Icons.Default.UploadFile, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Импортировать файл")
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Моя библиотека", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text("$count документов", color = Muted, fontSize = 12.sp)
            }
            TextButton(onClick = onLibrary) { Text("Открыть все") }
        }
        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF102943)), shape = RoundedCornerShape(20.dp)) {
            Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.AutoAwesome, null, tint = Blue, modifier = Modifier.size(30.dp))
                Spacer(Modifier.width(14.dp))
                Column {
                    Text("Умный анализ документов", fontWeight = FontWeight.SemiBold)
                    Text("Краткое содержание, даты, суммы и важные пункты — после подключения ИИ-сервера.", color = Muted, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun LibraryScreen(modifier: Modifier, docs: List<DocItem>, onOpen: (DocItem) -> Unit) {
    Column(modifier.fillMaxSize().padding(22.dp)) {
        Text("Документы", fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Text("Все твои сканы и импортированные файлы", color = Muted)
        Spacer(Modifier.height(20.dp))
        if (docs.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.FolderOpen, null, tint = Muted, modifier = Modifier.size(54.dp))
                    Spacer(Modifier.height(12.dp))
                    Text("Пока здесь пусто", fontWeight = FontWeight.SemiBold)
                    Text("Отсканируй документ или импортируй файл", color = Muted, fontSize = 12.sp)
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(docs) { doc ->
                    Card(
                        modifier = Modifier.fillMaxWidth().clickable { onOpen(doc) },
                        colors = CardDefaults.cardColors(containerColor = Panel),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.PictureAsPdf, null, tint = Blue, modifier = Modifier.size(30.dp))
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text(doc.name, fontWeight = FontWeight.SemiBold)
                                Text(doc.date, color = Muted, fontSize = 12.sp)
                            }
                            Icon(Icons.Default.ChevronRight, null, tint = Muted)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AiScreen(modifier: Modifier, hasDocs: Boolean, onInfo: () -> Unit) {
    Column(modifier.fillMaxSize().padding(22.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Text("ИИ-помощник", fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Text("Разбирай документы простым языком", color = Muted)
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(22.dp)) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(Icons.Default.AutoAwesome, null, tint = Blue, modifier = Modifier.size(38.dp))
                Text("Что умеет DOC AI", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                FeatureLine("Кратко пересказать длинный документ")
                FeatureLine("Найти даты, суммы и сроки")
                FeatureLine("Выделить важные пункты и риски")
                FeatureLine("Объяснить сложные формулировки")
                FeatureLine("Ответить на вопросы по содержимому")
                Button(onClick = onInfo, modifier = Modifier.fillMaxWidth()) {
                    Text(if (hasDocs) "Настроить ИИ-подключение" else "Как это будет работать")
                }
            }
        }
        Text("ИИ-функции пока не активны: требуется развернуть backend и добавить серверный ключ.", color = Muted, fontSize = 12.sp)
    }
}

@Composable
private fun FeatureLine(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.CheckCircle, null, tint = Blue, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(9.dp))
        Text(text, fontSize = 14.sp)
    }
}
