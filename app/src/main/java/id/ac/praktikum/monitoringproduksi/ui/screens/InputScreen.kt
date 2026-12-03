package id.ac.praktikum.monitoringproduksi.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.ac.praktikum.monitoringproduksi.data.PROBLEM_CATEGORIES
import id.ac.praktikum.monitoringproduksi.data.PROBLEM_IMPACTS
import id.ac.praktikum.monitoringproduksi.data.SHIFTS
import id.ac.praktikum.monitoringproduksi.data.currentShift
import id.ac.praktikum.monitoringproduksi.data.currentTimeHHmm
import id.ac.praktikum.monitoringproduksi.data.formatNumber
import id.ac.praktikum.monitoringproduksi.data.formatPercent2
import id.ac.praktikum.monitoringproduksi.ui.components.DatePickerField
import id.ac.praktikum.monitoringproduksi.ui.components.DropdownSelector
import id.ac.praktikum.monitoringproduksi.ui.components.ErrorBanner
import id.ac.praktikum.monitoringproduksi.ui.components.QuietSegmentedControl
import id.ac.praktikum.monitoringproduksi.ui.components.QuietSurface
import id.ac.praktikum.monitoringproduksi.ui.components.TimePickerField
import id.ac.praktikum.monitoringproduksi.ui.components.ValidationHint
import id.ac.praktikum.monitoringproduksi.ui.components.decodeUriToBitmap
import id.ac.praktikum.monitoringproduksi.ui.components.encodeBitmapToJpegBase64
import id.ac.praktikum.monitoringproduksi.ui.components.quietTextFieldColors
import id.ac.praktikum.monitoringproduksi.ui.theme.LocalQuietColors
import id.ac.praktikum.monitoringproduksi.ui.theme.tabular
import id.ac.praktikum.monitoringproduksi.viewmodel.MonitoringViewModel

/**
 * InputScreen — Quiet Minimalist Form dengan radius & permukaan tonal seragam.
 */
@Composable
fun InputScreen(
    viewModel: MonitoringViewModel,
    initialTab: Int = 0,
    prefillLineId: Int? = null,
    prefillMachineId: Int? = null,
    onPrefillConsumed: () -> Unit = {},
    onOpenServerConfig: () -> Unit = {}
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }
    val colorScheme = MaterialTheme.colorScheme

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colorScheme.background)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            QuietSegmentedControl(
                options = listOf("Input Produksi", "Lapor Problem"),
                selectedIndex = selectedTab,
                onSelect = { selectedTab = it }
            )
        }

        if (viewModel.dashboardError != null) {
            Box(modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 10.dp)) {
                ErrorBanner(
                    message = viewModel.dashboardError!!,
                    onRetry = { viewModel.refreshAll() },
                    onOpenServerConfig = onOpenServerConfig
                )
            }
        }

        AnimatedContent(
            targetState = selectedTab,
            transitionSpec = {
                val forward = targetState >= initialState
                val enter: (Int) -> Int = { if (forward) it / 16 else -it / 16 }
                val exit: (Int) -> Int = { if (forward) -it / 16 else it / 16 }
                (slideInHorizontally(tween(220, easing = FastOutSlowInEasing), enter) +
                    fadeIn(tween(200))) togetherWith
                    (slideOutHorizontally(tween(180, easing = FastOutSlowInEasing), exit) +
                        fadeOut(tween(160)))
            },
            label = "inputFormSwitch"
        ) { tab ->
            if (tab == 0) {
                ProductionInputForm(
                    viewModel = viewModel,
                    prefillLineId = prefillLineId,
                    prefillMachineId = prefillMachineId,
                    onPrefillConsumed = onPrefillConsumed
                )
            } else {
                ProblemInputForm(
                    viewModel = viewModel,
                    prefillLineId = prefillLineId,
                    prefillMachineId = prefillMachineId,
                    onPrefillConsumed = onPrefillConsumed
                )
            }
        }
    }
}

