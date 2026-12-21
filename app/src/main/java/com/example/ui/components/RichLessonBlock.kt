package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun RichLessonBlock(
    title: String,
    block: String,
    fontScale: Float,
    onCopied: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current

    val isCode = remember(block, title) { looksLikeCode(title, block) }
    val isMath = remember(block, title) { !isCode && looksLikeFormula(title, block) }

    if (isCode) {
        val highlighted = remember(block) { highlightCode(block) }
        Surface(
            shape = MaterialTheme.shapes.large,
            color = Color(0xFF141A18),
            border = BorderStroke(1.dp, Color(0xFF2B3A35)),
            modifier = modifier.fillMaxWidth(),
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Code,
                            contentDescription = null,
                            tint = Color(0xFF6DD4B1),
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = title.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF6DD4B1),
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    IconButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(block))
                            onCopied()
                        },
                        modifier = Modifier.testTag("copy_code_block_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Copier le code",
                            tint = Color(0xFFC2CEC8),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(start = 14.dp, end = 16.dp, bottom = 14.dp),
                ) {
                    val lineCount = block.lines().size
                    Column(horizontalAlignment = Alignment.End) {
                        for (i in 1..lineCount) {
                            Text(
                                text = i.toString(),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = (12.5f * fontScale).sp,
                                    lineHeight = (20f * fontScale).sp,
                                ),
                                color = Color(0xFF5D6E68),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = highlighted,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = (13f * fontScale).sp,
                            lineHeight = (20f * fontScale).sp,
                        ),
                    )
                }
            }
        }
    } else if (isMath) {
        val highlighted = remember(block) { highlightFormula(block) }
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
            modifier = modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Functions,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = title.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = highlighted,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontFamily = FontFamily.Serif,
                            fontSize = (16f * fontScale).sp,
                            lineHeight = (26f * fontScale).sp,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            }
        }
    } else {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = title.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = block,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = FontFamily.Monospace,
                        fontSize = (13.5f * fontScale).sp,
                        lineHeight = (21f * fontScale).sp,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

private fun looksLikeCode(title: String, text: String): Boolean {
    val t = title.lowercase()
    if (t.contains("code") || t.contains("commande") || t.contains("script") || t.contains("sql") || t.contains("python") || t.contains("terminal") || t.contains("pentest")) {
        return true
    }
    val markers = listOf("def ", "fun ", "class ", "import ", "return ", "sudo ", "nmap ", "curl ", "SELECT ", "FROM ", "WHERE ", "<?php", "console.log", "print(")
    return markers.any { text.contains(it) } || (text.contains("{") && text.contains("}"))
}

private fun looksLikeFormula(title: String, text: String): Boolean {
    val t = title.lowercase()
    if (t.contains("formule") || t.contains("théorème") || t.contains("équation") || t.contains("calcul") || t.contains("loi")) {
        return true
    }
    val mathSymbols = listOf("∫", "∑", "√", "Δ", "π", "∂", "→", "≤", "≥", "≠", "≈", "±", "∞", "²", "³", "lim")
    return mathSymbols.any { text.contains(it) }
}

private fun highlightCode(source: String): AnnotatedString {
    val keywordColor = Color(0xFF7FD9AF)
    val stringColor = Color(0xFFF3C689)
    val commentColor = Color(0xFF7A8C85)
    val numberColor = Color(0xFFE9967A)
    val defaultColor = Color(0xFFE8ECE9)

    val keywords = setOf(
        "fun", "val", "var", "def", "class", "import", "from", "return", "if", "else", "elif",
        "for", "while", "try", "except", "SELECT", "FROM", "WHERE", "INSERT", "UPDATE", "DELETE",
        "AND", "OR", "sudo", "nmap", "curl", "python3", "python", "git", "const", "let", "true", "false",
    )

    return buildAnnotatedString {
        append(source)
        addStyle(SpanStyle(color = defaultColor), 0, source.length)

        var offset = 0
        source.lines().forEach { line ->
            val trimmed = line.trimStart()
            val commentIdx = when {
                trimmed.startsWith("#") || trimmed.startsWith("//") || trimmed.startsWith("--") ->
                    offset + line.indexOfFirst { !it.isWhitespace() }
                line.contains(" //") -> offset + line.indexOf(" //")
                else -> -1
            }
            if (commentIdx >= 0) {
                addStyle(SpanStyle(color = commentColor), commentIdx, offset + line.length)
            } else {
                // Strings
                Regex(""""[^"]*"|'[^']*'""").findAll(line).forEach { m ->
                    addStyle(SpanStyle(color = stringColor), offset + m.range.first, offset + m.range.last + 1)
                }
                // Numbers
                Regex("""\b\d+(\.\d+)?\b""").findAll(line).forEach { m ->
                    addStyle(SpanStyle(color = numberColor), offset + m.range.first, offset + m.range.last + 1)
                }
                // Keywords
                Regex("""\b[a-zA-Z_][a-zA-Z0-9_]*\b""").findAll(line).forEach { m ->
                    if (m.value in keywords) {
                        addStyle(
                            SpanStyle(color = keywordColor, fontWeight = FontWeight.SemiBold),
                            offset + m.range.first,
                            offset + m.range.last + 1,
                        )
                    }
                }
            }
            offset += line.length + 1
        }
    }
}

private fun highlightFormula(source: String): AnnotatedString {
    val accent = Color(0xFFC76F43)
    return buildAnnotatedString {
        append(source)
        val symbols = Regex("""[∫∑√Δπ∂→≤≥≠≈±∞²³=+\-*/()]""")
        symbols.findAll(source).forEach { match ->
            addStyle(
                SpanStyle(color = accent, fontWeight = FontWeight.Bold),
                match.range.first,
                match.range.last + 1,
            )
        }
    }
}
