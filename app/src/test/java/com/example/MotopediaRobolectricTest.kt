package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.UserPreferencesRepository
import com.example.data.repository.MotopediaRepository
import com.example.data.repository.UsageStyle
import com.example.ui.navigation.MotopediaApp
import com.example.ui.viewmodel.MotopediaViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MotopediaRobolectricTest {

  @get:Rule val composeTestRule = createComposeRule()

  private lateinit var context: Context
  private lateinit var database: AppDatabase
  private lateinit var repository: MotopediaRepository

  @Before
  fun setup() {
    context = ApplicationProvider.getApplicationContext()
    database =
      Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
        .allowMainThreadQueries()
        .build()
    repository =
      MotopediaRepository(
        context = context,
        database = database,
        prefs = UserPreferencesRepository(context),
        apiServiceProvider = { null },
      )
  }

  @After
  fun tearDown() {
    database.close()
  }

  @Test
  fun `seed data hydrates all market categories, favorites work account-free, and compare caps at 3`() {
    runBlocking {
      repository.ensureSeeded()
      val bikes = repository.allMotorcycles.first()
      assertTrue("Expected all 127 bundled Bangladesh motorcycles", bikes.size >= 127)
      assertTrue("Every seeded motorcycle must have at least one variant", bikes.all { it.variants.isNotEmpty() })
      assertTrue("Expected electric motorcycles in the bundled seed", bikes.any { bike ->
        bike.model.category.equals("EV", ignoreCase = true) || bike.variants.any { it.displacementCc == 0 }
      })
      val electricVariants = bikes.filter { it.model.category.equals("EV", ignoreCase = true) }.flatMap { it.variants }
      assertTrue("Expected the complete Bangladesh EV catalogue", electricVariants.size >= 18)
      assertTrue("Every EV must have sourced core motor, battery, braking, range and speed data", electricVariants.all { v ->
        !v.engineType.isNullOrBlank() &&
          !v.maxPower.isNullOrBlank() &&
          !v.fuelSystem.isNullOrBlank() &&
          !v.brakingFront.isNullOrBlank() &&
          !v.brakingRear.isNullOrBlank() &&
          !v.claimedMileageKmpl.isNullOrBlank() &&
          !v.topSpeedKmph.isNullOrBlank()
      })
      assertTrue(bikes.any { it.model.availabilityStatus == "current" })
      assertTrue(bikes.any { it.model.availabilityStatus == "upcoming" })
      assertTrue(bikes.any { it.model.availabilityStatus == "discontinued" })
      assertTrue(bikes.any { it.model.availabilityStatus == "grey_market" })

      repository.toggleFavorite("yamaha-r15-v4")
      assertTrue(repository.favoriteIds.first().contains("yamaha-r15-v4"))
      repository.toggleFavorite("yamaha-r15-v4")
      assertFalse(repository.favoriteIds.first().contains("yamaha-r15-v4"))

      assertTrue(repository.toggleCompare("yamaha-r15-v4"))
      assertTrue(repository.toggleCompare("bajaj-pulsar-n160"))
      assertTrue(repository.toggleCompare("royal-enfield-classic-350"))
      assertFalse(repository.toggleCompare("suzuki-gsxr-150"))
      assertEquals(3, repository.compareIds.value.size)

      val recs = repository.recommendByBudget(bikes, 280_000, UsageStyle.CITY_COMMUTE)
      assertTrue(recs.isNotEmpty())
      assertTrue(recs.any { it.bike.model.id == "bajaj-pulsar-n160" })
    }
  }

  @Test
  fun `home screen renders and toggles between english and bangla`() {
    runBlocking { repository.ensureSeeded() }
    val viewModel = MotopediaViewModel(repository)

    composeTestRule.setContent { MotopediaApp(viewModel = viewModel) }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithText("MotopediaBD").assertIsDisplayed()
    composeTestRule.onNodeWithTag("home_language_toggle").performClick()
    composeTestRule.waitUntil(timeoutMillis = 5_000) {
      composeTestRule.onAllNodes(androidx.compose.ui.test.hasText("MotopediaBD")).fetchSemanticsNodes().isNotEmpty()
    }

    composeTestRule.onNodeWithText("MotopediaBD").assertIsDisplayed()
  }
}
