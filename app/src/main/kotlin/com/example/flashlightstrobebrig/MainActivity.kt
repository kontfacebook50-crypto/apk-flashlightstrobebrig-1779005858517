package com.example.flashlightstrobebrig

import android.Manifest
import android.content.Context
import android.hardware.camera2.CameraManager
import android.os.Bundle
import android.os.Build
import android.util.Log
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private lateinit var cameraManager: CameraManager
    private var cameraId: String? = null
    private var strobeJob: Job? = null

    private val requestCameraPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            Log.e("Flashlight", "Camera permission denied")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        cameraManager = getSystemService(Context.CAMERA_SERVICE) as CameraManager
        cameraId = cameraManager.cameraIdList.firstOrNull()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            requestCameraPermission.launch(Manifest.permission.CAMERA)
        }

        setContent {
            val context = LocalContext.current
            var isFlashOn by remember { mutableStateOf(false) }
            var isStrobeOn by remember { mutableStateOf(false) }
            var brightness by remember { mutableStateOf(1f) }

            fun setScreenBrightness(value: Float) {
                val attrs = window.attributes
                attrs.screenBrightness = value
                window.attributes = attrs
            }

            fun toggleFlashlight(turnOn: Boolean) {
                cameraId?.let { id ->
                    try {
                        cameraManager.setTorchMode(id, turnOn)
                        isFlashOn = turnOn
                    } catch (e: Exception) {
                        Log.e("Flashlight", "Error toggling flashlight", e)
                    }
                }
            }

            fun startStrobe() {
                strobeJob?.cancel()
                strobeJob = lifecycleScope.launch {
                    while (isStrobeOn) {
                        toggleFlashlight(true)
                        delay(200)
                        toggleFlashlight(false)
                        delay(200)
                    }
                }
            }

            fun stopStrobe() {
                strobeJob?.cancel()
                strobeJob = null
                toggleFlashlight(false)
            }

            // Handle strobe state changes
            LaunchedEffect(isStrobeOn) {
                if (isStrobeOn) {
                    startStrobe()
                } else {
                    stopStrobe()
                }
            }

            // Update brightness
            LaunchedEffect(brightness) {
                setScreenBrightness(brightness)
            }

            Scaffold(
                topBar = {
                    TopAppBar(title = { Text("FlashlightStrobeBrig") })
                },
                content = { padding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        Button(
                            onClick = {
                                if (isStrobeOn) {
                                    isStrobeOn = false
                                }
                                toggleFlashlight(!isFlashOn)
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (isFlashOn) "Turn Off Flashlight" else "Turn On Flashlight")
                        }

                        Button(
                            onClick = {
                                isStrobeOn = !isStrobeOn
                                if (!isStrobeOn) {
                                    toggleFlashlight(false)
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (isStrobeOn) "Stop Strobe" else "Start Strobe")
                        }

                        Text("Screen Brightness")
                        Slider(
                            value = brightness,
                            onValueChange = { brightness = it },
                            modifier = Modifier.fillMaxWidth(),
                            valueRange = 0f..1f
                        )
                    }
                }
            )
        }
    }
}