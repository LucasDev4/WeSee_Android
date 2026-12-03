package com.wesee.app.network

import com.google.android.gms.maps.model.LatLng

/**
 * Modelos de endereço, rota e localização compartilhada. Refletem os DTOs do backend (/api/geocoding, /api/routes,
 * /api/responsavel/pcds/{id}/localizacao): o app nunca vê o formato original do Nominatim/OSRM.
 * As coordenadas já chegam como (latitude, longitude): a inversão lon/lat do OSRM é feita no backend.
 */

/** Resultado de pesquisa de destino. */
data class GeoPlace(
    val name: String, val displayName: String, val latLng: LatLng,
    val suburb: String?, val city: String?, val state: String?,
) {
    val title: String get() = name.ifBlank { displayName }
    val subtitle: String get() = listOfNotNull(suburb, city, state).joinToString(", ").ifBlank { displayName }
}

data class PlaceSearch(val places: List<GeoPlace>, val attribution: String)

/** Endereço aproximado de uma coordenada (geocodificação reversa). */
data class AddressInfo(val shortAddress: String?, val displayName: String?, val city: String?, val state: String?) {
    /** Texto para exibir: endereço curto ("Rua X, 123 - Bairro") ou, na falta dele, o endereço completo. */
    val label: String? get() = shortAddress ?: displayName
}

/** [instruction] é a tradução da manobra feita pelo backend; null quando o OSRM não deu informação suficiente. */
data class RouteStepInfo(val instruction: String?, val streetName: String?, val distanceMeters: Int, val location: LatLng?,
    val maneuverType: String? = null, val maneuverModifier: String? = null,
)

/**
 * Rota calculada. [walking] = false significa que o servidor NÃO está confirmado como pedestre: a tela deve mostrar
 * [warning]. [safetyNotice] lembra que a rota não garante acessibilidade nem segurança.
 *
 * [approximate] = true: o servidor de rotas não respondeu e o app montou uma referência em LINHA RETA (distância, tempo
 * estimado e direção da bússola). Ela NÃO segue ruas nem calçadas; a tela mostra um aviso próprio. [fallbackReason] é o
 * motivo informado pelo servidor (para a pessoa/responsável entender por que não há rota pelas ruas).
 */
data class RouteData(
    val points: List<LatLng>, val distanceMeters: Int, val durationSeconds: Int, val steps: List<RouteStepInfo>,
    val walking: Boolean, val warning: String?, val safetyNotice: String?, val attribution: String?,
    val approximate: Boolean = false, val fallbackReason: String? = null,
)

/**
 * Status do aparelho do PCD, como o responsável o recebe. [connected] = o app enviou dados há pouco (decidido pelo servidor);
 * os demais campos são o ÚLTIMO valor informado. [batteryPercent]/[charging] null = o aparelho não informou.
 */
data class PcdStatusInfo(
    val batteryPercent: Int?, val charging: Boolean?, val aiActive: Boolean, val locationActive: Boolean,
    val connected: Boolean, val ageSeconds: Long,
)

/** Última localização do PCD, como o responsável a recebe. [ageSeconds] é calculada no servidor. */
data class SharedLocation(val latLng: LatLng, val accuracyMeters: Double?, val updatedAtIso: String?, val ageSeconds: Long)
