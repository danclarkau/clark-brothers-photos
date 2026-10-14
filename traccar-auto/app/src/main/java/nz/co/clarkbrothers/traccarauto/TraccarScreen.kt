package nz.co.clarkbrothers.traccarauto

import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.model.Action
import androidx.car.app.model.CarColor
import androidx.car.app.model.CarIcon
import androidx.car.app.model.CarLocation
import androidx.car.app.model.ItemList
import androidx.car.app.model.Metadata
import androidx.car.app.model.Place
import androidx.car.app.model.PlaceListMapTemplate
import androidx.car.app.model.PlaceMarker
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import androidx.core.graphics.drawable.IconCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

private const val REFRESH_INTERVAL_MS = 30_000L
private val ISO_FMT = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSXXX", Locale.US).also {
    it.timeZone = TimeZone.getTimeZone("UTC")
}
private val DISPLAY_FMT = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

class TraccarScreen(carContext: CarContext) : Screen(carContext) {

    private val scope = CoroutineScope(Dispatchers.Main + Job())
    private var items: List<DeviceWithPosition> = emptyList()
    private var errorMsg: String? = null
    private var repo: TraccarRepository? = null

    init {
        startPolling()
    }

    private fun startPolling() {
        scope.launch {
            while (true) {
                refresh()
                delay(REFRESH_INTERVAL_MS)
            }
        }
    }

    private suspend fun refresh() {
        val url = Prefs.serverUrl(carContext)
        val token = Prefs.bearerToken(carContext)

        if (url.isNullOrBlank() || token.isNullOrBlank()) {
            errorMsg = carContext.getString(R.string.error_no_config)
            items = emptyList()
            invalidate()
            return
        }

        if (repo == null) {
            repo = TraccarRepository(url)
        }

        runCatching { repo!!.fetchAll(token) }
            .onSuccess { result ->
                items = result
                errorMsg = null
            }
            .onFailure {
                errorMsg = carContext.getString(R.string.error_fetch_failed)
            }

        invalidate()
    }

    override fun onGetTemplate(): Template {
        val listBuilder = ItemList.Builder()

        if (items.isEmpty()) {
            listBuilder.setNoItemsMessage(
                errorMsg ?: carContext.getString(R.string.no_devices)
            )
        } else {
            items.forEach { dwp ->
                val pos = dwp.position
                val speedKmh = if (pos != null) pos.speed * 1.852 else 0.0  // knots → km/h
                val timeStr = pos?.fixTime?.let { parseTime(it) } ?: "--:--:--"

                val row = Row.Builder()
                    .setTitle(dwp.device.name)
                    .addText(
                        carContext.getString(R.string.speed_kmh, speedKmh)
                            + "  •  "
                            + carContext.getString(R.string.last_update, timeStr)
                    )

                if (pos != null) {
                    row.setMetadata(
                        Metadata.Builder()
                            .setPlace(
                                Place.Builder(CarLocation.create(pos.latitude, pos.longitude))
                                    .setMarker(
                                        PlaceMarker.Builder()
                                            .setColor(markerColor(speedKmh))
                                            .build()
                                    )
                                    .build()
                            )
                            .build()
                    )
                }

                listBuilder.addItem(row.build())
            }
        }

        return PlaceListMapTemplate.Builder()
            .setTitle(carContext.getString(R.string.app_name))
            .setHeaderAction(Action.APP_ICON)
            .setItemList(listBuilder.build())
            .build()
    }

    override fun onStop() {
        scope.cancel()
    }

    private fun parseTime(iso: String): String = runCatching {
        DISPLAY_FMT.format(ISO_FMT.parse(iso)!!)
    }.getOrDefault(iso)

    /** Green = stopped, yellow = slow, red = fast (>= 80 km/h) */
    private fun markerColor(kmh: Double): CarColor = when {
        kmh < 1.0  -> CarColor.GREEN
        kmh < 80.0 -> CarColor.YELLOW
        else       -> CarColor.RED
    }
}
