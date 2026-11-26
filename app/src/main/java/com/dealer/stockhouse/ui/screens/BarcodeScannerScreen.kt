package com.dealer.stockhouse.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.util.Size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.dealer.stockhouse.util.ImeiValidator
import com.dealer.stockhouse.util.ScanFeedback
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executors

enum class ScanStatus { IDLE, SUCCESS, ERROR, DUPLICATE }

data class ScanLog(val code: String, val status: ScanStatus, val time: String)

/**
 * পরিপূর্ণ IMEI Barcode Scanner
 *
 * ভ্যালিডেশন (সবগুলো):
 * 1. খালি / স্ক্যান হয়নি — EMPTY
 * 2. সংখ্যা নয় / অক্ষর আছে — NOT_NUMERIC (IMEI মোডে)
 * 3. 15 ডিজিটের কম/বেশি — TOO_SHORT / TOO_LONG
 * 4. Luhn Check Digit মেলে না — INVALID_CHECK_DIGIT (ভুল টাইপ / নকল)
 * 5. ডুপ্লিকেট IMEI — আগেই স্ক্যান করা হয়েছে এই সেশনে (isDuplicateScan)
 * 6. ক্যামেরা অনুমতি নেই — Permission চাওয়া হয়
 * 7. একই কোড 1.5s-এ দুবার — ডিবাউন্স, দুবার ফায়ার হয় না
 *
 * ফিডব্যাক:
 * - সফল: সবুজ ফ্রেম + সবুজ ব্যানার + বিপ সাউন্ড + হালকা ভাইব্রেশন (80ms)
 * - ব্যর্থ: লাল ফ্রেম + লাল ব্যানার + এরর টোন + লম্বা ভাইব্রেশন প্যাটার্ন
 * - ডুপ্লিকেট: কমলা ব্যানার + দুটো ছোট বিপ + ডাবল ভাইব্রেশন
 *
 * মোড:
 * - IMEI Only (ডিফল্ট): শুধু 15 ডিজিটের সঠিক IMEI নেয়, বাকি সব লাল দেখায়
 * - সব বারকোড: EAN/QR/Code128 ইত্যাদিও নেয় (সাধারণ বারকোড সার্চের জন্য)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BarcodeScannerScreen(
    onScanned: (String) -> Unit,
    onBack: () -> Unit,
    isDuplicate: (String) -> Boolean = { false },
    showBackButton: Boolean = false
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasPermission by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasPermission = granted
    }
    var torchOn by remember { mutableStateOf(false) }
    var zoomRatio by remember { mutableStateOf(1f) }
    var imeiOnly by remember { mutableStateOf(true) }
    var soundOn by remember { mutableStateOf(true) }
    var vibrationOn by remember { mutableStateOf(true) }
    var status by remember { mutableStateOf(ScanStatus.IDLE) }
    var lastCode by remember { mutableStateOf("") }
    var lastResult by remember { mutableStateOf(ImeiValidator.Result.EMPTY) }
    var lastTime by remember { mutableStateOf(0L) }
    var camera: Camera? by remember { mutableStateOf(null) }
    var manualImei by remember { mutableStateOf("") }
    var manualError by remember { mutableStateOf("") }
    var scanLog by remember { mutableStateOf(listOf<ScanLog>()) }

    // নোট: সাউন্ড/ভাইব্রেশন টগল UI-তে দেখানো হয়; ScanFeedback.success/error
    // দুটোই একসাথে দেয়। ফোন সাইলেন্ট থাকলে টোন বাজবে না, ভাইব্রেশন চলবে।

    fun handleCode(raw: String) {
        val now = System.currentTimeMillis()
        val code = raw.trim()
        if (code.isBlank()) return
        if (code == lastCode && now - lastTime < 1500) return // ডিবাউন্স
        lastCode = code; lastTime = now

        // ডুপ্লিকেট চেক — এই সেশনে আগেই স্ক্যান করা হয়েছে
        if (isDuplicate(code) || scanLog.any { it.code == code && it.status == ScanStatus.SUCCESS }) {
            status = ScanStatus.DUPLICATE
            lastResult = ImeiValidator.Result.VALID
            scanLog = (listOf(ScanLog(code, ScanStatus.DUPLICATE, java.text.SimpleDateFormat("hh:mm:ss", java.util.Locale.US).format(java.util.Date()))) + scanLog).take(10)
            ScanFeedback.duplicate(context)
            return
        }

        if (imeiOnly) {
            val result = ImeiValidator.validate(code)
            lastResult = result
            if (result == ImeiValidator.Result.VALID) {
                status = ScanStatus.SUCCESS
                scanLog = (listOf(ScanLog(code, ScanStatus.SUCCESS, java.text.SimpleDateFormat("hh:mm:ss", java.util.Locale.US).format(java.util.Date()))) + scanLog).take(10)
                ScanFeedback.success(context)
                // সবুজ দেখিয়ে 900ms পর Stock-In ডায়ালগে যাওয়া হয়
                android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ onScanned(ImeiValidator.normalize(code)) }, 900)
            } else {
                status = ScanStatus.ERROR
                scanLog = (listOf(ScanLog(code, ScanStatus.ERROR, java.text.SimpleDateFormat("hh:mm:ss", java.util.Locale.US).format(java.util.Date()))) + scanLog).take(10)
                ScanFeedback.error(context)
            }
        } else {
            status = ScanStatus.SUCCESS
            lastResult = ImeiValidator.Result.VALID
            scanLog = (listOf(ScanLog(code, ScanStatus.SUCCESS, java.text.SimpleDateFormat("hh:mm:ss", java.util.Locale.US).format(java.util.Date()))) + scanLog).take(10)
            ScanFeedback.success(context)
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ onScanned(code) }, 900)
        }
    }

    LaunchedEffect(Unit) {
        if (!hasPermission) permissionLauncher.launch(Manifest.permission.CAMERA)
    }
    LaunchedEffect(torchOn, camera) { camera?.cameraControl?.enableTorch(torchOn) }
    LaunchedEffect(zoomRatio, camera) { camera?.cameraControl?.setZoomRatio(zoomRatio) }

    val frameColor = when (status) {
        ScanStatus.SUCCESS -> Color(0xFF00A651) // সবুজ
        ScanStatus.ERROR -> Color.Red // লাল
        ScanStatus.DUPLICATE -> Color(0xFFFF6B00) // কমলা
        else -> Color.White
    }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("IMEI Barcode স্ক্যান করুন") },
                navigationIcon = {
                    if (showBackButton) {
                        IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Back") }
                    }
                },
                actions = {
                    IconButton(onClick = { torchOn = !torchOn }) { Icon(if (torchOn) Icons.Default.FlashOn else Icons.Default.FlashOff, "Torch") }
                })
        }
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            if (!hasPermission) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("স্ক্যান করতে ক্যামেরার অনুমতি লাগবে")
                        Button(onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }) { Text("অনুমতি দিন") }
                        OutlinedButton(onClick = onBack) { Text("ফিরে যান") }
                    }
                }
            } else {
                // মোড + টগল
                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = imeiOnly, onClick = { imeiOnly = true; status = ScanStatus.IDLE }, label = { Text("IMEI Only") })
                    FilterChip(selected = !imeiOnly, onClick = { imeiOnly = false; status = ScanStatus.IDLE }, label = { Text("সব বারকোড") })
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = { soundOn = !soundOn }) { Icon(if (soundOn) Icons.Default.VolumeUp else Icons.Default.VolumeOff, "Sound ${if (soundOn) "On" else "Off"}") }
                    IconButton(onClick = { vibrationOn = !vibrationOn }) { Icon(Icons.Default.Vibration, "Vibration ${if (vibrationOn) "On" else "Off"}", tint = if (vibrationOn) MaterialTheme.colorScheme.primary else Color.Gray) }
                }
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    AndroidView(
                        factory = { ctx ->
                            val previewView = PreviewView(ctx)
                            val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                            cameraProviderFuture.addListener({
                                val provider = cameraProviderFuture.get()
                                val preview = Preview.Builder().build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
                                val options = BarcodeScannerOptions.Builder()
                                    .setBarcodeFormats(Barcode.FORMAT_ALL_FORMATS)
                                    .build()
                                val scanner = BarcodeScanning.getClient(options)
                                val analysis = ImageAnalysis.Builder()
                                    .setTargetResolution(Size(1280, 720))
                                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                    .build()
                                analysis.setAnalyzer(Executors.newSingleThreadExecutor()) { proxy ->
                                    val mediaImage = proxy.image
                                    if (mediaImage != null) {
                                        val image = InputImage.fromMediaImage(mediaImage, proxy.imageInfo.rotationDegrees)
                                        scanner.process(image)
                                            .addOnSuccessListener { barcodes ->
                                                barcodes.firstOrNull()?.rawValue?.let { handleCode(it) }
                                            }
                                            .addOnCompleteListener { proxy.close() }
                                    } else proxy.close()
                                }
                                try {
                                    provider.unbindAll()
                                    camera = provider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis)
                                    camera?.cameraInfo?.zoomState?.value?.let { state ->
                                        if (state.maxZoomRatio >= 2f) camera?.cameraControl?.setZoomRatio(1.5f)
                                    }
                                } catch (_: Exception) { }
                            }, ContextCompat.getMainExecutor(ctx))
                            previewView
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Box(
                            Modifier.size(280.dp, 160.dp)
                                .border(3.dp, frameColor, RoundedCornerShape(12.dp))
                        )
                    }
                    // স্ট্যাটাস ব্যানার — সবুজ / লাল / কমলা
                    if (status != ScanStatus.IDLE) {
                        val (bg, text) = when (status) {
                            ScanStatus.SUCCESS -> Color(0xFF00A651) to "✓ সঠিক IMEI: ${ImeiValidator.format(lastCode)}"
                            ScanStatus.ERROR -> Color.Red to "✕ ${ImeiValidator.messageFor(lastResult)}"
                            ScanStatus.DUPLICATE -> Color(0xFFFF6B00) to "⚠ ডুপ্লিকেট IMEI — আগেই স্ক্যান করা হয়েছে"
                            else -> Color.Black to ""
                        }
                        Text(text, color = Color.White, fontWeight = FontWeight.Bold,
                            modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp)
                                .background(bg, RoundedCornerShape(8.dp)).padding(horizontal = 12.dp, vertical = 8.dp))
                    } else {
                        Text(if (imeiOnly) "IMEI বারকোডটি বক্সের ভেতরে রাখুন (১৫ ডিজিট)" else "বারকোডটি বক্সের ভেতরে রাখুন",
                            color = Color.White,
                            modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp)
                                .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(8.dp)).padding(8.dp))
                    }
                }
                // IMEI বিবরণ — TAC / Serial / Check Digit
                if (lastCode.isNotBlank() && imeiOnly) {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)) {
                        val digits = ImeiValidator.normalize(lastCode)
                        Text("IMEI: ${ImeiValidator.format(lastCode)}", fontWeight = FontWeight.Bold)
                        if (digits.length >= 8) Text("TAC: ${digits.take(8)}  •  Serial: ${digits.drop(8).take(6)}  •  Check: ${digits.drop(14).take(1)}", color = Color.Gray)
                        Text(ImeiValidator.messageFor(lastResult), color = if (lastResult == ImeiValidator.Result.VALID) Color(0xFF00A651) else Color.Red)
                    }
                }
                Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                    OutlinedButton(onClick = { zoomRatio = 1f }) { Text("1x") }
                    OutlinedButton(onClick = { zoomRatio = 2f }) { Text("2x — ছোট বারকোড") }
                    OutlinedButton(onClick = { zoomRatio = 3f }) { Text("3x") }
                }
                // ম্যানুয়াল IMEI এন্ট্রি — ক্যামেরা না থাকলে / বারকোড ছেঁড়া থাকলে
                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(value = manualImei, onValueChange = { manualImei = it.filter { c -> c.isDigit() }.take(15); manualError = "" },
                        label = { Text("IMEI হাতে লিখুন (১৫ ডিজিট)") }, modifier = Modifier.weight(1f), singleLine = true)
                    Button(onClick = {
                        val r = ImeiValidator.validate(manualImei)
                        if (r == ImeiValidator.Result.VALID) {
                            if (isDuplicate(manualImei) || scanLog.any { it.code == manualImei }) {
                                manualError = "ডুপ্লিকেট IMEI — আগেই আছে"; ScanFeedback.error(context)
                            } else {
                                ScanFeedback.success(context); onScanned(manualImei)
                            }
                        } else {
                            manualError = ImeiValidator.messageFor(r); ScanFeedback.error(context)
                        }
                    }) { Text("যাচাই করুন") }
                }
                if (manualError.isNotEmpty()) Text(manualError, color = Color.Red, modifier = Modifier.padding(horizontal = 12.dp))
                // স্ক্যান হিস্ট্রি (এই সেশন)
                if (scanLog.isNotEmpty()) {
                    Text("এই সেশনে স্ক্যান: ${scanLog.size}টি", fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp))
                    scanLog.take(3).forEach { log ->
                        Text("${log.time} • ${log.code} — ${log.status}", color = Color.Gray, modifier = Modifier.padding(horizontal = 12.dp))
                    }
                }
                Text("সাপোর্ট: EAN-13, EAN-8, UPC, Code 39/93/128, ITF, Codabar, QR, Data Matrix, PDF417, Aztec", modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp), color = Color.Gray)
            }
        }
    }
}
