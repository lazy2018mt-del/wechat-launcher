package com.example.wechatlauncher

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import java.io.DataOutputStream
import kotlin.concurrent.thread

class MainActivity : Activity() {

    private val targetPkg = "com.tencent.mm"
    private val handler = Handler(Looper.getMainLooper())
    private var progress = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#121417"))
            setPadding(72, 72, 72, 72)
        }

        val titleText = TextView(this).apply {
            text = "内存优化"
            textSize = 22f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }

        val statusText = TextView(this).apply {
            text = "正在清理后台缓存... 0%"
            textSize = 15f
            setTextColor(Color.parseColor("#B0B7C3"))
            gravity = Gravity.CENTER
            setPadding(0, 32, 0, 24)
        }

        val progressBar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            this.progress = 0
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        val buttonRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            visibility = View.INVISIBLE
            setPadding(0, 48, 0, 0)
        }

        val doneButton = Button(this).apply {
            text = "优化完成"
            setOnClickListener {
                finish()
            }
        }

        val rebootButton = Button(this).apply {
            text = "重新启动手机"
            setOnClickListener {
                openWeChatAndFinish()
            }
        }

        val btnParams = LinearLayout.LayoutParams(
            0,
            LinearLayout.LayoutParams.WRAP_CONTENT,
            1f
        ).apply {
            setMargins(12, 0, 12, 0)
        }

        buttonRow.addView(doneButton, btnParams)
        buttonRow.addView(rebootButton, btnParams)

        root.addView(titleText)
        root.addView(statusText)
        root.addView(progressBar)
        root.addView(buttonRow)
        setContentView(root)

        startFakeOptimization(statusText, progressBar, buttonRow)
    }

    private fun startFakeOptimization(
        statusText: TextView,
        progressBar: ProgressBar,
        buttonRow: LinearLayout
    ) {
        progress = 0
        val runnable = object : Runnable {
            override fun run() {
                if (isFinishing || isDestroyed) return
                progress += 5
                if (progress > 100) progress = 100
                progressBar.progress = progress

                if (progress < 100) {
                    statusText.text = "正在清理后台缓存... $progress%"
                    handler.postDelayed(this, 100L) // 20 步 * 100ms = 2 秒
                } else {
                    statusText.text = "优化完成"
                    buttonRow.visibility = View.VISIBLE
                }
            }
        }
        handler.postDelayed(runnable, 100L)
    }

    private fun openWeChatAndFinish() {
        if (launchNormally()) {
            finish()
            return
        }

        thread {
            val ok = launchWithRoot()
            runOnUiThread {
                if (!ok) {
                    Toast.makeText(this, "启动失败", Toast.LENGTH_SHORT).show()
                }
                finish()
            }
        }
    }

    private fun launchNormally(): Boolean {
        return try {
            val intent = packageManager.getLaunchIntentForPackage(targetPkg) ?: return false
            startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun launchWithRoot(): Boolean {
        return try {
            val process = Runtime.getRuntime().exec("su")
            val os = DataOutputStream(process.outputStream)
            os.writeBytes("pm enable $targetPkg 2>/dev/null || true\n")
            os.writeBytes("monkey -p $targetPkg -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1\n")
            os.writeBytes("exit\n")
            os.flush()
            process.waitFor() == 0
        } catch (_: Exception) {
            false
        }
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }
}
