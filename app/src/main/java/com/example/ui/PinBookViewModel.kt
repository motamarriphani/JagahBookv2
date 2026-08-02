package com.example.ui

import android.content.Context
import android.location.Geocoder
import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.LocationEntry
import com.example.data.LocationRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLDecoder
import java.util.Locale

data class ParsedLocation(
    val title: String,
    val address: String,
    val city: String,
    val latitude: Double?,
    val longitude: Double?
)

internal fun isUsableImportedTitle(value: String): Boolean {
    if (value.length > 80 || value.startsWith("geo:", ignoreCase = true)) return false
    // Google Maps often shares an address before the link (for example
    // "H:no:- 36, ..."). Keep that text in Address, not the user label.
    if (value.contains(',') && value.any(Char::isDigit)) return false
    return !Regex("^-?\\d+(?:\\.\\d+)?\\s*,\\s*-?\\d+(?:\\.\\d+)?(?:\\?.*)?$").matches(value)
}

class PinBookViewModel(private val repository: LocationRepository) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery

    @OptIn(ExperimentalCoroutinesApi::class)
    val locations: StateFlow<List<LocationEntry>> = _searchQuery
        .flatMapLatest { query ->
            if (query.isBlank()) {
                repository.allLocations
            } else {
                repository.searchLocations(query)
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun addLocation(
        label: String,
        category: String,
        uri: String,
        notes: String = "",
        address: String = "",
        city: String = "",
        latitude: Double? = null,
        longitude: Double? = null
    ) {
        viewModelScope.launch {
            repository.insert(
                LocationEntry(
                    label = label,
                    category = category,
                    uri = uri,
                    notes = notes,
                    address = address,
                    city = city,
                    latitude = latitude,
                    longitude = longitude
                )
            )
        }
    }

    suspend fun parseUri(rawText: String, context: Context): ParsedLocation = withContext(Dispatchers.IO) {
        android.util.Log.d("PinBook", "Raw shared text: $rawText")
        val normalizedText = rawText.trim()
        var lat: Double? = null
        var lng: Double? = null
        var title: String = ""
        var addressLine: String = ""

        // Extract title/address lines from the raw text for fallback
        val lines = normalizedText.split('\n').map { it.trim() }.filter { it.isNotBlank() }
        val nonUrlLines = lines.filter {
            !it.contains("http://") && !it.contains("https://") && !it.startsWith("geo:", ignoreCase = true)
        }
        val candidateTitle = nonUrlLines.firstOrNull()
        if (candidateTitle != null && isUsableImportedTitle(candidateTitle)) {
            title = candidateTitle
            if (nonUrlLines.size > 1) {
                addressLine = nonUrlLines.drop(1).joinToString(", ")
            }
        } else if (nonUrlLines.isNotEmpty()) {
            addressLine = nonUrlLines.joinToString(", ")
        }

        // Try to parse geo: URI
        val geoMatch = Regex("geo:(-?\\d+\\.\\d+),(-?\\d+\\.\\d+)").find(rawText)
        val geoQueryMatch = Regex("[?&]q=(-?\\d+\\.\\d+),(-?\\d+\\.\\d+)").find(rawText)
        val geoLabelMatch = Regex("\\(([^)]+)\\)").find(rawText)

        if (normalizedText.startsWith("geo:", ignoreCase = true)) {
            if (geoQueryMatch != null) {
                lat = geoQueryMatch.groupValues[1].toDoubleOrNull()
                lng = geoQueryMatch.groupValues[2].toDoubleOrNull()
            } else if (geoMatch != null) {
                lat = geoMatch.groupValues[1].toDoubleOrNull()
                lng = geoMatch.groupValues[2].toDoubleOrNull()
            }
            if (geoLabelMatch != null) {
                try {
                    title = URLDecoder.decode(geoLabelMatch.groupValues[1].replace("+", " "), "UTF-8")
                } catch (e: Exception) {}
            }
        } else {
            val urlMatch = Regex("https?://[^\\s]+").find(normalizedText)
            val urlToParse = urlMatch?.value

            if (urlToParse != null) {
                val expandedUrl = expandGoogleMapsUrl(urlToParse) ?: urlToParse

                android.util.Log.d("PinBook", "Expanded URL: $expandedUrl")

                val placeMatch = Regex("/place/([^/]+)/").find(expandedUrl)
                if (placeMatch != null && (title.isBlank() || title.startsWith("https://"))) {
                    try {
                        val parsedTitle = URLDecoder.decode(placeMatch.groupValues[1].replace("+", " "), "UTF-8")
                        if (parsedTitle.isNotBlank()) title = parsedTitle
                    } catch (e: Exception) {}
                }

                val queryMatch = Regex("[?&](?:query|q)=(-?\\d+\\.\\d+)(?:,|%2C)(-?\\d+\\.\\d+)").find(expandedUrl)
                val atMatch = Regex("@(-?\\d+\\.\\d+)(?:,|%2C)(-?\\d+\\.\\d+)").find(expandedUrl)
                val d3Match = Regex("!3d(-?\\d+\\.\\d+)").find(expandedUrl)
                val d4Match = Regex("!4d(-?\\d+\\.\\d+)").find(expandedUrl)

                if (queryMatch != null) {
                    lat = queryMatch.groupValues[1].toDoubleOrNull()
                    lng = queryMatch.groupValues[2].toDoubleOrNull()
                } else if (atMatch != null) {
                    lat = atMatch.groupValues[1].toDoubleOrNull()
                    lng = atMatch.groupValues[2].toDoubleOrNull()
                } else if (d3Match != null && d4Match != null) {
                    lat = d3Match.groupValues[1].toDoubleOrNull()
                    lng = d4Match.groupValues[1].toDoubleOrNull()
                }
            }
        }

        var city: String = ""

        if (lat != null && lng != null) {
            try {
                val geocoder = Geocoder(context, Locale.getDefault())
                val addresses = geocoder.getFromLocation(lat, lng, 1)
                if (!addresses.isNullOrEmpty()) {
                    val addr = addresses[0]
                    val extractedAddressLine = addr.getAddressLine(0)
                    if (!extractedAddressLine.isNullOrBlank()) {
                        addressLine = extractedAddressLine
                    }
                    city = addr.locality ?: addr.subAdminArea ?: addr.adminArea ?: ""
                }
            } catch (e: Exception) {
                android.util.Log.w("PinBook", "Reverse geocoding failed", e)
            }
        }

        // Return original raw text if no title found and no mapping matched
        ParsedLocation(title, addressLine, city, lat, lng)
    }

    private fun expandGoogleMapsUrl(url: String): String? {
        var currentUrl = url
        val deadline = SystemClock.elapsedRealtime() + 8_000

        repeat(5) {
            if (SystemClock.elapsedRealtime() >= deadline || !isApprovedMapsUrl(currentUrl)) {
                return null
            }

            val connection = try {
                (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = false
                    connectTimeout = 3_000
                    readTimeout = 3_000
                    setRequestProperty("User-Agent", "PinBook/1.0")
                }
            } catch (e: Exception) {
                return null
            }

            try {
                if (connection.responseCode !in 300..399) return currentUrl
                val location = connection.getHeaderField("Location") ?: return currentUrl
                currentUrl = java.net.URI(currentUrl).resolve(location).toString()
            } catch (e: Exception) {
                return null
            } finally {
                connection.disconnect()
            }
        }

        return if (isApprovedMapsUrl(currentUrl)) currentUrl else null
    }

    private fun isApprovedMapsUrl(value: String): Boolean {
        return try {
            val uri = java.net.URI(value)
            val host = uri.host?.lowercase(Locale.ROOT)
            uri.scheme == "https" && host in setOf(
                "maps.app.goo.gl",
                "goo.gl",
                "maps.google.com",
                "www.google.com",
                "google.com"
            )
        } catch (e: Exception) {
            false
        }
    }

    fun updateLocation(location: LocationEntry) {
        viewModelScope.launch {
            repository.update(location)
        }
    }

    fun toggleFavorite(location: LocationEntry) {
        viewModelScope.launch {
            repository.update(location.copy(isFavorite = !location.isFavorite))
        }
    }

    fun deleteLocation(location: LocationEntry) {
        viewModelScope.launch {
            repository.delete(location)
        }
    }

    suspend fun getLocationById(id: Int): LocationEntry? {
        return repository.getLocationById(id)
    }
}

class PinBookViewModelFactory(private val repository: LocationRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(PinBookViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return PinBookViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
