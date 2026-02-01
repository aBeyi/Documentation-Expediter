package com.github.abeyi.documentationexpediter

import com.github.abeyi.documentationexpediter.services.OpenAIService
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.project.DumbAware
import com.intellij.openapi.vcs.VcsDataKeys
import com.intellij.openapi.vcs.CheckinProjectPanel
import com.intellij.openapi.vcs.ui.Refreshable // <--- NEW IMPORT
import com.intellij.openapi.vcs.changes.Change
import com.intellij.openapi.progress.ProgressIndicator
import com.intellij.openapi.progress.Task
import com.intellij.openapi.ui.Messages
import com.intellij.openapi.application.ApplicationManager

class GenerateCommitMessageAction : AnAction(), DumbAware {

    override fun update(e: AnActionEvent) {
        val project = e.project
        // FIX: Use the generic 'Refreshable.PANEL_KEY' and cast it.
        // This avoids the "Unresolved Reference" error for the old key.
        val checkinPanel = e.getData(Refreshable.PANEL_KEY) as? CheckinProjectPanel

        e.presentation.isEnabledAndVisible = project != null && checkinPanel != null
    }

    override fun actionPerformed(e: AnActionEvent) {
        val project = e.project ?: return
        val commitPanel = e.getData(VcsDataKeys.COMMIT_MESSAGE_CONTROL)
        val checkinPanel = e.getData(Refreshable.PANEL_KEY) as? CheckinProjectPanel

        if (checkinPanel == null || commitPanel == null) {
            Messages.showErrorDialog("Please open the Commit tab first.", "Context Error")
            return
        }

        // Smart Selection Logic
        var changesList = e.getData(VcsDataKeys.CHANGES)?.toList()
        if (changesList.isNullOrEmpty()) {
            changesList = checkinPanel.selectedChanges.toList()
        }

        if (changesList.isNullOrEmpty()) {
            Messages.showErrorDialog("No changes found.", "No Selection")
            return
        }

        object : Task.Backgroundable(project, "Generating Commit Message...", true) {
            override fun run(indicator: ProgressIndicator) {
                try {
                    val diffSummary = getDiffSummary(changesList)

                    if (diffSummary.isBlank()) throw Exception("Empty diff.")

                    // --- THE IMPROVED PROMPT ---
                    val systemInstruction = """
                        You are an expert software engineer. 
                        Your task is to write a clean, concise Git commit message based on the provided code changes.
                        
                        Rules:
                        1. Format: <type>(<scope>): <subject>
                        2. Use Conventional Commits types: feat, fix, docs, style, refactor, test, chore.
                        3. Subject must be imperative (e.g., "Add feature" not "Added feature").
                        4. Keep the subject line under 50 characters.
                        5. Provide a bulleted body explaining 'why' the change was made if complex.
                        6. Do NOT output markdown code blocks (```). Just the raw text.
                    """.trimIndent()

                    val userMessage = "Here are the changes:\n\n$diffSummary"

                    // Call service with the specific system instruction
                    val commitMessage = OpenAIService.getCommentForCode(userMessage, systemInstruction)

                    ApplicationManager.getApplication().invokeLater {
                        commitPanel.setCommitMessage(commitMessage)
                    }
                } catch (ex: Exception) {
                    ApplicationManager.getApplication().invokeLater {
                        Messages.showErrorDialog("AI Failed: ${ex.message}", "Error")
                    }
                }
            }
        }.queue()
    }

    // UPDATED: Better summary format to help the AI understand file boundaries
    private fun getDiffSummary(changes: List<Change>): String {
        val sb = StringBuilder()
        for (change in changes.take(10)) { // Limit to 10 files for speed
            val type = change.type // MODIFICATION, NEW, DELETED
            val fileName = change.virtualFile?.name ?: "Unknown"

            sb.append("File: $fileName ($type)\n")
            sb.append("Content Snippet:\n")

            // Grab content (prefer 'after' revision, fallback to 'before' if deleted)
            val content = change.afterRevision?.content ?: change.beforeRevision?.content ?: ""

            // We trim whitespace to save tokens and reduce noise
            val cleanContent = content.trim()

            if (cleanContent.length > 800) {
                sb.append(cleanContent.substring(0, 800)).append("\n... (truncated)")
            } else {
                sb.append(cleanContent)
            }
            sb.append("\n----------------\n")
        }
        return sb.toString()
    }
}