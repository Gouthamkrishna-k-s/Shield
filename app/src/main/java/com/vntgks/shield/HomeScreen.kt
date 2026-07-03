package com.vntgks.shield

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.net.Uri
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.navigation.NavHostController
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.delay
import kotlin.math.sqrt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(navController: NavHostController) {

    val context = LocalContext.current
    val activity = context as Activity
    val sharedPref = context.getSharedPreferences("contacts", Context.MODE_PRIVATE)
    val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)

    var safeModeEnabled by remember { mutableStateOf(false) }
    var showCountdown by remember { mutableStateOf(false) }
    var countdown by remember { mutableStateOf(5) }
    var isListening by remember { mutableStateOf(true) }

    // ---------------- SOS FUNCTION ----------------
    fun triggerSOS() {

        val phones = listOf(
            sharedPref.getString("phone1", ""),
            sharedPref.getString("phone2", ""),
            sharedPref.getString("phone3", "")
        ).filter { !it.isNullOrEmpty() }

        if (phones.isEmpty()) return

        if (ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                activity,
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                ),
                1
            )
            return
        }

        fusedLocationClient.getCurrentLocation(
            com.google.android.gms.location.Priority.PRIORITY_HIGH_ACCURACY,
            null
        ).addOnSuccessListener { location ->

            if (location != null) {

                val message = """
🚨 EMERGENCY ALERT!
I need help immediately.
My Location:
https://maps.google.com/?q=${location.latitude},${location.longitude}
                """.trimIndent()

                phones.forEachIndexed { index, phone ->

                    android.os.Handler(context.mainLooper).postDelayed({

                        try {
                            val url =
                                "https://wa.me/$phone?text=${Uri.encode(message)}"

                            val intent = Intent(Intent.ACTION_VIEW)
                            intent.data = Uri.parse(url)
                            intent.setPackage("com.whatsapp")
                            context.startActivity(intent)

                        } catch (_: Exception) {}

                    }, (index * 1500).toLong())
                }
            }
        }
    }

    // ---------------- SAFE MODE SHAKE DETECTION ----------------
    val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    DisposableEffect(Unit) {
        val shakeListener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                event ?: return

                val acceleration = sqrt(
                    event.values[0] * event.values[0] +
                            event.values[1] * event.values[1] +
                            event.values[2] * event.values[2]
                )

                if (safeModeEnabled && acceleration > 22 && !showCountdown) {
                    showCountdown = true
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }

        sensorManager.registerListener(
            shakeListener,
            accelerometer,
            SensorManager.SENSOR_DELAY_NORMAL
        )

        onDispose { sensorManager.unregisterListener(shakeListener) }
    }

    // ---------------- COUNTDOWN ----------------
    LaunchedEffect(showCountdown) {
        if (showCountdown) {
            countdown = 5
            while (countdown > 0) {
                delay(1000)
                countdown--
            }
            showCountdown = false
            triggerSOS()
        }
    }

    // ---------------- VOICE AI ----------------
    val speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context)
    val speechIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(
            RecognizerIntent.EXTRA_LANGUAGE_MODEL,
            RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
        )
        putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-US")
    }

    LaunchedEffect(Unit) {
        if (ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            speechRecognizer.startListening(speechIntent)
        } else {
            ActivityCompat.requestPermissions(
                activity,
                arrayOf(Manifest.permission.RECORD_AUDIO),
                200
            )
        }
    }

    DisposableEffect(Unit) {
        val listener = object : RecognitionListener {

            override fun onResults(results: android.os.Bundle?) {
                val matches =
                    results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)

                matches?.forEach {
                    if (it.lowercase().contains("help")) {
                        triggerSOS()
                    }
                }

                if (isListening) {
                    speechRecognizer.startListening(speechIntent)
                }
            }

            override fun onError(error: Int) {
                if (isListening) {
                    speechRecognizer.startListening(speechIntent)
                }
            }

            override fun onReadyForSpeech(params: android.os.Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onPartialResults(partialResults: android.os.Bundle?) {}
            override fun onEvent(eventType: Int, params: android.os.Bundle?) {}
        }

        speechRecognizer.setRecognitionListener(listener)
        onDispose { speechRecognizer.destroy() }
    }

    // ---------------- UI ----------------
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val scale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF0F0C29),
                        Color(0xFF302B63),
                        Color(0xFF24243E)
                    )
                )
            )
    ) {

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                "SHEild",
                color = Color.White,
                fontSize = 30.sp,
                fontWeight = FontWeight.ExtraBold
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .background(
                            if (isListening) Color.Green else Color.Red,
                            CircleShape
                        )
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    if (isListening) "AI Protection Active" else "AI Disabled",
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = 12.sp
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Safe Mode", color = Color.White)
                Spacer(modifier = Modifier.width(8.dp))
                Switch(
                    checked = safeModeEnabled,
                    onCheckedChange = { safeModeEnabled = it }
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            Box(contentAlignment = Alignment.Center) {

                Box(
                    modifier = Modifier
                        .size(240.dp)
                        .scale(scale)
                        .background(
                            Color(0xFFFF1744).copy(alpha = 0.35f),
                            CircleShape
                        )
                )

                Surface(
                    onClick = { triggerSOS() },
                    modifier = Modifier.size(180.dp),
                    shape = CircleShape,
                    color = Color(0xFFFF1744),
                    shadowElevation = 20.dp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            "SOS",
                            color = Color.White,
                            fontSize = 42.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            ActionCard("Quick Call", Icons.Default.Call) {
                val phone = sharedPref.getString("phone1", "")
                if (!phone.isNullOrEmpty()) {
                    context.startActivity(
                        Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            SmallActionCard("Contacts", Icons.Default.Settings) {
                navController.navigate("contacts")
            }

            Spacer(modifier = Modifier.height(12.dp))

            SmallActionCard("About", Icons.Default.Info) {
                navController.navigate("about")
            }

            Spacer(modifier = Modifier.height(32.dp))
        }

        if (showCountdown) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.85f)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {

                    Text(
                        "Unusual Movement Detected!",
                        color = Color.White,
                        fontSize = 18.sp
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    Text(
                        countdown.toString(),
                        color = Color.Red,
                        fontSize = 60.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    Button(onClick = { showCountdown = false }) {
                        Text("I'm Safe")
                    }
                }
            }
        }
    }
}

@Composable
fun ActionCard(title: String, icon: ImageVector, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(70.dp),
        shape = RoundedCornerShape(20.dp),
        color = Color.White.copy(alpha = 0.1f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = Color.Cyan)
            Spacer(modifier = Modifier.width(16.dp))
            Text(title, color = Color.White, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun SmallActionCard(title: String, icon: ImageVector, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(60.dp),
        shape = RoundedCornerShape(16.dp),
        color = Color.White.copy(alpha = 0.05f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f))
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = Color.White)
            Spacer(modifier = Modifier.width(8.dp))
            Text(title, color = Color.White)
        }
    }
}
