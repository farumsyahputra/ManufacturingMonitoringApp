package id.ac.praktikum.monitoringproduksi.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.ac.praktikum.monitoringproduksi.data.PROBLEM_CATEGORIES
import id.ac.praktikum.monitoringproduksi.data.PROBLEM_IMPACTS
import id.ac.praktikum.monitoringproduksi.data.SHIFTS
import id.ac.praktikum.monitoringproduksi.data.currentShift
import id.ac.praktikum.monitoringproduksi.data.currentTimeHHmm
import id.ac.praktikum.monitoringproduksi.data.formatNumber
import id.ac.praktikum.monitoringproduksi.data.formatPercent2
import id.ac.praktikum.monitoringproduksi.ui.components.DatePickerField
import id.ac.praktikum.monitoringproduksi.ui.components.DropdownSelector
import id.ac.praktikum.monitoringproduksi.ui.components.TimePickerField
import id.ac.praktikum.monitoringproduksi.ui.components.decodeUriToBitmap
import id.ac.praktikum.monitoringproduksi.ui.components.encodeBitmapToJpegBase64
import id.ac.praktikum.monitoringproduksi.viewmodel.MonitoringViewModel

@Composable
fun InputScreen(
    viewModel: MonitoringViewModel,
    initialTab: Int = 0,
    prefillLineId: Int? = null,
    prefillMachineId: Int? = null,
    onPrefillConsumed: () -> Unit = {}
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF8FAFC))
    ) {
        // Tab Switcher Modern Bergaya Segmented Control
        Surface(
            color = Color.White,
            border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(modifier = Modifier.padding(16.dp)) {
                Surface(
                    color = Color(0xFFF1F5F9),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        SegmentedTabItem(
                            title = "Input Produksi",
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            modifier = Modifier.weight(1f)
                        )
                        SegmentedTabItem(
                            title = "Input Problem",
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        if (selectedTab == 0) {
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

@Composable
private fun SegmentedTabItem(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        selected = selected,
        onClick = onClick,
        shape = RoundedCornerShape(9.dp),
        color = if (selected) Color.White else Color.Transparent,
        border = if (selected) BorderStroke(1.dp, Color(0xFFE2E8F0)) else null,
        modifier = modifier
    ) {
        Box(
            modifier = Modifier.padding(vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = title,
                fontSize = 13.5.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.primary else Color(0xFF64748B)
            )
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

    LaunchedEffect(lineId) {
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
            add(m.id to "${m.machineName} (${m.machineCode}) - ${m.status}")
        }
    }
    val selectedMachineLabel = machineOptions.firstOrNull { it.first == machineId }?.second
        ?: "All Line (Tingkat Line)"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Card Formulir
        OutlinedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
            colors = CardDefaults.outlinedCardColors(containerColor = Color.White)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "LOKASI & WAKTU PRODUKSI",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF64748B),
                    letterSpacing = 0.5.sp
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
                    Text("Pilih Shift Kerja", fontSize = 12.sp, color = Color(0xFF64748B))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SHIFTS.forEach { s ->
                            val isSelected = shift == s
                            Surface(
                                selected = isSelected,
                                onClick = { shift = s },
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color(0xFFF8FAFC),
                                border = BorderStroke(1.dp, if (isSelected) MaterialTheme.colorScheme.primary else Color(0xFFE2E8F0)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Shift $s",
                                        fontSize = 13.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else Color(0xFF475569)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Card Hasil Output
        OutlinedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
            colors = CardDefaults.outlinedCardColors(containerColor = Color.White)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "HASIL OUTPUT & OPERATOR",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF64748B),
                    letterSpacing = 0.5.sp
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
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = Color(0xFFE2E8F0)
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = rejectText,
                        onValueChange = { if (it.all(Char::isDigit)) rejectText = it },
                        label = { Text("Jumlah Reject") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = Color(0xFFE2E8F0)
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }

                // Pratinjau kalkulasi otomatis
                Surface(
                    color = Color(0xFFF8FAFC),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Kalkulasi Otomatis:",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF0F172A)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Total Output: ${formatNumber(totalOutput)} unit", fontSize = 12.sp, color = Color(0xFF475569))
                            Text("Reject Rate: ${formatPercent2(rejectRate)}", fontSize = 12.sp, color = Color(0xFF475569))
                        }
                        Text(
                            text = "Kontribusi terhadap Target Line (${formatNumber(lineTarget)}): ${formatPercent2(estimatedAch)}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                OutlinedTextField(
                    value = operatorName,
                    onValueChange = { operatorName = it },
                    label = { Text("Nama Operator") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = Color(0xFFE2E8F0)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Catatan Tambahan (Opsional)") },
                    minLines = 2,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = Color(0xFFE2E8F0)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        validationError?.let {
            Text(
                text = "⚠️ $it",
                color = Color(0xFFE11D48),
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium
            )
        }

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
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Text(
                text = if (viewModel.isSubmitting) "Menyimpan data..." else "Simpan Data Produksi",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(modifier = Modifier.height(20.dp))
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

    LaunchedEffect(lineId) {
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
        m.id to "${m.machineName} (${m.machineCode}) - ${m.status}"
    }
    val selectedMachineLabel = machineOptions.firstOrNull { it.first == machineId }?.second
        ?: "Memuat daftar mesin..."

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        OutlinedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
            colors = CardDefaults.outlinedCardColors(containerColor = Color.White)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "LOKASI MESIN & KATEGORI",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF64748B),
                    letterSpacing = 0.5.sp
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
                    Text("Dampak Gangguan", fontSize = 12.sp, color = Color(0xFF64748B))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PROBLEM_IMPACTS.forEach { imp ->
                            val isSelected = impact == imp
                            Surface(
                                selected = isSelected,
                                onClick = { impact = imp },
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) Color(0xFFFFF1F2) else Color(0xFFF8FAFC),
                                border = BorderStroke(1.dp, if (isSelected) Color(0xFFFECDD3) else Color(0xFFE2E8F0)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = imp,
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) Color(0xFFBE123C) else Color(0xFF475569)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        OutlinedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
            colors = CardDefaults.outlinedCardColors(containerColor = Color.White)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "DETAIL MASALAH & FOTO",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF64748B),
                    letterSpacing = 0.5.sp
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Deskripsi Permasalahan Mesin") },
                    minLines = 3,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = Color(0xFFE2E8F0)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = reportedBy,
                    onValueChange = { reportedBy = it },
                    label = { Text("Nama Pelapor / Operator") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = Color(0xFFE2E8F0)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Foto Lampiran (Opsional)", fontSize = 12.sp, color = Color(0xFF64748B))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { cameraLauncher.launch(null) },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Ambil Kamera", fontSize = 12.5.sp)
                        }
                        OutlinedButton(
                            onClick = { galleryLauncher.launch("image/*") },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Pilih Galeri", fontSize = 12.5.sp)
                        }
                    }
                }

                photoBitmap?.let { bmp ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Pratinjau foto",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(160.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                            TextButton(
                                onClick = {
                                    photoBitmap = null
                                    photoBase64 = null
                                }
                            ) {
                                Text("Hapus Lampiran Foto", color = Color(0xFFE11D48), fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }

        validationError?.let {
            Text(
                text = "⚠️ $it",
                color = Color(0xFFE11D48),
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium
            )
        }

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
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Text(
                text = if (viewModel.isSubmitting) "Mengirim laporan..." else "Kirim Laporan Problem",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(modifier = Modifier.height(20.dp))
    }
}
