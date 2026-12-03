package id.ac.praktikum.monitoringproduksi.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.NetworkCheck
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import id.ac.praktikum.monitoringproduksi.data.ApiCheckResult
import id.ac.praktikum.monitoringproduksi.data.ApiEndpointOption
import id.ac.praktikum.monitoringproduksi.ui.theme.LocalQuietColors
import id.ac.praktikum.monitoringproduksi.ui.theme.tabular

/**
 * Menu pemilih REST API:
 * - Menampilkan daftar preset (Wi-Fi Lokal, ADB Reverse Wireless/USB, Emulator AVD) & server custom
 * - Cek kesehatan /api/health otomatis & paralel untuk semua server
 * - Tambah, uji, pilih, dan hapus server REST API custom
 */
@Composable
fun RestApiSelectorDialog(
    currentUrl: String,
    isDarkTheme: Boolean,
    themeTransition: ThemeTransitionController,
    onToggleTheme: () -> Unit,
    endpoints: List<ApiEndpointOption>,
    endpointChecks: Map<String, ApiCheckResult>,
    checkingUrls: Set<String>,
    isProbingAll: Boolean,
    onSelectUrl: (String) -> Unit,
    onAddCustomEndpoint: (name: String, rawUrl: String, selectAfterSave: Boolean) -> String?,
    onDeleteCustomEndpoint: (id: String) -> Unit,
    onTestEndpoint: (rawUrl: String, onResult: (ApiCheckResult) -> Unit) -> Unit,
    onTestAll: () -> Unit,
    onDismiss: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val quietColors = LocalQuietColors.current

    var selectedUrl by remember(currentUrl) { mutableStateOf(currentUrl) }
    var showAddForm by remember { mutableStateOf(false) }
    var customName by remember { mutableStateOf("") }
    var customUrl by remember { mutableStateOf("http://192.168.1.:8765/") }
    var customFormError by remember { mutableStateOf<String?>(null) }
    var customTestResult by remember { mutableStateOf<ApiCheckResult?>(null) }
    var isTestingCustom by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        onTestAll()
    }

    val dialogSurfaceBgState = animateColorAsState(
        targetValue = colorScheme.surface,
        animationSpec = tween(durationMillis = THEME_TRANSITION_DURATION_MS, easing = QuietThemeEase),
        label = "dialogSurfaceBg"
    )
    val themeCardBgState = animateColorAsState(
        targetValue = colorScheme.surfaceVariant.copy(alpha = 0.55f),
        animationSpec = tween(durationMillis = THEME_TRANSITION_DURATION_MS, easing = QuietThemeEase),
        label = "themeCardBg"
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val dialogShape = RoundedCornerShape(22.dp)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 24.dp)
                .clip(dialogShape)
                .drawBehind { drawRect(dialogSurfaceBgState.value) },
            shape = dialogShape,
            color = Color.Transparent,
            contentColor = colorScheme.onSurface,
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header dengan GPU dissolve sinkron
                ThemeDissolveContainer(controller = themeTransition) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .background(colorScheme.primaryContainer, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Dns,
                                    contentDescription = null,
                                    tint = colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "Pilih Server REST API",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colorScheme.onSurface
                                )
                                Text(
                                    text = "Pilih koneksi aktif atau tambah server baru",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        FilledTonalButton(
                            onClick = onTestAll,
                            enabled = !isProbingAll,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = colorScheme.surfaceVariant,
                                contentColor = colorScheme.primary
                            )
                        ) {
                            if (isProbingAll) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    strokeWidth = 2.dp,
                                    color = colorScheme.primary
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Cek",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }
                    }
                }

                // Pengaturan tampilan: selalu terlihat & bebas dari layer snapshot agar knob tetap licin
                val themeCardShape = RoundedCornerShape(14.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(themeCardShape)
                        .drawBehind { drawRect(themeCardBgState.value) }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Crossfade(
                        targetState = isDarkTheme,
                        animationSpec = tween(THEME_TRANSITION_DURATION_MS, easing = QuietThemeEase),
                        label = "themeLabelFade",
                        modifier = Modifier.weight(1f)
                    ) { dark ->
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Tampilan Aplikasi",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = colorScheme.onSurface
                            )
                            Text(
                                text = if (dark) "Mode Gelap aktif" else "Mode Terang aktif",
                                style = MaterialTheme.typography.bodySmall,
                                color = colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    NeumorphicThemeToggle(
                        isDark = isDarkTheme,
                        onToggle = onToggleTheme
                    )
                }

                // Daftar server + footer dengan GPU dissolve sinkron
                ThemeDissolveContainer(controller = themeTransition) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        // Scrollable list of endpoints + add custom form
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 380.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {

                    endpoints.forEach { option ->
                        val isSelected = selectedUrl == option.url
                        val isActive = currentUrl == option.url
                        val isChecking = option.url in checkingUrls
                        val checkResult = endpointChecks[option.url]

                        EndpointOptionCard(
                            option = option,
                            isSelected = isSelected,
                            isActive = isActive,
                            isChecking = isChecking,
                            checkResult = checkResult,
                            onClick = { selectedUrl = option.url },
                            onDelete = if (!option.isPreset) {
                                {
                                    if (selectedUrl == option.url) {
                                        selectedUrl = currentUrl
                                    }
                                    onDeleteCustomEndpoint(option.id)
                                }
                            } else null
                        )
                    }

                    // Show custom active URL if it is not in presets/custom list
                    if (endpoints.none { it.url == currentUrl }) {
                        val checkResult = endpointChecks[currentUrl]
                        val isChecking = currentUrl in checkingUrls
                        EndpointOptionCard(
                            option = ApiEndpointOption(
                                id = "active_custom",
                                name = "Server Aktif Saat Ini",
                                url = currentUrl,
                                description = "Alamat yang tersimpan sebelumnya",
                                isPreset = true
                            ),
                            isSelected = selectedUrl == currentUrl,
                            isActive = true,
                            isChecking = isChecking,
                            checkResult = checkResult,
                            onClick = { selectedUrl = currentUrl },
                            onDelete = null
                        )
                    }

                    // Expandable Add Custom REST API Form
                    Surface(
                        color = colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        showAddForm = !showAddForm
                                        customFormError = null
                                        customTestResult = null
                                    }
                                    .padding(vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Add,
                                        contentDescription = null,
                                        tint = colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Tambah REST API Custom",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = colorScheme.primary
                                    )
                                }
                                Text(
                                    text = if (showAddForm) "Tutup" else "Buka",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colorScheme.onSurfaceVariant
                                )
                            }

                            AnimatedVisibility(visible = showAddForm) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedTextField(
                                        value = customName,
                                        onValueChange = {
                                            customName = it
                                            customFormError = null
                                        },
                                        label = { Text("Nama Server (mis. Laptop Lab)") },
                                        singleLine = true,
                                        shape = MaterialTheme.shapes.small,
                                        colors = quietTextFieldColors(),
                                        textStyle = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = customUrl,
                                        onValueChange = {
                                            customUrl = it
                                            customFormError = null
                                            customTestResult = null
                                        },
                                        label = { Text("Base URL (http://IP:8765/)") },
                                        singleLine = true,
                                        shape = MaterialTheme.shapes.small,
                                        colors = quietTextFieldColors(),
                                        textStyle = MaterialTheme.typography.bodyMedium.tabular(),
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    customFormError?.let { err ->
                                        ValidationHint(message = err)
                                    }

                                    customTestResult?.let { res ->
                                        Surface(
                                            color = if (res.isReachable) quietColors.successBg else quietColors.dangerBg,
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = res.message,
                                                style = MaterialTheme.typography.bodySmall.copy(
                                                    fontWeight = FontWeight.Medium
                                                ),
                                                color = if (res.isReachable) quietColors.success else quietColors.danger,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        FilledTonalButton(
                                            onClick = {
                                                customFormError = null
                                                isTestingCustom = true
                                                onTestEndpoint(customUrl) { res ->
                                                    customTestResult = res
                                                    isTestingCustom = false
                                                }
                                            },
                                            enabled = customUrl.isNotBlank() && !isTestingCustom,
                                            shape = MaterialTheme.shapes.small,
                                            colors = ButtonDefaults.filledTonalButtonColors(
                                                containerColor = colorScheme.surface,
                                                contentColor = colorScheme.onSurface
                                            ),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            if (isTestingCustom) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(14.dp),
                                                    strokeWidth = 2.dp,
                                                    color = colorScheme.primary
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                            } else {
                                                Icon(
                                                    imageVector = Icons.Outlined.NetworkCheck,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                            }
                                            Text("Tes URL", style = MaterialTheme.typography.labelMedium)
                                        }

                                        Button(
                                            onClick = {
                                                val err = onAddCustomEndpoint(customName, customUrl, true)
                                                if (err != null) {
                                                    customFormError = err
                                                } else {
                                                    onDismiss()
                                                }
                                            },
                                            enabled = customName.isNotBlank() && customUrl.isNotBlank(),
                                            shape = MaterialTheme.shapes.small,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = colorScheme.primary,
                                                contentColor = colorScheme.onPrimary
                                            ),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Simpan & Pakai", style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Helpful wireless debugging tip
                    Surface(
                        color = colorScheme.primaryContainer.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = "Tips Debugging Nirkabel (HP Fisik)",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = colorScheme.primary
                            )
                            Text(
                                text = "Pastikan server berjalan: python backend\\server.py. Pilih 'Wi-Fi Lokal' jika satu Wi-Fi, atau pilih 'ADB Reverse' (127.0.0.1:8765) setelah menjalankan adb reverse tcp:8765 tcp:8765.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                HorizontalDivider(
                    thickness = 0.75.dp,
                    color = colorScheme.outlineVariant.copy(alpha = 0.6f)
                )

                // Footer buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Batal", color = colorScheme.onSurfaceVariant)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            onSelectUrl(selectedUrl)
                            onDismiss()
                        },
                        enabled = selectedUrl.isNotBlank(),
                        shape = MaterialTheme.shapes.small,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colorScheme.primary,
                            contentColor = colorScheme.onPrimary
                        )
                    ) {
                            Text("Gunakan Server", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    }
                }
            }
        }
    }
}

