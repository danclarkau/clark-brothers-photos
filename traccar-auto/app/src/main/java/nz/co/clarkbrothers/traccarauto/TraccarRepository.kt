package nz.co.clarkbrothers.traccarauto

import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

data class DeviceWithPosition(
    val device: Device,
    val position: Position?,
)

class TraccarRepository(baseUrl: String) {

    private val api: TraccarApi = Retrofit.Builder()
        .baseUrl(if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/")
        .addConverterFactory(GsonConverterFactory.create())
        .client(
            OkHttpClient.Builder()
                .addInterceptor(HttpLoggingInterceptor().apply {
                    level = HttpLoggingInterceptor.Level.BASIC
                })
                .build()
        )
        .build()
        .create(TraccarApi::class.java)

    suspend fun fetchAll(token: String): List<DeviceWithPosition> {
        val auth = "Bearer $token"
        val devices = api.getDevices(auth)
        val positions = api.getPositions(auth).associateBy { it.deviceId }
        return devices.map { DeviceWithPosition(it, positions[it.id]) }
    }
}
