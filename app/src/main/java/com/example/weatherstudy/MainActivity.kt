package com.example.weatherstudy

import android.os.Bundle
import android.util.Patterns
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.example.weatherstudy.analytics.AppAnalytics
import com.example.weatherstudy.data.CurrentWeather
import com.example.weatherstudy.data.GeoLocation
import com.example.weatherstudy.data.GeocodingResponse
import com.example.weatherstudy.data.WeatherApiFactory
import com.example.weatherstudy.data.WeatherResponse
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.util.Locale

class MainActivity : AppCompatActivity() {
    private lateinit var cityInput: EditText
    private lateinit var weatherButton: Button
    private lateinit var weatherStatus: TextView
    private lateinit var weatherResult: TextView
    private lateinit var emailInput: EditText
    private lateinit var passwordInput: EditText
    private lateinit var registerButton: Button
    private lateinit var loginButton: Button
    private lateinit var logoutButton: Button
    private lateinit var authStatus: TextView
    private lateinit var analyticsStatus: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        bindViews()
        setupWeather()
        setupFirebase()
        showAnalyticsStatus()
        AppAnalytics.track("main_screen_open")
    }

    private fun bindViews() {
        cityInput = findViewById(R.id.cityInput)
        weatherButton = findViewById(R.id.weatherButton)
        weatherStatus = findViewById(R.id.weatherStatus)
        weatherResult = findViewById(R.id.weatherResult)
        emailInput = findViewById(R.id.emailInput)
        passwordInput = findViewById(R.id.passwordInput)
        registerButton = findViewById(R.id.registerButton)
        loginButton = findViewById(R.id.loginButton)
        logoutButton = findViewById(R.id.logoutButton)
        authStatus = findViewById(R.id.authStatus)
        analyticsStatus = findViewById(R.id.analyticsStatus)
    }

    private fun setupWeather() {
        weatherButton.setOnClickListener { requestWeather() }
    }

    private fun requestWeather() {
        val city = cityInput.text.toString().trim()
        if (city.isEmpty()) {
            weatherStatus.text = "Введите название города."
            return
        }

        weatherButton.isEnabled = false
        weatherStatus.text = "Получаем данные о погоде..."
        weatherResult.text = ""
        AppAnalytics.track("weather_request_started")

        WeatherApiFactory.geocodingApi.searchCity(city).enqueue(object : Callback<GeocodingResponse> {
            override fun onResponse(
                call: Call<GeocodingResponse>,
                response: Response<GeocodingResponse>
            ) {
                val location = response.body()?.results?.firstOrNull()
                if (!response.isSuccessful || location == null) {
                    showWeatherError("Город не найден или сервер вернул ошибку.")
                    return
                }
                loadForecast(location)
            }

            override fun onFailure(call: Call<GeocodingResponse>, error: Throwable) {
                showWeatherError("Не удалось получить координаты: ${error.localizedMessage ?: "ошибка сети"}")
            }
        })
    }

    private fun loadForecast(location: GeoLocation) {
        WeatherApiFactory.forecastApi.getCurrentWeather(
            latitude = location.latitude,
            longitude = location.longitude
        ).enqueue(object : Callback<WeatherResponse> {
            override fun onResponse(
                call: Call<WeatherResponse>,
                response: Response<WeatherResponse>
            ) {
                val current = response.body()?.current
                if (!response.isSuccessful || current == null) {
                    showWeatherError("Не удалось получить погодные данные.")
                    return
                }
                showWeather(location, current)
            }

            override fun onFailure(call: Call<WeatherResponse>, error: Throwable) {
                showWeatherError("Ошибка запроса погоды: ${error.localizedMessage ?: "ошибка сети"}")
            }
        })
    }

    private fun showWeather(location: GeoLocation, weather: CurrentWeather) {
        weatherButton.isEnabled = true
        weatherStatus.text = "Погода получена успешно."
        val place = listOfNotNull(location.name, location.country).joinToString(", ")
        weatherResult.text = buildString {
            appendLine(place)
            appendLine("Состояние: ${weatherDescription(weather.weatherCode)}")
            appendLine("Температура: ${formatNumber(weather.temperature)} °C")
            appendLine("Ощущается как: ${formatNumber(weather.feelsLike)} °C")
            appendLine("Влажность: ${weather.humidity}%")
            append("Ветер: ${formatNumber(weather.windSpeed)} км/ч")
        }
        AppAnalytics.track("weather_request_success")
    }

    private fun showWeatherError(message: String) {
        weatherButton.isEnabled = true
        weatherStatus.text = message
        weatherResult.text = ""
        AppAnalytics.track("weather_request_error")
    }

    private fun formatNumber(value: Double): String = String.format(Locale.getDefault(), "%.1f", value)

    private fun weatherDescription(code: Int): String = when (code) {
        0 -> "Ясно"
        1 -> "Преимущественно ясно"
        2 -> "Переменная облачность"
        3 -> "Пасмурно"
        45, 48 -> "Туман"
        51, 53, 55 -> "Морось"
        56, 57 -> "Ледяная морось"
        61, 63, 65 -> "Дождь"
        66, 67 -> "Ледяной дождь"
        71, 73, 75 -> "Снег"
        77 -> "Снежные зёрна"
        80, 81, 82 -> "Ливень"
        85, 86 -> "Снегопад"
        95, 96, 99 -> "Гроза"
        else -> "Код погоды: $code"
    }

    private fun setupFirebase() {
        registerButton.setOnClickListener { registerUser() }
        loginButton.setOnClickListener { loginUser() }
        logoutButton.setOnClickListener { logoutUser() }
        refreshAuthState()
    }

    private fun firebaseAuthOrNull(): FirebaseAuth? {
        if (FirebaseApp.getApps(this).isEmpty()) {
            authStatus.text = "Firebase не подключён. Добавьте app/google-services.json и включите Email/Password в Firebase Console."
            return null
        }
        return FirebaseAuth.getInstance()
    }

    private fun readCredentials(): Pair<String, String>? {
        val email = emailInput.text.toString().trim()
        val password = passwordInput.text.toString()
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            authStatus.text = "Введите корректный адрес электронной почты."
            return null
        }
        if (password.length < 6) {
            authStatus.text = "Пароль должен содержать не менее 6 символов."
            return null
        }
        return email to password
    }

    private fun registerUser() {
        val auth = firebaseAuthOrNull() ?: return
        val credentials = readCredentials() ?: return
        authStatus.text = "Создаём аккаунт..."
        auth.createUserWithEmailAndPassword(credentials.first, credentials.second)
            .addOnCompleteListener(this) { task ->
                if (task.isSuccessful) {
                    authStatus.text = "Регистрация успешна: ${auth.currentUser?.email}"
                    AppAnalytics.track("firebase_registration_success")
                    refreshAuthState()
                } else {
                    authStatus.text = "Ошибка регистрации: ${task.exception?.localizedMessage ?: "неизвестная ошибка"}"
                    AppAnalytics.track("firebase_registration_error")
                }
            }
    }

    private fun loginUser() {
        val auth = firebaseAuthOrNull() ?: return
        val credentials = readCredentials() ?: return
        authStatus.text = "Выполняется вход..."
        auth.signInWithEmailAndPassword(credentials.first, credentials.second)
            .addOnCompleteListener(this) { task ->
                if (task.isSuccessful) {
                    authStatus.text = "Вход выполнен: ${auth.currentUser?.email}"
                    AppAnalytics.track("firebase_login_success")
                    refreshAuthState()
                } else {
                    authStatus.text = "Ошибка входа: ${task.exception?.localizedMessage ?: "неизвестная ошибка"}"
                    AppAnalytics.track("firebase_login_error")
                }
            }
    }

    private fun logoutUser() {
        val auth = firebaseAuthOrNull() ?: return
        auth.signOut()
        authStatus.text = "Вы вышли из аккаунта."
        AppAnalytics.track("firebase_logout")
        refreshAuthState()
    }

    private fun refreshAuthState() {
        if (FirebaseApp.getApps(this).isEmpty()) {
            logoutButton.visibility = View.GONE
            return
        }
        val user = FirebaseAuth.getInstance().currentUser
        if (user == null) {
            logoutButton.visibility = View.GONE
            authStatus.text = "Пользователь не авторизован. Можно зарегистрироваться или войти."
        } else {
            logoutButton.visibility = View.VISIBLE
            authStatus.text = "Вы вошли как ${user.email}"
        }
    }

    private fun showAnalyticsStatus() {
        analyticsStatus.text = if (AppAnalytics.enabled) {
            "AppMetrica SDK инициализирован. События отправляются."
        } else {
            "AppMetrica добавлена в проект. Для отправки событий укажите API-ключ в res/values/strings.xml."
        }
    }
}
