package com.example.wechatlauncher

import android.app.Activity
import android.os.Bundle
import android.widget.Toast
import java.io.DataOutputStream
import kotlin.concurrent.thread

class MainActivity : Activity() {

    private val targetPkg = "com.tencent.mm"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (launchNormally()) {
            finish()
            return
        }

        thread {
            val ok = launchWithRoot()
            runOnUiThread {
                if (!ok) {
                    Toast.makeText(this, "无法启动 WeChat", Toast.LENGTH_SHORT).show()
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
}
