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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        lifecycle.addObserver(LifecycleEventObserver { _, ev -> when (ev) { Lifecycle.Event.ON_START -> { model.refreshDay(); model.setForeground(true) }; Lifecycle.Event.ON_STOP -> model.setForeground(false); else -> {} } })
        setContent { RootScreen(model, withTitle = true) }
    }
}
