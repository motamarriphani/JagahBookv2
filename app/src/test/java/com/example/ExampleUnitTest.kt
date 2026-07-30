package com.example

import com.example.data.LocationEntry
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
}
