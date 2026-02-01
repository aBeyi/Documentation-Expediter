package com.github.abeyi.documentationexpediter.toolWindow

import com.intellij.openapi.diagnostic.thisLogger
import com.intellij.openapi.project.Project
import com.intellij.openapi.wm.ToolWindow
import com.intellij.openapi.wm.ToolWindowFactory
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBPanel
import com.intellij.ui.content.ContentFactory

import com.github.abeyi.documentationexpediter.services.OpenAIService

import java.awt.FlowLayout
import javax.swing.JButton
import javax.swing.JTextArea
import javax.swing.SwingUtilities

class MyToolWindowFactory : ToolWindowFactory {

    init {
        thisLogger().warn("Tool Window Loaded.")
    }

    override fun createToolWindowContent(project: Project, toolWindow: ToolWindow) {
        val myToolWindow = MyToolWindow(toolWindow)
        val content = ContentFactory.getInstance().createContent(myToolWindow.getContent(), null, false)
        toolWindow.contentManager.addContent(content)
    }

    override fun shouldBeAvailable(project: Project) = true

    class MyToolWindow(toolWindow: ToolWindow) {

        fun getContent() = JBPanel<JBPanel<*>>().apply {
            // 1. Setup a simple layout
            layout = FlowLayout()

            val label = JBLabel("Click to test OpenAI Connection")
            val textArea = JTextArea(5, 30) // Box to display results
            textArea.lineWrap = true

            // 2. Add components
            add(label)
            add(JButton("Test Connection").apply {
                addActionListener {
                    label.text = "Connecting..."

                    // 3. Run the API call in a background thread
                    Thread {
                        try {
                            // Using your named object 'APIServices'
                            val testCode = "public void hello() { System.out.println(\"Hello\"); }"
                            val result = OpenAIService.getCommentForCode(testCode)

                            // Update UI on the main thread
                            SwingUtilities.invokeLater {
                                textArea.text = result
                                label.text = "Success!"
                            }
                        } catch (e: Exception) {
                            SwingUtilities.invokeLater {
                                textArea.text = "Error: ${e.message}"
                                label.text = "Failed"
                            }
                        }
                    }.start()
                }
            })
            add(textArea)
        }
    }
}