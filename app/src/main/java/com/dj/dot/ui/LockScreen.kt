package com.dj.dot.ui

import android.app.Activity
import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dj.dot.DotApp

/**
 * Lets the whole app show over the lock screen (when the setting is on) and adds an Unlock button
 * that opens Android's own PIN / pattern / fingerprint prompt. Dot never sees the credential.
 */
@Composable
fun LockScreenLayer(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val activity = context as? Activity
    val enabled by DotApp.instance.settings.showOnLockScreen.flow.collectAsStateWithLifecycle()
    val keyguard = remember { context.getSystemService(KeyguardManager::class.java) }
    var locked by remember { mutableStateOf(keyguard?.isKeyguardLocked == true) }

    SideEffect { activity?.setShowWhenLocked(enabled) }

    LifecycleResumeEffect(Unit) {
        locked = keyguard?.isKeyguardLocked == true
        onPauseOrDispose { }
    }
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context, i: Intent) { locked = keyguard?.isKeyguardLocked == true }
        }
        ContextCompat.registerReceiver(
            context, receiver, IntentFilter(Intent.ACTION_USER_PRESENT), ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        onDispose { context.unregisterReceiver(receiver) }
    }

    Box(Modifier.fillMaxSize()) {
        content()
        if (enabled && locked && activity != null && keyguard != null) {
            Surface(
                onClick = {
                    keyguard.requestDismissKeyguard(activity, object : KeyguardManager.KeyguardDismissCallback() {
                        override fun onDismissSucceeded() { locked = false }
                    })
                },
                shape = RoundedCornerShape(50),
                color = Dot.Surface2,
                border = BorderStroke(1.dp, Dot.Line),
                modifier = Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(12.dp),
            ) {
                Text(
                    "UNLOCK",
                    color = Dot.White,
                    fontSize = 12.sp,
                    letterSpacing = 1.5.sp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                )
            }
        }
    }
}
