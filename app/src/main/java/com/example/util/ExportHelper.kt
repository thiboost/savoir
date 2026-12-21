package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import com.example.data.QuizAttemptEntity
import com.example.data.cloud.AttendanceRecordDoc
import com.example.data.cloud.UserProfile
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class PickedDocumentMeta(
    val uri: Uri,
    val displayName: String,
    val mimeType: String,
)

object ExportHelper {

    fun readPickedDocumentMeta(context: Context, uri: Uri): PickedDocumentMeta {
        val resolver = context.contentResolver
        var displayName = "Document joint"
        runCatching {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        val value = cursor.getString(idx)
                        if (!value.isNullOrBlank()) displayName = value
                    }
                }
            }
        }
        val mime = resolver.getType(uri)?.take(100) ?: "application/octet-stream"
        return PickedDocumentMeta(uri = uri, displayName = displayName.take(160), mimeType = mime)
    }

    fun generateCertificatePdfAndShare(
        context: Context,
        studentName: String,
        courseTitle: String,
        category: String,
        level: String,
        completionPercent: Int,
        bestScorePercent: Int?,
    ): Result<File> = runCatching {
        val dir = File(context.cacheDir, "certificates").apply { mkdirs() }
        val safeName = courseTitle.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(32).ifBlank { "cours" }
        val file = File(dir, "attestation_${safeName}_${System.currentTimeMillis()}.pdf")

        val pdf = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(842, 595, 1).create() // A4 Landscape
        val page = pdf.startPage(pageInfo)
        val canvas = page.canvas

        // Warm parchment background
        canvas.drawColor(Color.parseColor("#FAF6F0"))

        // Double decorative emerald/gold border
        val outerBorder = Paint().apply {
            color = Color.parseColor("#0F5247")
            style = Paint.Style.STROKE
            strokeWidth = 6f
            isAntiAlias = true
        }
        canvas.drawRoundRect(RectF(26f, 26f, 816f, 569f), 16f, 16f, outerBorder)

        val innerBorder = Paint().apply {
            color = Color.parseColor("#C76F43")
            style = Paint.Style.STROKE
            strokeWidth = 2f
            isAntiAlias = true
        }
        canvas.drawRoundRect(RectF(38f, 38f, 804f, 557f), 12f, 12f, innerBorder)

        val brandPaint = Paint().apply {
            color = Color.parseColor("#0F5247")
            textSize = 24f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
        canvas.drawText("SAVOIR · ÉDUCATION NUMÉRIQUE", 421f, 96f, brandPaint)

        val titlePaint = Paint().apply {
            color = Color.parseColor("#1D1A16")
            textSize = 36f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
        canvas.drawText("Attestation de réussite", 421f, 152f, titlePaint)

        val subtitlePaint = Paint().apply {
            color = Color.parseColor("#5B554E")
            textSize = 15f
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
        canvas.drawText("Ce document certifie que", 421f, 200f, subtitlePaint)

        val namePaint = Paint().apply {
            color = Color.parseColor("#0F5247")
            textSize = 34f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
        canvas.drawText(studentName.ifBlank { "Participant Savoir" }, 421f, 250f, namePaint)

        canvas.drawText("a complété avec succès la formation", 421f, 294f, subtitlePaint)

        val coursePaint = Paint().apply {
            color = Color.parseColor("#1D1A16")
            textSize = 22f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
        canvas.drawText(courseTitle.take(64), 421f, 336f, coursePaint)

        val metaPaint = Paint().apply {
            color = Color.parseColor("#C76F43")
            textSize = 15f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
        val scorePart = bestScorePercent?.let { " · Meilleur score : $it%" } ?: ""
        canvas.drawText("$category · Niveau $level · Progression : $completionPercent%$scorePart", 421f, 376f, metaPaint)

        val dateFormatter = SimpleDateFormat("d MMMM yyyy", Locale.FRANCE)
        val dateText = dateFormatter.format(Date())
        val code = "SAV-${(courseTitle.hashCode().toLong() and 0xFFFFL).toString(16).uppercase()}-${(System.currentTimeMillis() % 10000L)}"

        val footerPaint = Paint().apply {
            color = Color.parseColor("#5B554E")
            textSize = 13f
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
        canvas.drawText("Délivré le $dateText · Code de référence : $code", 421f, 470f, footerPaint)

        val signPaint = Paint().apply {
            color = Color.parseColor("#0F5247")
            textSize = 14f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
        canvas.drawText("Direction pédagogique Savoir", 421f, 514f, signPaint)

        pdf.finishPage(page)
        FileOutputStream(file).use { pdf.writeTo(it) }
        pdf.close()

        shareFile(context, file, "application/pdf", "Attestation Savoir — $courseTitle")
        file
    }

    fun exportUsersCsvAndShare(context: Context, users: List<UserProfile>): Result<File> = runCatching {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "savoir_participants_${System.currentTimeMillis()}.csv")
        val header = "Nom complet,Rôle,Âge,Ville,Quartier,Emploi,Profession,Situation matrimoniale,Spécialité IT,Maths,Physique,Vérifié,Suspendu\n"
        val sb = StringBuilder(header)
        users.forEach { u ->
            fun esc(v: String) = "\"${v.replace("\"", "\"\"")}\""
            val roleLabel = if (u.role == UserProfile.ROLE_TEACHER) "Enseignant" else "Élève"
            val empLabel = if (u.employmentStatus == UserProfile.EMPLOYMENT_EMPLOYED) "Travaille" else "Sans emploi / Étudiant"
            sb.append(
                listOf(
                    esc(u.effectiveName),
                    esc(roleLabel),
                    u.age.toString(),
                    esc(u.city),
                    esc(u.neighborhood),
                    esc(empLabel),
                    esc(u.profession.orEmpty()),
                    esc(u.maritalStatus),
                    esc(u.itTrack),
                    esc(u.mathLevel),
                    esc(u.physicsLevel),
                    if (u.isVerifiedMember) "Oui" else "Non",
                    if (u.isSuspended) "Oui" else "Non",
                ).joinToString(",")
            ).append('\n')
        }
        file.writeText(sb.toString(), Charsets.UTF_8)
        shareFile(context, file, "text/csv", "Export CSV participants Savoir")
        file
    }

    fun exportAttendanceCsvAndShare(
        context: Context,
        sessionTitle: String,
        records: List<AttendanceRecordDoc>,
    ): Result<File> = runCatching {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "presence_${System.currentTimeMillis()}.csv")
        val formatter = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.FRANCE)
        val sb = StringBuilder("Session,Participant,Statut,Arrivée\n")
        records.forEach { r ->
            fun esc(v: String) = "\"${v.replace("\"", "\"\"")}\""
            val arrived = r.joinedAt?.toDate()?.let { formatter.format(it) } ?: ""
            val statusLabel = if (r.status == AttendanceRecordDoc.STATUS_PRESENT) "Présent" else "Parti"
            sb.append(listOf(esc(sessionTitle), esc(r.studentName), esc(statusLabel), esc(arrived)).joinToString(",")).append('\n')
        }
        file.writeText(sb.toString(), Charsets.UTF_8)
        shareFile(context, file, "text/csv", "Feuille de présence — $sessionTitle")
        file
    }

    fun exportPersonalDataJsonAndShare(
        context: Context,
        profile: UserProfile,
        email: String?,
        attempts: List<QuizAttemptEntity>,
    ): Result<File> = runCatching {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "mes_donnees_savoir_${System.currentTimeMillis()}.json")

        val json = JSONObject().apply {
            put("app", "Savoir")
            put("exportedAt", SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssZ", Locale.FRANCE).format(Date()))
            put("email", email ?: "")
            put("profile", JSONObject().apply {
                put("fullName", profile.effectiveName)
                put("age", profile.age)
                put("city", profile.city)
                put("neighborhood", profile.neighborhood)
                put("employmentStatus", profile.employmentStatus)
                put("profession", profile.profession ?: "")
                put("maritalStatus", profile.maritalStatus)
                put("role", profile.role)
                put("itTrack", profile.itTrack)
                put("mathLevel", profile.mathLevel)
                put("physicsLevel", profile.physicsLevel)
                put("privacyConsentAccepted", profile.privacyConsentAccepted)
            })
            val arr = JSONArray()
            attempts.forEach { a ->
                arr.put(JSONObject().apply {
                    put("courseTitle", a.courseTitle)
                    put("score", a.score)
                    put("totalQuestions", a.totalQuestions)
                    put("percentage", a.percentage)
                    put("xpEarned", a.xpEarned)
                    put("isExamMode", a.isExamMode)
                    put("timestamp", a.timestamp)
                })
            }
            put("quizAttempts", arr)
        }
        file.writeText(json.toString(2), Charsets.UTF_8)
        shareFile(context, file, "application/json", "Export de mes données Savoir (JSON)")
        file
    }

    private fun shareFile(context: Context, file: File, mimeType: String, subject: String) {
        val authority = "${context.packageName}.fileprovider"
        val uri = FileProvider.getUriForFile(context, authority, file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, subject)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, subject).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}
