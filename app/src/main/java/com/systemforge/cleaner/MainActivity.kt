package com.systemforge.cleaner

import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.systemforge.cleaner.ui.AppRoot
import com.systemforge.cleaner.ui.theme.SystemForgeTheme
import rikka.shizuku.Shizuku

class MainActivity : ComponentActivity(),
    Shizuku.OnRequestPermissionResultListener,
    Shizuku.OnBinderReceivedListener,
    Shizuku.OnBinderDeadListener {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        registerShizukuListeners()
        setContent {
            SystemForgeTheme {
                AppRoot(
                    viewModel = viewModel,
                    onRequestShizukuPermission = ::requestShizukuPermission
                )
            }
        }
    }

    private fun registerShizukuListeners() {
        runCatching {
            Shizuku.addRequestPermissionResultListener(this)
            Shizuku.addBinderReceivedListenerSticky(this)
            Shizuku.addBinderDeadListener(this)
        }
    }

    private fun requestShizukuPermission() {
        try {
            if (!Shizuku.pingBinder()) {
                viewModel.refreshEngine(forceRootProbe = false)
                return
            }
            if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
                viewModel.refreshEngine(forceRootProbe = false)
                return
            }
            Shizuku.requestPermission(SHIZUKU_REQUEST_CODE)
        } catch (_: Throwable) {
            viewModel.refreshEngine(forceRootProbe = false)
        }
    }

    override fun onRequestPermissionResult(requestCode: Int, grantResult: Int) {
        if (requestCode == SHIZUKU_REQUEST_CODE) {
            viewModel.refreshEngine(forceRootProbe = true)
        }
    }

    override fun onBinderReceived() {
        viewModel.refreshEngine(forceRootProbe = false)
    }

    override fun onBinderDead() {
        viewModel.refreshEngine(forceRootProbe = false)
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshEngine(forceRootProbe = false)
        viewModel.refreshDevice()
    }

    override fun onDestroy() {
        runCatching {
            Shizuku.removeRequestPermissionResultListener(this)
            Shizuku.removeBinderReceivedListener(this)
            Shizuku.removeBinderDeadListener(this)
        }
        super.onDestroy()
    }

    companion object {
        private const val SHIZUKU_REQUEST_CODE = 1001
    }
}
