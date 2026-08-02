package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.room.Room
import com.example.data.AppDatabase
import com.example.data.LocationEntry
import com.example.data.LocationRepository
import com.example.ui.PinBookViewModel
import com.example.ui.screens.buildOpenWithIntent
import com.example.ui.screens.buildShareIntent
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ExampleRobolectricTest {

  @Test
  fun `location intents use geo coordinates for external apps`() {
    val location = LocationEntry(
      label = "Client office",
      category = "Office",
      uri = "https://maps.google.com",
      latitude = 17.4894729,
      longitude = 78.5372689
    )

    val openIntent = buildOpenWithIntent(location)
    assertEquals(android.content.Intent.ACTION_VIEW, openIntent.action)
    assertEquals("geo:17.4894729,78.5372689?q=17.4894729,78.5372689(Client%20office)", openIntent.dataString)

    val shareIntent = buildShareIntent(location)
    assertEquals(android.content.Intent.ACTION_SEND, shareIntent.action)
    assertEquals("text/plain", shareIntent.type)
    assertEquals("geo:17.4894729,78.5372689?q=17.4894729,78.5372689(Client%20office)", shareIntent.getStringExtra(android.content.Intent.EXTRA_TEXT))
    assertEquals("Client office", shareIntent.getStringExtra(android.content.Intent.EXTRA_TITLE))
  }

  @Test
  fun `geo share keeps label empty and extracts coordinates`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
      .allowMainThreadQueries()
      .build()

    try {
      val parsed = PinBookViewModel(LocationRepository(database.locationDao())).parseUri(
        "  geo:17.4894729,78.5372689?q=17.4894729,78.5372689  ",
        context
      )

      assertEquals("", parsed.title)
      assertEquals(17.4894729, parsed.latitude!!, 0.0000001)
      assertEquals(78.5372689, parsed.longitude!!, 0.0000001)
    } finally {
      database.close()
    }
  }

  @Test
  fun `room saves and searches a location`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
      .allowMainThreadQueries()
      .build()

    try {
      val dao = database.locationDao()
      dao.insertLocation(LocationEntry(label = "Coffee House", category = "Other", uri = "geo:1,2", notes = "Meet Sam"))

      val matches = dao.searchLocations("Sam").first()
      assertEquals(1, matches.size)
      assertEquals("Coffee House", matches.single().label)
    } finally {
      database.close()
    }
  }
}