@Composable
private fun EndpointOptionCard(
    option: ApiEndpointOption,
    isSelected: Boolean,
    isActive: Boolean,
    isChecking: Boolean,
    checkResult: ApiCheckResult?,
    onClick: () -> Unit,
    onDelete: (() -> Unit)?
) {
    val colorScheme = MaterialTheme.colorScheme
    val quietColors = LocalQuietColors.current

    val containerColor = if (isSelected) {
        colorScheme.primaryContainer.copy(alpha = 0.55f)
    } else {
        colorScheme.surfaceVariant.copy(alpha = 0.55f)
    }
    val borderColor = if (isSelected) colorScheme.primary else Color.Transparent

    Surface(
        onClick = onClick,
        color = containerColor,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.25.dp, borderColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (isSelected) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (isSelected) colorScheme.primary else colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp)
                    )
                    Text(
                        text = option.name,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isActive) {
                        Surface(
                            color = colorScheme.primary,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "Aktif",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                if (onDelete != null) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Hapus server custom",
                            tint = quietColors.danger,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Text(
                text = option.url,
                style = MaterialTheme.typography.labelMedium.tabular().copy(
                    fontWeight = FontWeight.Medium
                ),
                color = colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 27.dp)
            )

            if (option.description.isNotBlank()) {
                Text(
                    text = option.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 27.dp)
                )
            }

            // Health status row
            Row(
                modifier = Modifier.padding(start = 27.dp, top = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                when {
                    isChecking -> {
                        CircularProgressIndicator(
                            modifier = Modifier.size(12.dp),
                            strokeWidth = 1.8.dp,
                            color = colorScheme.primary
                        )
                        Text(
                            text = "Menguji koneksi /api/health...",
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onSurfaceVariant
                        )
                    }
                    checkResult?.isReachable == true -> {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .background(quietColors.success, CircleShape)
                        )
                        Text(
                            text = checkResult.message,
                            style = MaterialTheme.typography.labelSmall.tabular().copy(
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = quietColors.success
                        )
                    }
                    checkResult != null -> {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .background(quietColors.danger, CircleShape)
                        )
                        Text(
                            text = if (isSelected) checkResult.message else "Tidak dapat dijangkau",
                            style = MaterialTheme.typography.labelSmall,
                            color = quietColors.danger,
                            maxLines = if (isSelected) 3 else 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    else -> {
                        Text(
                            text = "Belum dicek",
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
