package com.example

import com.example.data.LocationEntry
import com.example.ui.screens.sharePayload
import com.example.ui.isUsableImportedTitle
import com.example.ui.extractCoordinates
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

/**
 * Example local unit test, which will execute on the development machine (host).
 *
 * See [testing documentation](http://d.android.com/tools/testing).
 */
class ExampleUnitTest {
  @Test
  fun location_entry_retains_saved_metadata() {
    val entry = LocationEntry(
      label = "Maya's Home",
      category = "Home",
      uri = "geo:12.9716,77.5946",
      address = "Bengaluru",
      city = "Bengaluru"
    )

    assertEquals("Maya's Home", entry.label)
    assertEquals("Bengaluru", entry.city)
    assertFalse(entry.isFavorite)
  }

  @Test
  fun share_payload_is_a_plain_geo_uri_for_coordinate_locations() {
    val payload = sharePayload(
      LocationEntry(
        label = "",
        category = "Office",
        uri = "https://maps.google.com",
        latitude = 17.4894729,
        longitude = 78.5372689
      )
    )

    assertEquals("geo:17.4894729,78.5372689?q=17.4894729,78.5372689", payload)
  }

  @Test
  fun address_like_google_maps_text_is_not_used_as_label() {
    assertFalse(isUsableImportedTitle("H:no:- 36, SOFTY CUP N CONE, 136/28/1,"))
  }

  @Test
  fun coordinate_formats_are_extracted_consistently() {
    val cases = listOf(
      "geo:17.4894729,78.5372689?q=17.4894729,78.5372689",
      "https://www.google.com/maps/search/?api=1&query=17.4894729%2C78.5372689",
      "https://www.google.com/maps/@17.4894729,78.5372689,17z",
      "https://www.google.com/maps/data=!3d17.4894729!4d78.5372689"
    )

    cases.forEach { value ->
      val (latitude, longitude) = extractCoordinates(value)
      assertEquals(17.4894729, latitude!!, 0.0000001)
      assertEquals(78.5372689, longitude!!, 0.0000001)
    }
  }
}
