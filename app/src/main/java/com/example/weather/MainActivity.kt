package com.example.weather

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.location.Location
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import com.example.weather.ui.theme.WeatherTheme
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.*
import org.json.JSONObject
import java.net.URL

class MainActivity : ComponentActivity() {

    private lateinit var fusedLocationClient: FusedLocationProviderClient

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        setContent {
            WeatherTheme {
                WeatherScreen(fusedLocationClient, this)
            }
        }
    }
}

@Composable
fun WeatherScreen(
    fusedLocationClient: FusedLocationProviderClient,
    activity: ComponentActivity
) {
    var temperature by remember { mutableStateOf("--") }
    var condition by remember { mutableStateOf("Fetching weather...") }
    var city by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(true) }

    // permission launcher
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            getLocationWeather(fusedLocationClient) { cityName, temp, desc ->
                city = cityName
                temperature = temp
                condition = desc
                isLoading = false
            }
        } else {
            condition = "❌ Location permission denied"
            isLoading = false
        }
    }

    // request permission automatically when launched
    LaunchedEffect(Unit) {
        locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
    }

    // choose emoji based on condition
    val icon = when {
        condition.contains("clear", true) -> "☀️"
        condition.contains("cloud", true) -> "☁️"
        condition.contains("rain", true) -> "🌧️"
        condition.contains("snow", true) -> "❄️"
        condition.contains("storm", true) -> "⛈️"
        condition.contains("mist", true) -> "🌫️"
        else -> "🌤️"
    }

    val gradientColors = when {
        condition.contains("clear", true) -> listOf(Color(0xFF4FC3F7), Color(0xFF0288D1))
        condition.contains("cloud", true) -> listOf(Color(0xFF90A4AE), Color(0xFF607D8B))
        condition.contains("rain", true) -> listOf(Color(0xFF4FC3F7), Color(0xFF0D47A1))
        condition.contains("snow", true) -> listOf(Color(0xFFE1F5FE), Color(0xFF81D4FA))
        else -> listOf(Color(0xFF81D4FA), Color(0xFF1565C0))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(gradientColors))
            .padding(20.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxSize()
        ) {
            Text(
                text = "Weather",
                color = Color.White,
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            if (isLoading) {
                CircularProgressIndicator(color = Color.White)
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(text = icon, fontSize = 90.sp, modifier = Modifier.padding(bottom = 8.dp))
                    Text(
                        text = "$temperature°C",
                        fontSize = 72.sp,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = condition,
                        fontSize = 22.sp,
                        color = Color.White,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    if (city.isNotEmpty()) {
                        Text(
                            text = "📍 Weather in $city",
                            fontSize = 20.sp,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

@SuppressLint("MissingPermission")
fun getLocationWeather(
    fusedLocationClient: FusedLocationProviderClient,
    onResult: (String, String, String) -> Unit
) {
    fusedLocationClient.lastLocation.addOnSuccessListener { location: Location? ->
        if (location != null) {
            fetchWeatherByLocation(location.latitude, location.longitude, onResult)
        } else {
            onResult("Unknown", "--", "Location not found")
        }
    }
}

fun fetchWeatherByLocation(
    lat: Double,
    lon: Double,
    onResult: (String, String, String) -> Unit
) {
    val apiKey = "a8158de15e163555c50938aaa8244a02"
    val url =
        "https://api.openweathermap.org/data/2.5/weather?lat=$lat&lon=$lon&appid=$apiKey&units=metric"

    CoroutineScope(Dispatchers.IO).launch {
        try {
            val response = URL(url).readText()
            val jsonObj = JSONObject(response)
            val main = jsonObj.getJSONObject("main")
            val weather = jsonObj.getJSONArray("weather").getJSONObject(0)
            val city = jsonObj.getString("name")
            val temp = main.getString("temp")
            val desc = weather.getString("description").replaceFirstChar { it.uppercase() }

            withContext(Dispatchers.Main) {
                onResult(city, temp, desc)
            }
        } catch (e: Exception) {
            Log.e("WeatherApp", "Error fetching data", e)
            withContext(Dispatchers.Main) {
                onResult("Error", "--", "Unable to fetch weather")
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun WeatherPreview() {
    WeatherTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color(0xFF4FC3F7), Color(0xFF0288D1)))),
            contentAlignment = Alignment.Center
        ) {
            Text("🌤️ Weather in Bangalore — 28°C", color = Color.White, fontSize = 24.sp)
        }
    }
}
