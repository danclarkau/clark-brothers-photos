package nz.co.clarkbrothers.traccarauto

import com.google.gson.annotations.SerializedName
import retrofit2.http.GET
import retrofit2.http.Header

data class Device(
    val id: Int,
    val name: String,
    val status: String?,
)

data class Position(
    val id: Int,
    val deviceId: Int,
    val latitude: Double,
    val longitude: Double,
    val speed: Double,       // knots from Traccar
    @SerializedName("fixTime") val fixTime: String,
)

interface TraccarApi {
    @GET("api/devices")
    suspend fun getDevices(@Header("Authorization") auth: String): List<Device>

    @GET("api/positions")
    suspend fun getPositions(@Header("Authorization") auth: String): List<Position>
}
