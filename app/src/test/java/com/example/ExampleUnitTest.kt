package com.example

import com.example.data.LocationEntry
import com.example.ui.screens.sharePayload
import com.example.ui.isUsableImportedTitle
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
}
