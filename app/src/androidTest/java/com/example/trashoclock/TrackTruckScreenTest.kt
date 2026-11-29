package com.example.trashoclock

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.trashoclock.data.CollectionPoint
import com.example.trashoclock.data.Eta
import com.example.trashoclock.ui.home.UserAddress
import com.example.trashoclock.ui.main.BottomNavBar
import com.example.trashoclock.ui.main.Tab
import com.example.trashoclock.ui.track.PointsState
import com.example.trashoclock.ui.track.TrackTruckContent
import com.example.trashoclock.ui.track.TrackTruckUiState
import com.example.trashoclock.ui.track.TruckStatus
import com.example.trashoclock.ui.theme.TrashOClockTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Date

/** Track Truck's layout for fixed states; no Firebase or GPS needed. */
@RunWith(AndroidJUnit4::class)
class TrackTruckScreenTest {
    @get:Rule val rule = createComposeRule()

    private val points = listOf(
        CollectionPoint("BA_1", "Collection Point A", "Placeholder address A", 16.4119, 120.5960, 1),
        CollectionPoint("BA_2", "Collection Point B", "Placeholder address B", 16.4137, 120.5978, 2),
        CollectionPoint("BA_3", "Collection Point C", "Placeholder address C", 16.4155, 120.5996, 3),
    )
    private val base = TrackTruckUiState(
        address = UserAddress("45 Rd. Cornelia St.", "Baguio", "Benguet"),
        barangayId = "BA",
        points = PointsState.Loaded(points),
    )

    private fun show(
        state: TrackTruckUiState,
        isConnected: Boolean = true,
        onBack: () -> Unit = {},
        onDriverModeChange: (Boolean) -> Unit = {},
    ) = rule.setContent {
        TrashOClockTheme {
            Box(Modifier.fillMaxSize()) {
                TrackTruckContent(
                    state = state,
                    contentPadding = PaddingValues(bottom = 80.dp),
                    isConnected = isConnected,
                    showMyLocation = false,
                    onBack = onBack,
                    onOpenSettings = {},
                    onDriverModeChange = onDriverModeChange,
                )
                BottomNavBar(selected = Tab.Track, onSelect = {}, modifier = Modifier.align(Alignment.BottomCenter))
            }
        }
    }

    @Test
    fun onlineShowsLiveEta() {
        val eta = Eta(points[1], distanceMeters = 803.0, minutes = 4, arrivingNow = false)
        show(base.copy(truck = TruckStatus.Online(16.4080, 120.5940, eta)))
        rule.onNodeWithText("Live").assertExists()
        rule.onNodeWithText("4 mins").assertExists()
        rule.onNodeWithText("(800 m)").assertExists()
        rule.onNodeWithText("The garbage truck is on its way to the nearest collection point.").assertExists()
        rule.onNodeWithText("Next stop: Collection Point B").assertExists()
        rule.onNodeWithContentDescription("Re-center on truck").assertExists()
    }

    @Test
    fun arrivingNowUnder50m() {
        val eta = Eta(points[0], distanceMeters = 32.0, minutes = 0, arrivingNow = true)
        show(base.copy(truck = TruckStatus.Online(16.4117, 120.5959, eta)))
        rule.onNodeWithText("Arriving now").assertExists()
    }

    @Test
    fun offlineHidesTruckAndShowsLastSeen() {
        show(base.copy(truck = TruckStatus.Offline(Date())))
        rule.onNodeWithText("Offline").assertExists()
        rule.onNodeWithText("Truck offline").assertExists()
        rule.onNodeWithText("Last seen: Today", substring = true).assertExists()
        rule.onNodeWithContentDescription("Re-center on truck").assertDoesNotExist()
    }

    @Test
    fun explainsMissingTruckPointsAndInternet() {
        show(base.copy(points = PointsState.Loaded(emptyList()), truck = TruckStatus.NoTruck))
        rule.onNodeWithText("No garbage truck has been set up for your barangay yet.").assertExists()
        rule.onNodeWithText("No collection points for your barangay yet.").assertExists()
    }

    @Test
    fun noInternetNotice() {
        show(base.copy(truck = TruckStatus.Offline(null)), isConnected = false)
        rule.onNodeWithText("No internet connection", substring = true).assertExists()
    }

    @Test
    fun driverModeOnlyForDrivers() {
        show(base.copy(truck = TruckStatus.Offline(null)))
        rule.onNodeWithText("Driver Mode").assertDoesNotExist()
    }

    @Test
    fun driverModeToggleAndBackButton() {
        var driverMode: Boolean? = null
        var back = false
        show(
            base.copy(isDriver = true, truck = TruckStatus.Offline(null)),
            onBack = { back = true },
            onDriverModeChange = { driverMode = it },
        )
        rule.onNodeWithText("Driver Mode").assertExists()
        rule.onNodeWithText("Turn on to share your location as the truck").assertExists()
        rule.onNodeWithContentDescription("Back to Home").performClick()
        assertEquals(true, back)
        rule.onNode(isToggleable()).performClick()
        assertEquals(true, driverMode)
    }
}
