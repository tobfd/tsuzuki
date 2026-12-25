package com.tobfd.tsuzuki.feature.home

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeLeft
import com.tobfd.tsuzuki.core.common.AppError
import com.tobfd.tsuzuki.core.data.home.FeedScope
import com.tobfd.tsuzuki.core.designsystem.theme.TsuzukiTheme
import com.tobfd.tsuzuki.core.model.Activity
import com.tobfd.tsuzuki.core.model.UserLite
import com.tobfd.tsuzuki.core.testing.SampleData.listEntry
import java.time.Instant
import kotlinx.collections.immutable.persistentListOf
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xhdpi")
class HomePagesTest {

    @get:Rule
    val compose = createComposeRule()

    private val post = Activity.Text(
        id = 7,
        user = UserLite(9, "Fern", null),
        createdAt = Instant.EPOCH,
        likeCount = 0,
        isLiked = false,
        replyCount = 0,
        siteUrl = null,
        html = "A post in the feed"
    )
    private val loggedIn = HomeUiState(
        loaded = true,
        inProgress = persistentListOf(listEntry(1, title = "Frieren", progress = 18, total = 28)),
        feed = FeedUiState(activities = persistentListOf(post), isLoading = false)
    )
    private val calls = mutableListOf<String>()

    private fun show(state: HomeUiState) = compose.setContent {
        TsuzukiTheme {
            HomePages(
                state = state,
                actions = HomeActions(
                    onRefresh = { calls += "refresh" },
                    onRefreshFeed = { calls += "refreshFeed" },
                    onRetryFeed = { calls += "retry" },
                    onFeedScopeSelected = { calls += it.name }
                )
            )
        }
    }

    @Test
    fun overview_isShownFirst_withoutTheFeed() {
        show(loggedIn)

        compose.onNodeWithText("Overview").assertIsSelected()
        compose.onNodeWithText("Frieren").assertIsDisplayed()
        compose.onNodeWithText("A post in the feed").assertDoesNotExist()
    }

    @Test
    fun activityTab_showsTheToggleAndTheFeed() {
        show(loggedIn)

        compose.onNodeWithText("Activity").performClick()

        compose.onNodeWithText("Activity").assertIsSelected()
        compose.onNodeWithText("A post in the feed").assertIsDisplayed()
        compose.onNodeWithText("Global").performClick()
        assertEquals(listOf(FeedScope.Global.name), calls)
    }

    @Test
    fun swipingLeft_opensActivity() {
        show(loggedIn)

        compose.onRoot().performTouchInput { swipeLeft(startX = right * 0.9f, endX = right * 0.1f) }

        compose.onNodeWithText("Activity").assertIsSelected()
        compose.onNodeWithText("A post in the feed").assertIsDisplayed()
    }

    @Test
    fun pullToRefresh_onOverviewRefreshesEverything_onActivityTheFeedOnly() {
        show(loggedIn)
        compose.onRoot().performTouchInput { swipeDown(startY = height * 0.4f, endY = height * 0.9f) }
        compose.waitForIdle()
        assertEquals(listOf("refresh"), calls)

        compose.onNodeWithText("Activity").performClick()
        compose.onRoot().performTouchInput { swipeDown(startY = height * 0.4f, endY = height * 0.9f) }
        compose.waitForIdle()
        assertEquals(listOf("refresh", "refreshFeed"), calls)
    }

    @Test
    fun overview_withNothingToShow_saysWhyAndOffersRetry() {
        show(HomeUiState(loaded = true, feed = FeedUiState(isLoading = false, error = AppError.Offline)))

        compose.onNodeWithText("Retry").performClick()

        assertEquals(listOf("retry"), calls)
    }

    @Test
    fun guests_getOnePageWithoutTabs() {
        show(loggedIn.copy(isGuest = true, inProgress = persistentListOf(), feedScope = FeedScope.Global))

        compose.onNodeWithText("Overview").assertDoesNotExist()
        compose.onNodeWithText("Following").assertDoesNotExist()
        compose.onNodeWithText("A post in the feed").assertIsDisplayed()
    }
}
