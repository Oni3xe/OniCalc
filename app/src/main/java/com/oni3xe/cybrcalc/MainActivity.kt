package com.oni3xe.cybrcalc

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.oni3xe.chromekit.theme.ChromekitThemeState
import com.oni3xe.cybrcalc.ui.CalcRoot

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Before any Compose read. Debug builds may trust the box debug launcher cert; release stays fail-closed.
        ChromekitThemeState.get(applicationContext, allowDebug = BuildConfig.DEBUG || BuildConfig.TRUST_BOX_SIGNED_LAUNCHER)
        enableEdgeToEdge()
        setContent { CalcRoot() }
    }
}
