package com.ex.minumair

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.core.widget.addTextChangedListener
import androidx.recyclerview.widget.LinearLayoutManager
import com.ex.minumair.data.UserProfile
import com.ex.minumair.data.WaterCalculator
import com.ex.minumair.data.WaterRepository
import com.ex.minumair.databinding.ActivityMainBinding
import com.ex.minumair.databinding.DialogHistoryBinding
import com.ex.minumair.databinding.DialogReminderSettingsBinding
import com.ex.minumair.databinding.DialogWaterCalculatorBinding
import com.ex.minumair.ui.HistoryAdapter
import com.ex.minumair.util.NotificationHelper
import com.ex.minumair.util.WaterReminderManager
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.startapp.sdk.adsbase.StartAppSDK
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var repository: WaterRepository
    private val indonesianLocale = Locale("id", "ID")
    private val numberFormat = NumberFormat.getNumberInstance(indonesianLocale)

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            WaterReminderManager.scheduleNextReminder(this)
            updateReminderInfoCard()
            Toast.makeText(this, "Pengingat minum air telah aktif (06:00 - 22:00)", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(
                this,
                "Izin notifikasi tidak diberikan. Pengingat minum air tidak dapat muncul.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Step 1: Edge-to-edge support (Prasyarat Requirement 5)
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        // Initialize Start.io SDK
        StartAppSDK.init(this, "204184376")

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        repository = WaterRepository(this)
        NotificationHelper.createNotificationChannel(this)

        setupWindowInsets()
        setupViews()
        checkNotificationPermission()
    }

    override fun onResume() {
        super.onResume()
        repository.checkAndRotateDay()
        refreshUi()
    }

    /**
     * Requirement 5: Layout jangan menutupi navigation bar dan status bar.
     * Menggunakan WindowInsetsCompat untuk memberi padding yang presisi.
     */
    private fun setupWindowInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.rootLayout) { _, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())

            // Beri padding atas pada header bar agar berada di bawah status bar
            binding.headerBar.updatePadding(top = systemBars.top)

            // Beri padding bawah pada kontainer scroll agar berada di atas navigation bar
            binding.mainContainer.updatePadding(bottom = systemBars.bottom)

            insets
        }
    }

    private fun setupViews() {
        // Tampilkan tanggal hari ini
        val displayDateFormat = SimpleDateFormat("EEEE, d MMMM yyyy", Locale("id", "ID"))
        binding.tvTodayDate.text = displayDateFormat.format(Date())

        // Tombol + Minum 1 Gelas (250 ml)
        binding.btnAddWater.setOnClickListener {
            repository.addWater(WaterRepository.DEFAULT_GLASS_ML)
            refreshUi()
            // Reschedule reminder setelah minum
            WaterReminderManager.scheduleNextReminder(this)
            Toast.makeText(this, "+250 ml (1 Gelas) berhasil dicatat! 💧", Toast.LENGTH_SHORT).show()
        }

        // Tombol - 250 ml (Undo)
        binding.btnRemoveWater.setOnClickListener {
            val current = repository.getTodayConsumedMl()
            if (current > 0) {
                repository.removeWater(WaterRepository.DEFAULT_GLASS_ML)
                refreshUi()
                Toast.makeText(this, "250 ml berhasil dikurangi", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Belum ada air yang diminum hari ini", Toast.LENGTH_SHORT).show()
            }
        }

        // Tombol Reset Hari Ini
        binding.btnResetToday.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Reset Hari Ini?")
                .setMessage("Apakah kamu yakin ingin mereset catatan minum hari ini ke 0 ml?")
                .setPositiveButton("Reset") { _, _ ->
                    repository.resetToday()
                    refreshUi()
                    Toast.makeText(this, "Catatan hari ini telah direset", Toast.LENGTH_SHORT).show()
                }
                .setNegativeButton("Batal", null)
                .show()
        }

        // Action Toolbar
        binding.btnCalculator.setOnClickListener { showCalculatorBottomSheet() }
        binding.btnReminderSettings.setOnClickListener { showReminderSettingsBottomSheet() }
        binding.btnHistory.setOnClickListener { showHistoryBottomSheet() }

        refreshUi()
    }

    private fun refreshUi() {
        val todayConsumed = repository.getTodayConsumedMl()
        val target = repository.getTargetMl()

        val progressFraction = if (target > 0) todayConsumed.toFloat() / target.toFloat() else 0f

        // 1. Perbarui gambar progress visual minum air (Requirement 4)
        binding.waterGlassView.setProgress(progressFraction)

        // 2. Perbarui teks jumlah ml dan gelas (Requirement 3)
        val formattedConsumed = numberFormat.format(todayConsumed)
        val formattedTarget = numberFormat.format(target)
        binding.tvIntakeAmount.text = "$formattedConsumed / $formattedTarget ml"

        val glasses = todayConsumed / WaterRepository.DEFAULT_GLASS_ML
        val targetGlasses = target / WaterRepository.DEFAULT_GLASS_ML
        binding.tvGlassCount.text = "$glasses dari $targetGlasses Gelas Standar (@ 250 ml)"

        // 3. Kalimat motivasi
        binding.tvMotivation.text = when {
            todayConsumed == 0 -> "Ayo mulai hari dengan segelas air! 💧"
            progressFraction < 0.5f -> "Bagus! Terus jaga hidrasi tubuhmu sepanjang hari."
            progressFraction < 1.0f -> "Hebat! Sedikit lagi mencapai target harianmu."
            else -> "Luar biasa! Target hidrasi harian tercapai! 🎉"
        }

        // 4. Riwayat log hari ini
        val logs = repository.getTodayLogs()
        if (logs.isEmpty()) {
            binding.tvTodayLogSummary.text = "Belum ada aktivitas minum hari ini. Tekan tombol di atas setelah minum!"
        } else {
            val summaryText = logs.take(6).joinToString(" • ") { "${it.timeFormatted} (+${it.amountMl}ml)" }
            binding.tvTodayLogSummary.text = if (logs.size > 6) "$summaryText • dan ${logs.size - 6} lainnya" else summaryText
        }

        updateReminderInfoCard()
    }

    private fun updateReminderInfoCard() {
        val enabled = repository.isReminderEnabled()
        val interval = repository.getReminderIntervalMinutes()
        if (enabled) {
            val intervalHour = interval / 60f
            val intervalText = if (interval % 60 == 0) "${interval / 60} jam" else "$intervalHour jam"
            binding.tvReminderStatus.text = "Pengingat aktif setiap $intervalText (06:00 - 22:00)"
        } else {
            binding.tvReminderStatus.text = "Pengingat minum air sedang dimatikan"
        }
    }

    private fun checkNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                WaterReminderManager.scheduleNextReminder(this)
            }
        } else {
            WaterReminderManager.scheduleNextReminder(this)
        }
    }

    // --- Dialog Bottom Sheet: Kalkulator Kebutuhan Air (Requirement 1) ---

    private fun showCalculatorBottomSheet() {
        val dialog = BottomSheetDialog(this)
        val dialogBinding = DialogWaterCalculatorBinding.inflate(layoutInflater)
        dialog.setContentView(dialogBinding.root)

        val profile = repository.getUserProfile()
        dialogBinding.etAge.setText(profile.age.toString())
        dialogBinding.etWeight.setText(if (profile.weightKg > 0) profile.weightKg.toString() else "")
        dialogBinding.etHeight.setText(if (profile.heightCm > 0) profile.heightCm.toString() else "")

        fun updateCalculationPreview() {
            val age = dialogBinding.etAge.text.toString().toIntOrNull() ?: 25
            val weight = dialogBinding.etWeight.text.toString().toFloatOrNull() ?: 60f
            val height = dialogBinding.etHeight.text.toString().toFloatOrNull() ?: 165f

            val calculatedMl = WaterCalculator.calculateDailyTargetMl(age, weight, height)
            val calculatedGlasses = WaterCalculator.mlToGlasses(calculatedMl)

            dialogBinding.tvCalculatedTarget.text = "${numberFormat.format(calculatedMl)} ml / hari"
            dialogBinding.tvCalculatedGlasses.text = "Setara $calculatedGlasses Gelas Standar (@ 250 ml)"
        }

        updateCalculationPreview()

        dialogBinding.etAge.addTextChangedListener { updateCalculationPreview() }
        dialogBinding.etWeight.addTextChangedListener { updateCalculationPreview() }
        dialogBinding.etHeight.addTextChangedListener { updateCalculationPreview() }

        dialogBinding.btnSaveTarget.setOnClickListener {
            val age = dialogBinding.etAge.text.toString().toIntOrNull() ?: 25
            val weight = dialogBinding.etWeight.text.toString().toFloatOrNull() ?: 60f
            val height = dialogBinding.etHeight.text.toString().toFloatOrNull() ?: 165f

            val calculatedTarget = WaterCalculator.calculateDailyTargetMl(age, weight, height)
            val newProfile = UserProfile(age, weight, height, calculatedTarget)

            repository.saveUserProfile(newProfile)
            refreshUi()
            dialog.dismiss()

            Toast.makeText(
                this,
                "Target air berhasil diatur: ${numberFormat.format(calculatedTarget)} ml/hari",
                Toast.LENGTH_SHORT
            ).show()
        }

        dialog.show()
    }

    // --- Dialog Bottom Sheet: Pengaturan Pengingat (Requirement 2) ---

    private fun showReminderSettingsBottomSheet() {
        val dialog = BottomSheetDialog(this)
        val dialogBinding = DialogReminderSettingsBinding.inflate(layoutInflater)
        dialog.setContentView(dialogBinding.root)

        val isEnabled = repository.isReminderEnabled()
        val currentInterval = repository.getReminderIntervalMinutes()

        dialogBinding.switchReminder.isChecked = isEnabled

        when (currentInterval) {
            60 -> dialogBinding.rbInterval60.isChecked = true
            90 -> dialogBinding.rbInterval90.isChecked = true
            120 -> dialogBinding.rbInterval120.isChecked = true
            180 -> dialogBinding.rbInterval180.isChecked = true
            else -> dialogBinding.rbInterval90.isChecked = true
        }

        dialogBinding.btnSaveReminder.setOnClickListener {
            val enabled = dialogBinding.switchReminder.isChecked
            val interval = when {
                dialogBinding.rbInterval60.isChecked -> 60
                dialogBinding.rbInterval90.isChecked -> 90
                dialogBinding.rbInterval120.isChecked -> 120
                dialogBinding.rbInterval180.isChecked -> 180
                else -> 90
            }

            repository.setReminderEnabled(enabled)
            repository.setReminderIntervalMinutes(interval)

            if (enabled) {
                checkNotificationPermission()
                WaterReminderManager.scheduleNextReminder(this)
            } else {
                WaterReminderManager.cancelReminder(this)
            }

            updateReminderInfoCard()
            dialog.dismiss()

            val statusText = if (enabled) "Pengingat diaktifkan (06:00 - 22:00)" else "Pengingat dinonaktifkan"
            Toast.makeText(this, statusText, Toast.LENGTH_SHORT).show()
        }

        dialog.show()
    }

    // --- Dialog Bottom Sheet: Histori Harian (Requirement 6) ---

    private fun showHistoryBottomSheet() {
        val dialog = BottomSheetDialog(this)
        val dialogBinding = DialogHistoryBinding.inflate(layoutInflater)
        dialog.setContentView(dialogBinding.root)

        val historyList = repository.getHistory()

        if (historyList.isEmpty()) {
            dialogBinding.layoutEmptyHistory.visibility = android.view.View.VISIBLE
            dialogBinding.rvHistory.visibility = android.view.View.GONE
        } else {
            dialogBinding.layoutEmptyHistory.visibility = android.view.View.GONE
            dialogBinding.rvHistory.visibility = android.view.View.VISIBLE
            dialogBinding.rvHistory.layoutManager = LinearLayoutManager(this)
            dialogBinding.rvHistory.adapter = HistoryAdapter(historyList)
        }

        dialog.show()
    }
}
