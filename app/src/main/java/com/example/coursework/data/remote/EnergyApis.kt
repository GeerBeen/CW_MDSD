package com.example.coursework.data.remote

import com.example.coursework.data.remote.dto.GeocodingResponseDto
import com.example.coursework.data.remote.dto.HealthResponseDto
import com.example.coursework.data.remote.dto.OpenMeteoResponseDto
import com.example.coursework.data.remote.dto.SyncPayloadDto
import com.example.coursework.data.remote.dto.SyncResponseDto
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

interface OpenMeteoGeocodingApi {
    @GET("v1/search")
    suspend fun searchCity(
        @Query("name") name: String,
        @Query("count") count: Int = 1,
        @Query("language") language: String = "uk"
    ): GeocodingResponseDto
}

interface OpenMeteoForecastApi {
    @GET("v1/forecast")
    suspend fun getCurrentWeather(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("current") current: String = "temperature_2m,weather_code"
    ): OpenMeteoResponseDto
}

interface EnergyBackendApi {
    @GET("api/health")
    suspend fun health(): HealthResponseDto

    @POST("api/sync")
    suspend fun uploadSync(@Body payload: SyncPayloadDto): SyncResponseDto

    @GET("api/sync/{deviceId}")
    suspend fun downloadSync(@Path("deviceId") deviceId: String): SyncPayloadDto
}

object RetrofitClient {

    private val okHttp = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
        .build()

    val geocodingApi: OpenMeteoGeocodingApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://geocoding-api.open-meteo.com/")
            .client(okHttp)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(OpenMeteoGeocodingApi::class.java)
    }

    val forecastApi: OpenMeteoForecastApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.open-meteo.com/")
            .client(okHttp)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(OpenMeteoForecastApi::class.java)
    }

    fun backendApi(baseUrl: String): EnergyBackendApi {
        val normalized = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"
        return Retrofit.Builder()
            .baseUrl(normalized)
            .client(okHttp)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(EnergyBackendApi::class.java)
    }

    fun decodeWeatherCode(code: Int): String = when (code) {
        0 -> "Ясно"
        1, 2, 3 -> "Хмарно"
        45, 48 -> "Туман"
        51, 53, 55, 61, 63, 65 -> "Дощ"
        71, 73, 75, 77 -> "Сніг"
        80, 81, 82 -> "Злива"
        95, 96, 99 -> "Гроза"
        else -> "Мінлива хмарність"
    }

    fun buildEnergyTip(temperatureC: Double): String = when {
        temperatureC < 5.0 ->
            "Низька температура може збільшити витрати на обігрів та бойлер на 10–15%."
        temperatureC > 26.0 ->
            "Висока температура повітря — радимо оптимізувати роботу кондиціонера в пікові години."
        else ->
            "Комфортна температура повітря сприяє помірному енергоспоживанню без перевантаження мережі."
    }
}
