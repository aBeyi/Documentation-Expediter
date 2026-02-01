package com.github.abeyi.documentationexpediter

import com.github.abeyi.documentationexpediter.services.OpenAIService
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.command.WriteCommandAction
import com.intellij.openapi.progress.ProgressIndicator
import com.intellij.openapi.progress.Task
import com.intellij.openapi.ui.Messages
import com.intellij.openapi.application.ApplicationManager

class CommentAction : AnAction() {

    // ---------------------------------------------------------
    // NEW: This method runs BEFORE the menu opens.
    // Keep it extremely fast!
    // ---------------------------------------------------------
    override fun update(e: AnActionEvent) {
        val project = e.project
        val editor = e.getData(CommonDataKeys.EDITOR)

        // Check 1: Is an editor open?
        // Check 2: Does the user have text selected? (hasSelection is faster than fetching the text)
        e.presentation.isEnabledAndVisible =
            project != null && editor != null && editor.selectionModel.hasSelection()
    }

    // ---------------------------------------------------------
    // This runs AFTER you click the button.
    // ---------------------------------------------------------
    override fun actionPerformed(e: AnActionEvent) {
        val editor = e.getData(CommonDataKeys.EDITOR) ?: return
        val project = e.project ?: return

        // We get the full text here, because the user has already clicked.
        val selectedText = editor.selectionModel.selectedText ?: return

        object : Task.Backgroundable(project, "Generating AI Comment...", true) {
            override fun run(indicator: ProgressIndicator) {
                try {
                    val comment = OpenAIService.getCommentForCode(selectedText)

                    ApplicationManager.getApplication().invokeLater {
                        WriteCommandAction.runWriteCommandAction(project) {
                            if (!editor.isDisposed) {
                                val startOffset = editor.selectionModel.selectionStart
                                editor.document.insertString(startOffset, "$comment\n")
                            }
                        }
                    }
                } catch (ex: Exception) {
                    ApplicationManager.getApplication().invokeLater {
                        Messages.showErrorDialog(ex.message, "AI Error")
                    }
                }
            }
        }.queue()
    }
}