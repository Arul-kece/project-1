package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.BudgetAllocationEntity
import com.example.data.local.FinancialTargetEntity
import com.example.data.local.TransactionType
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddTransactionDialog(
    initialType: TransactionType = TransactionType.EXPENSE,
    onDismiss: () -> Unit,
    onConfirm: (
        title: String,
        category: String,
        type: TransactionType,
        amount: Long,
        account: String,
        paymentMethod: String
    ) -> Unit
) {
    var selectedType by remember { mutableStateOf(initialType) }
    var title by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var category by remember {
        mutableStateOf(if (initialType == TransactionType.INCOME) "Gaji & Side" else "Kebutuhan Pokok")
    }
    var account by remember { mutableStateOf("BCA") }
    var paymentMethod by remember { mutableStateOf("Transfer") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val categories = when (selectedType) {
        TransactionType.INCOME -> listOf("Gaji & Side", "Freelance", "Bonus", "Bunga Tabungan")
        TransactionType.EXPENSE -> listOf("Kebutuhan Pokok", "F&B / Lifestyle", "Transportasi", "Belanja Rumah", "Utilitas")
        TransactionType.AUTO_SPLIT -> listOf("Tabungan Darurat", "Investasi Rutin", "Kebutuhan Pokok", "Hiburan")
    }
    val accounts = listOf("BCA", "Mandiri", "Jago", "Jenius", "Tunai")

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        title = {
            Text(
                text = "Catat Transaksi Baru",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        TransactionType.INCOME to "Masuk",
                        TransactionType.EXPENSE to "Keluar",
                        TransactionType.AUTO_SPLIT to "Split"
                    ).forEach { (type, lbl) ->
                        FilterChip(
                            selected = selectedType == type,
                            onClick = {
                                selectedType = type
                                category = when (type) {
                                    TransactionType.INCOME -> "Gaji & Side"
                                    TransactionType.EXPENSE -> "Kebutuhan Pokok"
                                    TransactionType.AUTO_SPLIT -> "Tabungan Darurat"
                                }
                            },
                            label = { Text(lbl, style = MaterialTheme.typography.labelMedium) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; errorMsg = null },
                    label = { Text("Keterangan / Merchant") },
                    placeholder = { Text("Contoh: Gaji Bulanan, Kopi, Listrik") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("tx_title_input")
                )

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { input ->
                        amountText = input.filter { it.isDigit() }.take(13)
                        errorMsg = null
                    },
                    label = { Text("Nominal (Rp)") },
                    prefix = { Text("Rp ", fontWeight = FontWeight.Bold) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("tx_amount_input")
                )

                Text(
                    text = "Kategori",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    categories.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                Text(
                    text = "Rekening",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    accounts.forEach { acc ->
                        FilterChip(
                            selected = account == acc,
                            onClick = {
                                account = acc
                                paymentMethod = if (acc == "Tunai") "Tunai" else "$acc QRIS / Transfer"
                            },
                            label = { Text(acc, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amount = amountText.toLongOrNull() ?: 0L
                    if (title.isBlank()) {
                        errorMsg = "Isi keterangan transaksi terlebih dahulu"
                    } else if (amount <= 0L) {
                        errorMsg = "Nominal harus lebih besar dari Rp 0"
                    } else {
                        onConfirm(title, category, selectedType, amount, account, paymentMethod)
                    }
                },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("tx_confirm_button")
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}

@Composable
fun EditAllocationDialog(
    allocation: BudgetAllocationEntity,
    maxAllowedPercent: Int,
    baseAmount: Long,
    onDismiss: () -> Unit,
    onConfirm: (percentage: Int, targetAccount: String) -> Unit
) {
    var pctFloat by remember { mutableFloatStateOf(allocation.percentage.toFloat()) }
    var targetAcc by remember { mutableStateOf(allocation.targetAccount) }
    val previewAmount = (baseAmount * pctFloat.roundToInt()) / 100L

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        title = {
            Text(
                text = "Atur ${allocation.shortLabel}",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = allocation.name,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${pctFloat.roundToInt()}%",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = formatRupiah(previewAmount),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Slider(
                    value = pctFloat,
                    onValueChange = { pctFloat = it.coerceIn(0f, maxAllowedPercent.toFloat()) },
                    valueRange = 0f..100f,
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primaryContainer
                    )
                )
                Text(
                    text = "Maksimum sisa kuota alokasi: $maxAllowedPercent%",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = targetAcc,
                    onValueChange = { targetAcc = it },
                    label = { Text("Rekening / Kantong Tujuan") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(pctFloat.roundToInt(), targetAcc.ifBlank { allocation.targetAccount }) },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = Color.White
                )
            ) {
                Text("Terapkan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
fun EditSourceAccountDialog(
    bankLabel: String,
    holder: String,
    balance: Long,
    onDismiss: () -> Unit,
    onConfirm: (bankLabel: String, holder: String, balance: Long) -> Unit
) {
    var bank by remember { mutableStateOf(bankLabel) }
    var owner by remember { mutableStateOf(holder) }
    var balanceStr by remember { mutableStateOf(if (balance > 0L) balance.toString() else "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        title = { Text("Sumber Alokasi Utama", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = bank,
                    onValueChange = { bank = it },
                    label = { Text("Nama Bank / Rekening") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = owner,
                    onValueChange = { owner = it },
                    label = { Text("Atas Nama") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = balanceStr,
                    onValueChange = { balanceStr = it.filter { ch -> ch.isDigit() }.take(13) },
                    label = { Text("Saldo Gajian Masuk (Rp)") },
                    prefix = { Text("Rp ", fontWeight = FontWeight.Bold) },
                    placeholder = { Text("0") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(bank, owner, balanceStr.toLongOrNull() ?: 0L) },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = Color.White
                )
            ) {
                Text("Simpan")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

@Composable
fun EditTargetDialog(
    target: FinancialTargetEntity,
    onDismiss: () -> Unit,
    onConfirm: (name: String, collected: Long, goal: Long, est: String) -> Unit
) {
    var name by remember { mutableStateOf(target.name) }
    var collectedStr by remember { mutableStateOf(if (target.collectedAmount > 0L) target.collectedAmount.toString() else "") }
    var goalStr by remember { mutableStateOf(if (target.targetAmount > 0L) target.targetAmount.toString() else "") }
    var est by remember { mutableStateOf(target.estimatedCompletion) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        title = { Text("Atur Target Keuangan", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama Target") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = collectedStr,
                    onValueChange = { collectedStr = it.filter { ch -> ch.isDigit() }.take(13) },
                    label = { Text("Dana Terkumpul (Rp)") },
                    prefix = { Text("Rp ", fontWeight = FontWeight.Bold) },
                    placeholder = { Text("0") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = goalStr,
                    onValueChange = { goalStr = it.filter { ch -> ch.isDigit() }.take(13) },
                    label = { Text("Target Total (Rp)") },
                    prefix = { Text("Rp ", fontWeight = FontWeight.Bold) },
                    placeholder = { Text("0") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = est,
                    onValueChange = { est = it },
                    label = { Text("Estimasi Capaian") },
                    placeholder = { Text("Contoh: Desember 2027 (On Track)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(
                        name,
                        collectedStr.toLongOrNull() ?: 0L,
                        goalStr.toLongOrNull() ?: 0L,
                        est
                    )
                },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = Color.White
                )
            ) {
                Text("Simpan Target")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddInstallmentDialog(
    onDismiss: () -> Unit,
    onConfirm: (
        name: String,
        institution: String,
        monthlyAmount: Long,
        totalTenor: Int,
        paidTenor: Int,
        dueDay: Int,
        iconKey: String
    ) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var institution by remember { mutableStateOf("") }
    var monthlyStr by remember { mutableStateOf("") }
    var totalTenorStr by remember { mutableStateOf("12") }
    var paidTenorStr by remember { mutableStateOf("0") }
    var dueDayStr by remember { mutableStateOf("5") }
    var iconKey by remember { mutableStateOf("home") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        title = { Text("Tambah Cicilan Baru", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorMsg = null },
                    label = { Text("Nama Cicilan") },
                    placeholder = { Text("Contoh: KPR Rumah, Motor, Gadget") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("cicilan_name_input")
                )
                OutlinedTextField(
                    value = institution,
                    onValueChange = { institution = it },
                    label = { Text("Bank / Lembaga") },
                    placeholder = { Text("Contoh: Bank BTN, BRI, FIF") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = monthlyStr,
                    onValueChange = { monthlyStr = it.filter { ch -> ch.isDigit() }.take(13); errorMsg = null },
                    label = { Text("Nominal Angsuran / Bulan") },
                    prefix = { Text("Rp ", fontWeight = FontWeight.Bold) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("cicilan_amount_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = paidTenorStr,
                        onValueChange = { paidTenorStr = it.filter { ch -> ch.isDigit() }.take(3) },
                        label = { Text("Sudah Bayar") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = totalTenorStr,
                        onValueChange = { totalTenorStr = it.filter { ch -> ch.isDigit() }.take(3) },
                        label = { Text("Total Tenor") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = dueDayStr,
                    onValueChange = { dueDayStr = it.filter { ch -> ch.isDigit() }.take(2) },
                    label = { Text("Tanggal Jatuh Tempo (1-31)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Kategori Ikon", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("home" to "Properti", "vehicle" to "Kendaraan", "gadget" to "Gadget", "card" to "Kartu Kredit").forEach { (k, lbl) ->
                        FilterChip(
                            selected = iconKey == k,
                            onClick = { iconKey = k },
                            label = { Text(lbl, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                if (errorMsg != null) {
                    Text(errorMsg!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = monthlyStr.toLongOrNull() ?: 0L
                    if (name.isBlank()) {
                        errorMsg = "Nama cicilan wajib diisi"
                    } else if (amt <= 0L) {
                        errorMsg = "Nominal angsuran harus lebih dari Rp 0"
                    } else {
                        onConfirm(
                            name,
                            institution.ifBlank { "Bank / Leasing" },
                            amt,
                            (totalTenorStr.toIntOrNull() ?: 12).coerceAtLeast(1),
                            (paidTenorStr.toIntOrNull() ?: 0).coerceAtLeast(0),
                            (dueDayStr.toIntOrNull() ?: 5).coerceIn(1, 31),
                            iconKey
                        )
                    }
                },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("cicilan_confirm_button")
            ) {
                Text("Tambah")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

@Composable
fun ConfirmResetZeroDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        title = { Text("Nolkan Semua Angka?", style = MaterialTheme.typography.titleLarge) },
        text = {
            Text(
                text = "Semua transaksi, saldo gajian, persentase auto-split, cicilan, dan target akan dikembalikan ke Rp 0 / 0% agar Anda bisa mulai dari nol.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("confirm_reset_zero_button")
            ) {
                Text("Ya, Nolkan Semua")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
