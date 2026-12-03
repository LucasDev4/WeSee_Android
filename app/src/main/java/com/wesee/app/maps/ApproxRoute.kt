package com.wesee.app.maps

import com.google.android.gms.maps.model.LatLng
import com.wesee.app.R
import com.wesee.app.location.distanceMeters
import com.wesee.app.network.RouteData
import com.wesee.app.network.RouteStepInfo
import com.wesee.app.settings.tr
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Rota de REFERÊNCIA em linha reta, usada só quando o servidor de rotas (OSRM, via backend) está indisponível ou ainda não
 * foi habilitado para pedestres. Dá à pessoa o que dá para saber com certeza: a distância até o destino, um tempo
 * estimado a pé e a direção da bússola. NÃO segue ruas, calçadas nem travessias: a tela a desenha tracejada, em cor de
 * alerta, e mostra um aviso próprio. Nada aqui é apresentado como rota a pé de verdade ([RouteData.walking] = false).
 */
object ApproxRoute {
    /** Marca o trecho sintético; [com.wesee.app.network.localizedInstruction] usa a frase já traduzida em [RouteStepInfo.instruction]. */
    const val STEP_TYPE = "approximate"

    /** Velocidade média de caminhada usada na estimativa de tempo (~4,5 km/h). */
    private const val WALKING_SPEED_MPS = 1.25

    fun build(origin: LatLng, destination: LatLng, reason: String?): RouteData {
        val meters = distanceMeters(origin, destination).roundToInt()
        val seconds = (meters / WALKING_SPEED_MPS).roundToInt()
        val direction = tr(compassName(bearingDegrees(origin, destination)))
        val step = RouteStepInfo(
            instruction = tr(R.string.route_approx_step, direction, formatDistance(meters)),
            streetName = null, distanceMeters = meters, location = origin,
            maneuverType = STEP_TYPE, maneuverModifier = null,
        )
        return RouteData(
            points = listOf(origin, destination), distanceMeters = meters, durationSeconds = seconds, steps = listOf(step),
            walking = false, warning = null, safetyNotice = null, attribution = null,
            approximate = true, fallbackReason = reason,
        )
    }

    /** Rumo inicial (0..360, 0 = norte, 90 = leste) do ponto [from] ao ponto [to]. */
    fun bearingDegrees(from: LatLng, to: LatLng): Double {
        val lat1 = Math.toRadians(from.latitude)
        val lat2 = Math.toRadians(to.latitude)
        val dLon = Math.toRadians(to.longitude - from.longitude)
        val y = sin(dLon) * cos(lat2)
        val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLon)
        return (Math.toDegrees(atan2(y, x)) + 360.0) % 360.0
    }

    /** Uma das 8 direções da bússola (cada uma cobre 45°, centrada no seu ponto). */
    fun compassName(bearing: Double): Int {
        val names = intArrayOf(
            R.string.compass_n, R.string.compass_ne, R.string.compass_e, R.string.compass_se,
            R.string.compass_s, R.string.compass_sw, R.string.compass_w, R.string.compass_nw,
        )
        return names[(((bearing + 22.5) % 360.0) / 45.0).toInt().coerceIn(0, 7)]
    }
}
