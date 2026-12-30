package com.pulsarnav.app.ui

import android.app.DatePickerDialog
import android.content.ClipData
import android.content.ContentValues
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.pdf.PdfRenderer
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.view.LayoutInflater
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.pulsarnav.app.R
import com.pulsarnav.app.data.AppSettings
import com.pulsarnav.app.databinding.BottomSheetDigitalGloveboxBinding
import com.pulsarnav.app.maintenance.GloveboxDocumentStatus
import com.pulsarnav.app.maintenance.GloveboxExpiryEvaluator
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class GloveboxSheetController(
    private val activity: android.app.Activity,
    private val appSettings: AppSettings,
    private val themeProvider: () -> CockpitTheme,
    private val createThemedEditText: (String?, String?, Int?) -> EditText,
    private val launchDocumentPicker: (docType: String) -> Unit,
    private val onDocumentsChanged: () -> Unit,
    private val onBikeInfoChanged: () -> Unit,
    private val onRecordSyncTime: () -> Unit,
    private val onHaptic: () -> Unit,
    private val onFeedback: (String, Boolean) -> Unit
) {

    private var activeSheet: BottomSheetDialog? = null
    private var activeBinding: BottomSheetDigitalGloveboxBinding? = null

    fun show() {
        val sheet = BottomSheetDialog(activity, R.style.ObsidianBottomSheetDialog)
        val sheetBinding = BottomSheetDigitalGloveboxBinding.inflate(LayoutInflater.from(activity))
        sheet.setContentView(sheetBinding.root)

        activeSheet = sheet
        activeBinding = sheetBinding
        sheet.setOnDismissListener {
            activeSheet = null
            activeBinding = null
        }

        bindData(sheetBinding, sheet)
        sheet.show()
    }

    private fun bindData(
        sheetBinding: BottomSheetDigitalGloveboxBinding,
        sheet: BottomSheetDialog
    ) {
        val theme = themeProvider()

        // --- RC Document ---
        val rcNumber = appSettings.docRcNumber.ifBlank { activity.getString(R.string.glovebox_not_set) }
        val hasRcFile = appSettings.docRcPath.isNotBlank() && File(appSettings.docRcPath).exists()
        val rcFileName = if (hasRcFile) File(appSettings.docRcPath).name else activity.getString(R.string.glovebox_no_doc_attached)
        val rcTitle = activity.getString(R.string.glovebox_rc_title)

        sheetBinding.tvRcNumber.text = rcNumber
        sheetBinding.tvRcFileName.text = rcFileName
        sheetBinding.badgeRcStatus.apply {
            if (hasRcFile) {
                text = activity.getString(R.string.glovebox_badge_attached)
                setTextColor(ContextCompat.getColor(activity, R.color.status_connected))
                backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(activity, R.color.status_connected_subtle))
            } else {
                text = activity.getString(R.string.glovebox_badge_no_file)
                setTextColor(ContextCompat.getColor(activity, R.color.text_tertiary))
                backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(activity, R.color.surface_elevated))
            }
        }
        sheetBinding.btnViewRc.apply {
            isEnabled = hasRcFile
            alpha = if (hasRcFile) 1.0f else 0.4f
            setOnClickListener {
                if (hasRcFile) {
                    onHaptic()
                    viewDocument(appSettings.docRcPath, rcTitle)
                }
            }
        }
        sheetBinding.btnUploadRc.setOnClickListener {
            onHaptic()
            launchDocumentPicker("rc")
        }
        sheetBinding.btnEditRc.setOnClickListener {
            onHaptic()
            showEditDocumentDetailsDialog("rc", rcTitle, appSettings.docRcNumber, null)
        }

        // --- Insurance Document ---
        val insPolicy = appSettings.docInsurancePolicy.ifBlank { activity.getString(R.string.glovebox_not_set) }
        val insExpiry = appSettings.docInsuranceExpiry.ifBlank { activity.getString(R.string.glovebox_expiry_not_set) }
        val hasInsFile = appSettings.docInsurancePath.isNotBlank() && File(appSettings.docInsurancePath).exists()
        val insTitle = activity.getString(R.string.glovebox_insurance_title)

        sheetBinding.tvInsurancePolicy.text = insPolicy
        sheetBinding.tvInsuranceExpiry.text = insExpiry
        applyStatusBadge(
            badge = sheetBinding.badgeInsuranceStatus,
            hasFile = hasInsFile,
            rawExpiry = appSettings.docInsuranceExpiry,
            validLabel = activity.getString(R.string.glovebox_badge_active)
        )
        sheetBinding.btnViewInsurance.apply {
            isEnabled = hasInsFile
            alpha = if (hasInsFile) 1.0f else 0.4f
            setOnClickListener {
                if (hasInsFile) {
                    onHaptic()
                    viewDocument(appSettings.docInsurancePath, insTitle)
                }
            }
        }
        sheetBinding.btnUploadInsurance.setOnClickListener {
            onHaptic()
            launchDocumentPicker("insurance")
        }
        sheetBinding.btnEditInsurance.setOnClickListener {
            onHaptic()
            showEditDocumentDetailsDialog("insurance", insTitle, appSettings.docInsurancePolicy, appSettings.docInsuranceExpiry)
        }

        // --- PUC Document ---
        val pucCert = appSettings.docPucCert.ifBlank { activity.getString(R.string.glovebox_not_set) }
        val pucExpiry = appSettings.docPucExpiry.ifBlank { activity.getString(R.string.glovebox_expiry_not_set) }
        val hasPucFile = appSettings.docPucPath.isNotBlank() && File(appSettings.docPucPath).exists()
        val pucTitle = activity.getString(R.string.glovebox_puc_title)

        sheetBinding.tvPucNumber.text = pucCert
        sheetBinding.tvPucExpiry.text = pucExpiry
        applyStatusBadge(
            badge = sheetBinding.badgePucStatus,
            hasFile = hasPucFile,
            rawExpiry = appSettings.docPucExpiry,
            validLabel = activity.getString(R.string.glovebox_badge_valid)
        )
        sheetBinding.btnViewPuc.apply {
            isEnabled = hasPucFile
            alpha = if (hasPucFile) 1.0f else 0.4f
            setOnClickListener {
                if (hasPucFile) {
                    onHaptic()
                    viewDocument(appSettings.docPucPath, pucTitle)
                }
            }
        }
        sheetBinding.btnUploadPuc.setOnClickListener {
            onHaptic()
            launchDocumentPicker("puc")
        }
        sheetBinding.btnEditPuc.setOnClickListener {
            onHaptic()
            showEditDocumentDetailsDialog("puc", pucTitle, appSettings.docPucCert, appSettings.docPucExpiry)
        }

        listOf(
            sheetBinding.cardGloveboxRc,
            sheetBinding.cardGloveboxInsurance,
            sheetBinding.cardGloveboxPuc
        ).forEach { card ->
            card.setCardBackgroundColor(theme.cardColor)
            card.strokeColor = theme.cardBorderColor
        }
        listOf(
            sheetBinding.btnViewRc,
            sheetBinding.btnViewInsurance,
            sheetBinding.btnViewPuc
        ).forEach { btn ->
            btn.setTextColor(theme.accentColor)
            btn.iconTint = ColorStateList.valueOf(theme.accentColor)
            btn.strokeColor = ColorStateList.valueOf(theme.borderColor)
        }
        listOf(
            sheetBinding.btnUploadRc,
            sheetBinding.btnUploadInsurance,
            sheetBinding.btnUploadPuc,
            sheetBinding.btnEditRc,
            sheetBinding.btnEditInsurance,
            sheetBinding.btnEditPuc
        ).forEach { btn ->
            btn.strokeColor = ColorStateList.valueOf(theme.cardBorderColor)
        }
        sheetBinding.btnGloveboxClose.apply {
            backgroundTintList = ColorStateList.valueOf(theme.primaryColor)
            setTextColor(theme.onPrimaryColor)
            setOnClickListener { sheet.dismiss() }
        }
    }

    private fun showEditDocumentDetailsDialog(
        docType: String,
        title: String,
        currentNum: String,
        currentExpiry: String?
    ) {
        val theme = themeProvider()
        val layout = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 20, 48, 10)
        }

        val tvNumLabel = TextView(activity).apply {
            text = if (docType == "insurance") {
                activity.getString(R.string.glovebox_label_policy_input)
            } else {
                activity.getString(R.string.glovebox_label_doc_input)
            }
            setTextColor(theme.textPrimaryColor)
            textSize = 13f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        }
        layout.addView(tvNumLabel)

        val etNum = createThemedEditText(null, currentNum.ifBlank { numberOrPolicy(docType) }, null)
        layout.addView(etNum)

        val etExpiry = if (expiryRequired(docType)) {
            val tvExpLabel = TextView(activity).apply {
                text = "\n${activity.getString(R.string.glovebox_label_expiry_input)}"
                setTextColor(theme.textPrimaryColor)
                textSize = 13f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
            }
            layout.addView(tvExpLabel)

            val et = createThemedEditText("e.g. 15 Nov 2027", currentExpiry ?: "", null)
            layout.addView(et)

            val btnPickExpiry = MaterialButton(activity, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
                text = activity.getString(R.string.glovebox_pick_calendar)
                textSize = 12f
                setTextColor(theme.accentColor)
                strokeColor = ColorStateList.valueOf(theme.borderColor)
                setOnClickListener {
                    onHaptic()
                    val cal = Calendar.getInstance()
                    GloveboxExpiryEvaluator.parseExpiryDate(et.text.toString())?.let { existingDate ->
                        cal.set(existingDate.year, existingDate.monthValue - 1, existingDate.dayOfMonth)
                    }
                    DatePickerDialog(
                        activity,
                        { _, y, m, d ->
                            cal.set(y, m, d)
                            et.setText(SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH).format(cal.time))
                        },
                        cal.get(Calendar.YEAR),
                        cal.get(Calendar.MONTH),
                        cal.get(Calendar.DAY_OF_MONTH)
                    ).show()
                }
            }
            layout.addView(btnPickExpiry)
            et
        } else null

        MaterialAlertDialogBuilder(activity)
            .setTitle(activity.getString(R.string.glovebox_edit_title_fmt, title))
            .setView(layout)
            .setPositiveButton(activity.getString(R.string.action_save)) { _, _ ->
                val newNum = etNum.text.toString().trim()
                val newExp = etExpiry?.text?.toString()?.trim()

                when (docType) {
                    "rc" -> {
                        if (newNum.isNotBlank()) {
                            appSettings.docRcNumber = newNum
                            appSettings.bikeRegNumber = newNum
                        }
                    }
                    "insurance" -> {
                        if (newNum.isNotBlank()) appSettings.docInsurancePolicy = newNum
                        if (newExp != null) appSettings.docInsuranceExpiry = newExp
                    }
                    "puc" -> {
                        if (newNum.isNotBlank()) appSettings.docPucCert = newNum
                        if (newExp != null) appSettings.docPucExpiry = newExp
                    }
                }

                onDocumentsChanged()
                onBikeInfoChanged()
                onRecordSyncTime()
                activeBinding?.let { b -> activeSheet?.let { s -> bindData(b, s) } }
                onFeedback(activity.getString(R.string.glovebox_doc_updated_fmt, title), false)
            }
            .setNegativeButton(activity.getString(R.string.action_cancel), null)
            .show()
    }

    private fun applyStatusBadge(
        badge: TextView,
        hasFile: Boolean,
        rawExpiry: String?,
        validLabel: String
    ) {
        val status = GloveboxExpiryEvaluator.evaluate(hasFile, rawExpiry)
        val (label, textColorRes, bgColorRes) = when (status) {
            GloveboxDocumentStatus.VALID ->
                Triple(validLabel, R.color.status_connected, R.color.status_connected_subtle)
            GloveboxDocumentStatus.EXPIRING_SOON ->
                Triple(activity.getString(R.string.glovebox_badge_expiring), R.color.status_scanning, R.color.status_scanning_subtle)
            GloveboxDocumentStatus.EXPIRED ->
                Triple(activity.getString(R.string.glovebox_badge_expired), R.color.status_disconnected, R.color.status_disconnected_subtle)
            GloveboxDocumentStatus.ATTACHED_NO_EXPIRY ->
                Triple(activity.getString(R.string.glovebox_badge_attached), R.color.text_secondary, R.color.surface_elevated)
            GloveboxDocumentStatus.NO_FILE ->
                Triple(activity.getString(R.string.glovebox_badge_no_file), R.color.text_tertiary, R.color.surface_elevated)
        }
        badge.text = label
        badge.setTextColor(ContextCompat.getColor(activity, textColorRes))
        badge.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(activity, bgColorRes))
    }

    private fun numberOrPolicy(docType: String): String = when (docType) {
        "rc" -> appSettings.docRcNumber
        "insurance" -> appSettings.docInsurancePolicy
        else -> appSettings.docPucCert
    }

    private fun expiryRequired(docType: String): Boolean =
        docType == "insurance" || docType == "puc"

    fun saveUploadedDocument(uri: Uri, docType: String?) {
        if (docType == null) return
        var tempFile: File? = null
        var finalFile: File? = null
        try {
            val docsDir = File(activity.filesDir, "documents").apply { mkdirs() }
            val stagingFile = File(docsDir, "${docType}_${System.currentTimeMillis()}.tmp")
            tempFile = stagingFile

            val input = activity.contentResolver.openInputStream(uri)
                ?: throw java.io.IOException("Unable to read selected document")
            input.use { stream ->
                stagingFile.outputStream().use { output ->
                    stream.copyTo(output)
                    output.flush()
                }
            }

            if (!stagingFile.exists() || stagingFile.length() <= 0L) {
                throw java.io.IOException("Selected document is empty")
            }

            val header = ByteArray(32)
            val headerRead = stagingFile.inputStream().use { it.read(header) }.coerceAtLeast(0)
            val displayName = resolveDisplayName(uri)
            val resolverMime = activity.contentResolver.getType(uri)
            val detected = DocumentFormatDetector.detectFromBytesAndHints(
                headerBytes = header.copyOf(headerRead),
                displayName = displayName,
                mimeType = resolverMime
            )

            val targetFile = File(docsDir, "${docType}_${System.currentTimeMillis()}.${detected.extension}")
            finalFile = targetFile
            if (!stagingFile.renameTo(targetFile)) {
                stagingFile.copyTo(targetFile, overwrite = true)
                stagingFile.delete()
            }
            tempFile = null

            val oldPath = when (docType) {
                "rc" -> appSettings.docRcPath.also { appSettings.docRcPath = targetFile.absolutePath }
                "insurance" -> appSettings.docInsurancePath.also { appSettings.docInsurancePath = targetFile.absolutePath }
                "puc" -> appSettings.docPucPath.also { appSettings.docPucPath = targetFile.absolutePath }
                else -> null
            }

            if (!oldPath.isNullOrBlank() && oldPath != targetFile.absolutePath) {
                File(oldPath).takeIf { it.exists() }?.delete()
            }

            onRecordSyncTime()
            onDocumentsChanged()
            activeBinding?.let { b -> activeSheet?.let { s -> bindData(b, s) } }
            onHaptic()
            onFeedback(activity.getString(R.string.glovebox_doc_uploaded_fmt, detected.extension.uppercase(Locale.US)), false)
        } catch (e: Exception) {
            tempFile?.takeIf { it.exists() }?.delete()
            finalFile?.takeIf { it.exists() }?.delete()
            onFeedback("Failed to upload document: ${e.message}", true)
        }
    }

    private fun resolveDisplayName(uri: Uri): String? {
        return try {
            activity.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) cursor.getString(idx) else null
                    } else null
                }
        } catch (_: Exception) {
            null
        } ?: uri.lastPathSegment
    }

    private fun viewDocument(path: String, title: String) {
        val file = File(path)
        if (!file.exists() || file.length() <= 0L) {
            onFeedback(activity.getString(R.string.glovebox_doc_not_found), true)
            return
        }

        val detected = DocumentFormatDetector.detectFileFormat(file)
        val openedInApp = if (detected.extension == "pdf") {
            showInAppPdfViewer(file, title)
        } else {
            showInAppImageViewer(file, title)
        }
        if (openedInApp) return
        openInExternalViewer(file, title, detected.mimeType)
    }

    private fun showInAppPdfViewer(file: File, title: String): Boolean {
        val bitmaps = mutableListOf<Bitmap>()
        return try {
            val totalPages: Int
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    totalPages = renderer.pageCount
                    if (totalPages <= 0) return false
                    // Render at native screen width (<= 1080px) for fast GPU upload & 60/120fps scrolling
                    val targetWidth = activity.resources.displayMetrics.widthPixels.coerceIn(720, 1080)
                    val maxPagesToRender = minOf(totalPages, 12)
                    for (i in 0 until maxPagesToRender) {
                        renderer.openPage(i).use { page ->
                            val scale = targetWidth.toFloat() / page.width.coerceAtLeast(1)
                            val bmpW = (page.width * scale).toInt().coerceAtLeast(1)
                            val bmpH = (page.height * scale).toInt().coerceAtLeast(1)
                            val bitmap = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
                            bitmap.eraseColor(Color.WHITE)
                            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            bitmaps.add(bitmap)
                        }
                    }
                }
            }
            showZoomableViewerDialog(title, bitmaps, totalPages)
        } catch (_: Exception) {
            bitmaps.forEach { if (!it.isRecycled) it.recycle() }
            false
        }
    }

    private fun showInAppImageViewer(file: File, title: String): Boolean {
        var decoded: Bitmap? = null
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return false

            var sampleSize = 1
            val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
            while (maxDim / sampleSize > 1440) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val rawBitmap = BitmapFactory.decodeFile(file.absolutePath, decodeOpts) ?: return false
            decoded = rawBitmap

            val rotationDegrees = try {
                when (ExifInterface(file.absolutePath).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } catch (_: Exception) {
                0f
            }

            val finalBitmap = if (rotationDegrees != 0f) {
                val matrix = Matrix().apply { postRotate(rotationDegrees) }
                Bitmap.createBitmap(
                    rawBitmap,
                    0,
                    0,
                    rawBitmap.width,
                    rawBitmap.height,
                    matrix,
                    true
                ).also {
                    if (it !== rawBitmap && !rawBitmap.isRecycled) rawBitmap.recycle()
                }
            } else {
                rawBitmap
            }
            decoded = finalBitmap
            showZoomableViewerDialog(title, listOf(finalBitmap), totalPages = 1)
        } catch (_: Exception) {
            decoded?.let { if (!it.isRecycled) it.recycle() }
            false
        }
    }

    private fun showZoomableViewerDialog(
        title: String,
        bitmaps: List<Bitmap>,
        totalPages: Int
    ): Boolean {
        return try {
            val theme = themeProvider()
            val density = activity.resources.displayMetrics.density
            val dp = { v: Int -> (v * density).toInt() }

            val tvZoomPill = TextView(activity).apply {
                text = "1.0x"
                textSize = 11f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                setTextColor(theme.textSecondaryColor)
                setPadding(dp(10), dp(4), dp(10), dp(4))
                background = android.graphics.drawable.GradientDrawable().apply {
                    cornerRadius = dp(12).toFloat()
                    setColor(theme.subtleColor)
                }
            }

            val zoomContainer = ZoomablePdfContainer(
                context = activity,
                pages = bitmaps,
                totalPages = totalPages,
                labelColor = theme.textTertiaryColor
            ) { scale ->
                tvZoomPill.text = String.format(Locale.US, "%.1fx", scale)
            }.apply {
                val maxViewerHeight = (activity.resources.displayMetrics.heightPixels * 0.72f).toInt()
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    maxViewerHeight
                )
            }
            tvZoomPill.setOnClickListener { zoomContainer.resetZoom() }

            val tvTitle = TextView(activity).apply {
                text = title
                textSize = 15f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                setTextColor(theme.textPrimaryColor)
                maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginEnd = dp(8)
                }
            }

            var dialogRef: androidx.appcompat.app.AlertDialog? = null

            val tvClose = TextView(activity).apply {
                text = "✕"
                textSize = 14f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                setTextColor(theme.textSecondaryColor)
                gravity = android.view.Gravity.CENTER
                minWidth = dp(36)
                minHeight = dp(36)
                setPadding(dp(8), dp(4), dp(8), dp(4))
                setOnClickListener { dialogRef?.dismiss() }
            }

            val header = LinearLayout(activity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = android.view.Gravity.CENTER_VERTICAL
                setPadding(dp(16), dp(12), dp(10), dp(8))
                addView(tvTitle)
                addView(tvZoomPill)
                addView(tvClose)
            }

            val divider = View(activity).apply {
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(1))
                setBackgroundColor(theme.cardBorderColor)
            }

            val rootWrapper = LinearLayout(activity).apply {
                orientation = LinearLayout.VERTICAL
                setBackgroundColor(theme.cardColor)
                addView(header)
                addView(divider)
                addView(zoomContainer)
            }

            val dialog = MaterialAlertDialogBuilder(activity)
                .setView(rootWrapper)
                .create()
            dialogRef = dialog

            dialog.setOnDismissListener {
                bitmaps.forEach { if (!it.isRecycled) it.recycle() }
            }
            dialog.show()
            true
        } catch (_: Exception) {
            bitmaps.forEach { if (!it.isRecycled) it.recycle() }
            false
        }
    }

    private fun openInExternalViewer(file: File, title: String, mimeType: String) {
        try {
            val fileToShare = if (mimeType == "application/pdf" &&
                !file.name.endsWith(".pdf", ignoreCase = true)
            ) {
                val pdfCopy = File(file.parentFile, "${file.nameWithoutExtension}.pdf")
                if (!pdfCopy.exists() || pdfCopy.length() != file.length()) {
                    file.copyTo(pdfCopy, overwrite = true)
                }
                pdfCopy
            } else {
                file
            }

            val fileUri: Uri = FileProvider.getUriForFile(
                activity,
                "${activity.applicationContext.packageName}.fileprovider",
                fileToShare
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(fileUri, mimeType)
                addCategory(Intent.CATEGORY_DEFAULT)
                clipData = ClipData.newRawUri(title, fileUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }

            val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                activity.packageManager.queryIntentActivities(
                    intent,
                    PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong())
                )
            } else {
                @Suppress("DEPRECATION")
                activity.packageManager.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
            }
            for (info in resolved) {
                val pkg = info.activityInfo?.packageName ?: continue
                activity.grantUriPermission(pkg, fileUri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            val chooser = Intent.createChooser(intent, "View $title").apply {
                clipData = ClipData.newRawUri(title, fileUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            activity.startActivity(chooser)
        } catch (e: Exception) {
            onFeedback("Could not open document viewer: ${e.message}", true)
        }
    }

    private fun savePdfToDownloads(file: File, title: String) {
        try {
            val safeName = title
                .replace(Regex("[^A-Za-z0-9._-]+"), "_")
                .trim('_')
                .ifBlank { "PulsarNav_Doc" }
            val fileName = "${safeName}_${System.currentTimeMillis()}.pdf"

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                    put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                    put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/PulsarNav")
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val resolver = activity.contentResolver
                val destUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: throw java.io.IOException("Could not create Downloads entry")
                resolver.openOutputStream(destUri)?.use { out ->
                    file.inputStream().use { input ->
                        input.copyTo(out)
                        out.flush()
                    }
                } ?: throw java.io.IOException("Could not open Downloads output stream")
                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(destUri, values, null, null)
                onFeedback("Saved to Downloads/PulsarNav/$fileName", false)
            } else {
                @Suppress("DEPRECATION")
                val downloadsDir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                    "PulsarNav"
                ).apply { mkdirs() }
                val destFile = File(downloadsDir, fileName)
                file.copyTo(destFile, overwrite = true)
                onFeedback("Saved to Downloads/PulsarNav/$fileName", false)
            }
        } catch (e: Exception) {
            onFeedback("Failed to save to Downloads: ${e.message}", true)
        }
    }
}
