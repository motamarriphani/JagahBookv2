package com.example

import com.example.data.LocationEntry
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LocationEntryRobolectricTest {

  @Test
  fun `location entries have independent favorite state`() {
    val saved = LocationEntry(label = "Library", category = "Other", uri = "geo:1,2")
    val favorite = saved.copy(isFavorite = true)

    assertEquals(false, saved.isFavorite)
    assertEquals(true, favorite.isFavorite)
  }
}
