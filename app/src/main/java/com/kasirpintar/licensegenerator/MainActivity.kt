package com.kasirpintar.licensegenerator

import android.app.Activity
import android.content.ClipData
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Base64
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import org.json.JSONArray
import org.json.JSONObject
import java.security.Signature
import java.security.KeyFactory
import java.security.spec.PKCS8EncodedKeySpec
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class MainActivity : AppCompatActivity() {
    private val keyFile = "owner_license_private.pem"
    private lateinit var status: TextView
    private lateinit var deviceInput: EditText
    private lateinit var customerInput: EditText
    private lateinit var output: TextView
    private lateinit var history: TextView

    private val importKey = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) importPrivateKey(uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildUi()
        refreshStatus()
        refreshHistory()
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(24), dp(20), dp(24))
            setBackgroundColor(0xFFF4F7FB.toInt())
        }
        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        val header = TextView(this).apply {
            text = "KASIR PINTAR\nLICENSE GENERATOR"
            textSize = 23f; setTextColor(0xFF10365F.toInt()); gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(8)); setTypeface(null, android.graphics.Typeface.BOLD)
        }
        content.addView(header)
        content.addView(label("Generator lisensi Lifetime • 1 perangkat"))

        status = label("")
        status.setPadding(dp(14), dp(14), dp(14), dp(14))
        status.setBackgroundColor(0xFFE4EDF8.toInt())
        content.addView(status, margin())
        val importBtn = button("IMPOR KUNCI PRIVATE (.PEM)")
        importBtn.setOnClickListener { importKey.launch(arrayOf("*/*")) }
        content.addView(importBtn, margin())

        content.addView(label("ID perangkat pelanggan"))
        deviceInput = edit("Contoh: A1B2-C3D4-E5F6-7890")
        content.addView(deviceInput, margin())
        content.addView(label("Nama pelanggan / toko (opsional)"))
        customerInput = edit("Nama toko")
        content.addView(customerInput, margin())

        val generate = button("GENERATE KODE AKTIVASI")
        generate.setOnClickListener { generateLicense() }
        content.addView(generate, margin())

        content.addView(label("Kode aktivasi yang dihasilkan"))
        output = TextView(this).apply {
            text = "Kode akan muncul di sini."
            textSize = 13f; setTextColor(0xFF17324F.toInt())
            setPadding(dp(14), dp(14), dp(14), dp(14))
            setBackgroundColor(0xFFFFFFFF.toInt())
        }
        content.addView(output, margin())

        val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val copy = button("SALIN")
        copy.setOnClickListener {
            val value = output.text.toString()
            if (value.startsWith("Kode akan")) toast("Belum ada kode")
            else {
                val cb = getSystemService(CLIPBOARD_SERVICE) as android.content.ClipboardManager
                cb.setPrimaryClip(ClipData.newPlainText("Kode aktivasi", value))
                toast("Kode disalin")
            }
        }
        val share = button("BAGIKAN")
        share.setOnClickListener {
            val value = output.text.toString()
            if (value.startsWith("Kode akan")) toast("Belum ada kode")
            else startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"; putExtra(Intent.EXTRA_TEXT, "Kode aktivasi Kasir Pintar:\n$value")
            }, "Kirim kode aktivasi"))
        }
        actions.addView(copy, LinearLayout.LayoutParams(0, dp(50), 1f).apply { marginEnd = dp(6) })
        actions.addView(share, LinearLayout.LayoutParams(0, dp(50), 1f).apply { marginStart = dp(6) })
        content.addView(actions, margin())

        content.addView(label("Riwayat lisensi dibuat"))
        history = TextView(this).apply {
            textSize = 12f; setTextColor(0xFF334B63.toInt())
            setPadding(dp(12), dp(12), dp(12), dp(12))
            setBackgroundColor(0xFFFFFFFF.toInt())
        }
        content.addView(history, margin())
        val note = label("Keamanan: jangan bagikan APK Generator atau file private key. Simpan cadangan file PEM di tempat aman. Generator bekerja offline.")
        note.setTextColor(0xFF9A4D00.toInt())
        content.addView(note, margin())
        setContentView(root)
    }

    private fun importPrivateKey(uri: Uri) {
        try {
            val bytes = contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: throw IllegalStateException("File tidak dapat dibaca")
            val pem = String(bytes, Charsets.US_ASCII)
            val body = pem.replace("-----BEGIN PRIVATE KEY-----", "")
                .replace("-----END PRIVATE KEY-----", "")
                .replace("\\s".toRegex(), "")
            val der = Base64.decode(body, Base64.DEFAULT)
            // Parse now to reject wrong/corrupt PEM before saving it.
            KeyFactory.getInstance("RSA").generatePrivate(PKCS8EncodedKeySpec(der))
            openFileOutput(keyFile, MODE_PRIVATE).use { it.write(bytes) }
            refreshStatus()
            toast("Kunci privat berhasil diimpor dan disimpan di penyimpanan privat aplikasi.")
        } catch (e: Exception) {
            toast("Gagal mengimpor PEM: ${e.message ?: "format tidak valid"}")
        }
    }

    private fun refreshStatus() {
        val exists = getFileStreamPath(keyFile).exists()
        status.text = if (exists) "STATUS: KUNCI PEM SIAP DIGUNAKAN" else
            "STATUS: KUNCI BELUM DIIMPOR\nPilih file KasirPintar-license-private.pem terlebih dahulu."
        status.setTextColor(if (exists) 0xFF176B3A.toInt() else 0xFF8A4B00.toInt())
    }

    private fun generateLicense() {
        try {
            val device = deviceInput.text.toString().trim().uppercase(Locale.ROOT)
                .replace("\\s".toRegex(), "")
            if (device.isBlank()) { toast("Masukkan ID perangkat pelanggan"); return }
            val customer = customerInput.text.toString().trim().ifBlank { "-" }
            val pem = openFileInput(keyFile).use { String(it.readBytes(), Charsets.US_ASCII) }
            val body = pem.replace("-----BEGIN PRIVATE KEY-----", "")
                .replace("-----END PRIVATE KEY-----", "")
                .replace("\\s".toRegex(), "")
            val privateKey = KeyFactory.getInstance("RSA")
                .generatePrivate(PKCS8EncodedKeySpec(Base64.decode(body, Base64.DEFAULT)))
            val payload = "$device|LIFETIME|${UUID.randomUUID().toString().replace("-", "")}"
                .toByteArray(Charsets.UTF_8)
            val signer = Signature.getInstance("SHA256withRSA")
            signer.initSign(privateKey)
            signer.update(payload)
            val signature = signer.sign()
            val code = base64Url(payload) + "." + base64Url(signature)
            output.text = code
            saveHistory(customer, device, code)
            refreshHistory()
            toast("Lisensi berhasil dibuat")
        } catch (_: java.io.FileNotFoundException) {
            toast("Impor file private key PEM terlebih dahulu")
        } catch (e: Exception) {
            toast("Gagal membuat lisensi: ${e.message ?: "periksa file PEM"}")
        }
    }

    private fun base64Url(bytes: ByteArray): String =
        Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)

    private fun saveHistory(customer: String, device: String, code: String) {
        val prefs = getSharedPreferences("license_history", MODE_PRIVATE)
        val arr = try { JSONArray(prefs.getString("items", "[]")) } catch (_: Exception) { JSONArray() }
        val item = JSONObject().put("customer", customer).put("device", device)
            .put("code", code).put("date", SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date()))
        arr.put(item)
        prefs.edit().putString("items", arr.toString()).apply()
    }

    private fun refreshHistory() {
        if (!::history.isInitialized) return
        val arr = try { JSONArray(getSharedPreferences("license_history", MODE_PRIVATE).getString("items", "[]")) }
            catch (_: Exception) { JSONArray() }
        if (arr.length() == 0) { history.text = "Belum ada lisensi dibuat."; return }
        val lines = mutableListOf<String>()
        for (i in arr.length() - 1 downTo maxOf(0, arr.length() - 20)) {
            val x = arr.getJSONObject(i)
            lines += "${x.optString("date")} • ${x.optString("customer")}\n${x.optString("device")}\n${x.optString("code")}\n"
        }
        history.text = lines.joinToString("\n──────────────\n")
    }

    private fun label(value: String) = TextView(this).apply {
        text = value; textSize = 14f; setTextColor(0xFF243B53.toInt())
        setPadding(0, dp(8), 0, dp(6))
    }
    private fun edit(hintText: String) = EditText(this).apply {
        hint = hintText; textSize = 14f; isSingleLine = true
        setPadding(dp(12), 0, dp(12), 0)
        setBackgroundColor(0xFFFFFFFF.toInt())
    }
    private fun button(value: String) = Button(this).apply {
        text = value; isAllCaps = false
        setTextColor(0xFFFFFFFF.toInt())
        backgroundTintList = android.content.res.ColorStateList.valueOf(0xFF1456A0.toInt())
        minHeight = dp(48)
    }
    private fun margin() = LinearLayout.LayoutParams(-1, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
        bottomMargin = dp(8); topMargin = dp(3)
    }
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_LONG).show()
}