@Composable
private fun ProductionInputForm(
    viewModel: MonitoringViewModel,
    prefillLineId: Int?,
    prefillMachineId: Int?,
    onPrefillConsumed: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val lines = viewModel.dashboard?.lines.orEmpty()
    var lineId by remember { mutableIntStateOf(prefillLineId ?: lines.firstOrNull()?.id ?: 1) }
    var machineId by remember { mutableStateOf<Int?>(prefillMachineId) }
    var productionDate by remember { mutableStateOf(viewModel.selectedDate) }
    var productionTime by remember { mutableStateOf(currentTimeHHmm()) }
    var shift by remember { mutableIntStateOf(currentShift()) }
    var okText by remember { mutableStateOf("") }
    var rejectText by remember { mutableStateOf("0") }
    var operatorName by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(prefillLineId, prefillMachineId) {
        if (prefillLineId != null) {
            lineId = prefillLineId
            machineId = prefillMachineId
            onPrefillConsumed()
        }
    }

    LaunchedEffect(lineId, viewModel.baseUrl, viewModel.apiSessionVersion) {
        viewModel.loadFormMachines(lineId)
    }

    val selectedLine = lines.firstOrNull { it.id == lineId }
    val lineTarget = selectedLine?.target ?: 1000
    val okQty = okText.toIntOrNull() ?: 0
    val rejectQty = rejectText.toIntOrNull() ?: 0
    val totalOutput = okQty + rejectQty
    val rejectRate = if (totalOutput > 0) rejectQty * 100.0 / totalOutput else 0.0
    val estimatedAch = if (lineTarget > 0) okQty * 100.0 / lineTarget else 0.0

    val lineOptions = if (lines.isNotEmpty()) {
        lines.map { it.id to "${it.lineName} (${it.lineCode})" }
    } else {
        (1..10).map { it to "Line ${it.toString().padStart(2, '0')}" }
    }

    val machineOptions = buildList<Pair<Int?, String>> {
        add(null to "All Line (Tingkat Line)")
        viewModel.formMachines.forEach { m ->
            add(m.id to "${m.machineName} (${m.machineCode}) · ${m.status}")
        }
    }
    val selectedMachineLabel = machineOptions.firstOrNull { it.first == machineId }?.second
        ?: "All Line (Tingkat Line)"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Section 1: Lokasi & Waktu
        QuietSurface(modifier = Modifier.fillMaxWidth(), cornerRadius = 18.dp) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "LOKASI & WAKTU",
                    style = MaterialTheme.typography.labelSmall,
                    color = colorScheme.onSurfaceVariant
                )

                DropdownSelector(
                    label = "Line Produksi",
                    selectedText = lineOptions.firstOrNull { it.first == lineId }?.second ?: "Line 01",
                    options = lineOptions,
                    onSelected = {
                        lineId = it
                        machineId = null
                    }
                )

                DropdownSelector(
                    label = "Mesin / Tingkat Line",
                    selectedText = selectedMachineLabel,
                    options = machineOptions,
                    onSelected = { machineId = it }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DatePickerField(
                        label = "Tanggal",
                        isoDate = productionDate,
                        onDateSelected = { productionDate = it },
                        modifier = Modifier.weight(1.2f)
                    )
                    TimePickerField(
                        label = "Jam",
                        timeHHmm = productionTime,
                        onTimeSelected = { productionTime = it },
                        modifier = Modifier.weight(0.8f)
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Shift Kerja",
                        style = MaterialTheme.typography.labelMedium,
                        color = colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SHIFTS.forEach { s ->
                            val isSelected = shift == s
                            val bg by animateColorAsState(
                                targetValue = if (isSelected) colorScheme.primaryContainer else colorScheme.surfaceVariant,
                                animationSpec = tween(180),
                                label = "shiftBg"
                            )
                            val fg by animateColorAsState(
                                targetValue = if (isSelected) colorScheme.primary else colorScheme.onSurfaceVariant,
                                animationSpec = tween(180),
                                label = "shiftFg"
                            )
                            Surface(
                                onClick = { shift = s },
                                shape = MaterialTheme.shapes.small,
                                color = bg,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Shift $s",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                                        ),
                                        color = fg
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Section 2: Hasil Output & Operator
        QuietSurface(modifier = Modifier.fillMaxWidth(), cornerRadius = 18.dp) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "OUTPUT & OPERATOR",
                    style = MaterialTheme.typography.labelSmall,
                    color = colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = okText,
                        onValueChange = { if (it.all(Char::isDigit)) okText = it },
                        label = { Text("Jumlah OK") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = MaterialTheme.shapes.small,
                        colors = quietTextFieldColors(),
                        textStyle = MaterialTheme.typography.bodyMedium.tabular(),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = rejectText,
                        onValueChange = { if (it.all(Char::isDigit)) rejectText = it },
                        label = { Text("Jumlah Reject") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = MaterialTheme.shapes.small,
                        colors = quietTextFieldColors(),
                        textStyle = MaterialTheme.typography.bodyMedium.tabular(),
                        modifier = Modifier.weight(1f)
                    )
                }

                // Tonal Calculation Recap
                Surface(
                    color = colorScheme.primaryContainer.copy(alpha = 0.55f),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Total ${formatNumber(totalOutput)} unit",
                                style = MaterialTheme.typography.labelMedium.tabular().copy(
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = colorScheme.onSurface
                            )
                            Text(
                                text = "Reject ${formatPercent2(rejectRate)}",
                                style = MaterialTheme.typography.bodySmall.tabular(),
                                color = colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "Kontribusi target (${formatNumber(lineTarget)}): ${formatPercent2(estimatedAch)}",
                            style = MaterialTheme.typography.bodySmall.tabular().copy(
                                fontWeight = FontWeight.Medium
                            ),
                            color = colorScheme.primary
                        )
                    }
                }

                OutlinedTextField(
                    value = operatorName,
                    onValueChange = { operatorName = it },
                    label = { Text("Nama Operator") },
                    singleLine = true,
                    shape = MaterialTheme.shapes.small,
                    colors = quietTextFieldColors(),
                    textStyle = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Catatan (Opsional)") },
                    minLines = 2,
                    shape = MaterialTheme.shapes.small,
                    colors = quietTextFieldColors(),
                    textStyle = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        validationError?.let { ValidationHint(message = it) }

        Button(
            onClick = {
                val ok = okText.toIntOrNull()
                val rej = rejectText.toIntOrNull() ?: 0
                when {
                    ok == null || ok < 0 -> validationError = "Masukkan jumlah produksi OK yang valid."
                    operatorName.isBlank() -> validationError = "Nama operator wajib diisi."
                    else -> {
                        validationError = null
                        viewModel.submitProduction(
                            lineId = lineId,
                            machineId = machineId,
                            productionDate = productionDate,
                            productionTime = productionTime,
                            shift = shift,
                            productionOk = ok,
                            rejectQty = rej,
                            operatorName = operatorName,
                            notes = notes
                        ) {
                            okText = ""
                            rejectText = "0"
                            notes = ""
                        }
                    }
                }
            },
            enabled = !viewModel.isSubmitting,
            shape = MaterialTheme.shapes.small,
            colors = ButtonDefaults.buttonColors(
                containerColor = colorScheme.primary,
                contentColor = colorScheme.onPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        ) {
            Text(
                text = if (viewModel.isSubmitting) "Menyimpan data..." else "Simpan Data Produksi",
                style = MaterialTheme.typography.labelLarge
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun ProblemInputForm(
    viewModel: MonitoringViewModel,
    prefillLineId: Int?,
    prefillMachineId: Int?,
    onPrefillConsumed: () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    val quietColors = LocalQuietColors.current
    val lines = viewModel.dashboard?.lines.orEmpty()
    var lineId by remember { mutableIntStateOf(prefillLineId ?: lines.firstOrNull()?.id ?: 1) }
    var machineId by remember { mutableStateOf<Int?>(prefillMachineId) }
    var category by remember { mutableStateOf(PROBLEM_CATEGORIES.first()) }
    var impact by remember { mutableStateOf(PROBLEM_IMPACTS.first()) }
    var description by remember { mutableStateOf("") }
    var reportedBy by remember { mutableStateOf("") }
    var photoBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var photoBase64 by remember { mutableStateOf<String?>(null) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            val bmp = decodeUriToBitmap(context.contentResolver, uri)
            if (bmp != null) {
                photoBitmap = bmp
                photoBase64 = encodeBitmapToJpegBase64(bmp)
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bmp ->
        if (bmp != null) {
            photoBitmap = bmp
            photoBase64 = encodeBitmapToJpegBase64(bmp)
        }
    }

    LaunchedEffect(prefillLineId, prefillMachineId) {
        if (prefillLineId != null) {
            lineId = prefillLineId
            machineId = prefillMachineId
            onPrefillConsumed()
        }
    }

    LaunchedEffect(lineId, viewModel.baseUrl, viewModel.apiSessionVersion) {
        viewModel.loadFormMachines(lineId)
    }

    LaunchedEffect(viewModel.formMachines) {
        if (machineId == null || viewModel.formMachines.none { it.id == machineId }) {
            machineId = viewModel.formMachines.firstOrNull()?.id
        }
    }

    val lineOptions = if (lines.isNotEmpty()) {
        lines.map { it.id to "${it.lineName} (${it.lineCode})" }
    } else {
        (1..10).map { it to "Line ${it.toString().padStart(2, '0')}" }
    }
    val machineOptions = viewModel.formMachines.map { m ->
        m.id to "${m.machineName} (${m.machineCode}) · ${m.status}"
    }
    val selectedMachineLabel = machineOptions.firstOrNull { it.first == machineId }?.second
        ?: "Memuat daftar mesin..."

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Section 1: Lokasi & Kategori
        QuietSurface(modifier = Modifier.fillMaxWidth(), cornerRadius = 18.dp) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "MESIN & KATEGORI",
                    style = MaterialTheme.typography.labelSmall,
                    color = colorScheme.onSurfaceVariant
                )

                DropdownSelector(
                    label = "Line Produksi",
                    selectedText = lineOptions.firstOrNull { it.first == lineId }?.second ?: "Line 01",
                    options = lineOptions,
                    onSelected = {
                        lineId = it
                        machineId = null
                    }
                )

                DropdownSelector(
                    label = "Nomor Mesin",
                    selectedText = selectedMachineLabel,
                    options = machineOptions,
                    onSelected = { machineId = it },
                    enabled = machineOptions.isNotEmpty()
                )

                DropdownSelector(
                    label = "Kategori Gangguan",
                    selectedText = category,
                    options = PROBLEM_CATEGORIES.map { it to it },
                    onSelected = { category = it }
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Dampak Gangguan",
                        style = MaterialTheme.typography.labelMedium,
                        color = colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PROBLEM_IMPACTS.forEach { imp ->
                            val isSelected = impact == imp
                            val style = quietColors.forProblemImpact(imp)
                            val bg by animateColorAsState(
                                targetValue = if (isSelected) style.bg else colorScheme.surfaceVariant,
                                animationSpec = tween(180),
                                label = "impactBg"
                            )
                            val fg by animateColorAsState(
                                targetValue = if (isSelected) style.fg else colorScheme.onSurfaceVariant,
                                animationSpec = tween(180),
                                label = "impactFg"
                            )
                            Surface(
                                onClick = { impact = imp },
                                shape = MaterialTheme.shapes.small,
                                color = bg,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = imp,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                                        ),
                                        color = fg,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Section 2: Detail & Lampiran Foto
        QuietSurface(modifier = Modifier.fillMaxWidth(), cornerRadius = 18.dp) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "DETAIL & LAMPIRAN",
                    style = MaterialTheme.typography.labelSmall,
                    color = colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Deskripsi Gangguan Mesin") },
                    minLines = 3,
                    shape = MaterialTheme.shapes.small,
                    colors = quietTextFieldColors(),
                    textStyle = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = reportedBy,
                    onValueChange = { reportedBy = it },
                    label = { Text("Nama Pelapor / Operator") },
                    singleLine = true,
                    shape = MaterialTheme.shapes.small,
                    colors = quietTextFieldColors(),
                    textStyle = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.fillMaxWidth()
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Foto Lampiran (Opsional)",
                        style = MaterialTheme.typography.labelMedium,
                        color = colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FilledTonalButton(
                            onClick = { cameraLauncher.launch(null) },
                            shape = MaterialTheme.shapes.small,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = colorScheme.surfaceVariant,
                                contentColor = colorScheme.onSurface
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PhotoCamera,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Kamera", style = MaterialTheme.typography.labelMedium)
                        }
                        FilledTonalButton(
                            onClick = { galleryLauncher.launch("image/*") },
                            shape = MaterialTheme.shapes.small,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = colorScheme.surfaceVariant,
                                contentColor = colorScheme.onSurface
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PhotoLibrary,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Galeri", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                photoBitmap?.let { bmp ->
                    Surface(
                        color = colorScheme.surfaceVariant,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Pratinjau foto",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(160.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                            TextButton(
                                onClick = {
                                    photoBitmap = null
                                    photoBase64 = null
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = null,
                                    tint = quietColors.danger,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Hapus Foto",
                                    color = quietColors.danger,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                }
            }
        }

        validationError?.let { ValidationHint(message = it) }

        Button(
            onClick = {
                val targetMachine = machineId
                when {
                    targetMachine == null -> validationError = "Pilih mesin terlebih dahulu."
                    description.isBlank() -> validationError = "Deskripsi permasalahan wajib diisi."
                    reportedBy.isBlank() -> validationError = "Nama pelapor wajib diisi."
                    else -> {
                        validationError = null
                        viewModel.submitProblem(
                            lineId = lineId,
                            machineId = targetMachine,
                            category = category,
                            description = description,
                            impact = impact,
                            reportedBy = reportedBy,
                            photoBase64 = photoBase64
                        ) {
                            description = ""
                            photoBitmap = null
                            photoBase64 = null
                        }
                    }
                }
            },
            enabled = !viewModel.isSubmitting,
            shape = MaterialTheme.shapes.small,
            colors = ButtonDefaults.buttonColors(
                containerColor = colorScheme.primary,
                contentColor = colorScheme.onPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        ) {
            Text(
                text = if (viewModel.isSubmitting) "Mengirim laporan..." else "Kirim Laporan Problem",
                style = MaterialTheme.typography.labelLarge
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}
