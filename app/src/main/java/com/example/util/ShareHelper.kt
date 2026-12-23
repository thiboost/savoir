package com.example.util

import android.content.Context
import android.content.Intent
import com.example.data.cloud.ClassroomDoc
import com.example.data.cloud.StudyInvitationDoc

object ShareHelper {

    fun shareText(context: Context, subject: String, body: String): Result<Unit> = runCatching {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        val chooser = Intent.createChooser(intent, "Partager avec vos camarades")
        context.startActivity(chooser)
    }

    fun shareClassroomInvite(context: Context, classroom: ClassroomDoc, inviterName: String): Result<Unit> {
        val message = buildString {
            append("Salut ! $inviterName t’invite à étudier ensemble sur Savoir.\n\n")
            append("Classe : ${classroom.title} (${classroom.subject})\n")
            append("Enseignant : ${classroom.teacherName}\n")
            append("Code pour rejoindre : ${classroom.id}\n\n")
            append("Ouvre l’app Savoir > Classe Live > Rejoindre, puis saisis le code ${classroom.id}.")
        }
        return shareText(context, "Invitation à étudier : ${classroom.title}", message)
    }

    fun shareStudyInvitation(context: Context, invite: StudyInvitationDoc): Result<Unit> {
        val message = buildString {
            append("Salut ! ${invite.hostName} t’invite à une séance d’étude sur Savoir.\n\n")
            append("Séance : ${invite.title} (${invite.subject})\n")
            if (!invite.studyTopic.isNullOrBlank()) {
                append("Sujet : ${invite.studyTopic}\n")
            }
            append("Horaire : ${invite.scheduleLabel}\n")
            append("Code d’invitation : ${invite.inviteCode}\n")
            if (!invite.classroomCode.isNullOrBlank()) {
                append("Code classe lié : ${invite.classroomCode}\n")
            }
            if (!invite.meetingUrl.isNullOrBlank()) {
                append("Salle visio/audio : ${invite.meetingUrl}\n")
            }
            if (!invite.invitedByNote.isNullOrBlank()) {
                append("\nMessage : « ${invite.invitedByNote} »\n")
            }
            append("\nOuvre Savoir > Classe Live > Amis > Rejoindre avec un code, puis entre ${invite.inviteCode}.")
        }
        return shareText(context, "Invitation d’étude : ${invite.title}", message)
    }
}
