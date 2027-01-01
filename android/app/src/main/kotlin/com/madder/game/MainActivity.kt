package com.madder.game

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver

class MainActivity : ComponentActivity() {
    private val model: AppModel by viewModels()
    private var onAnswer: ((Boolean) -> Unit)? = null
    private val permission = registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { ok ->
        onAnswer?.invoke(ok); onAnswer = null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        model.askNotifyPermission = { done ->
            onAnswer = done
            if (android.os.Build.VERSION.SDK_INT >= 33) permission.launch(android.Manifest.permission.POST_NOTIFICATIONS) else done(true)
        }
        lifecycle.addObserver(LifecycleEventObserver { _, ev -> when (ev) { Lifecycle.Event.ON_START -> { model.refreshDay(); model.setForeground(true) }; Lifecycle.Event.ON_STOP -> { model.setForeground(false); model.refreshReminders() }; else -> {} } })
        setContent { RootScreen(model, withTitle = true) }
    }
}
