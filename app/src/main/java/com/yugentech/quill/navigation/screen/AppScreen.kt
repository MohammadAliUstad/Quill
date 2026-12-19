package com.yugentech.quill.navigation.screen

import android.net.Uri
import androidx.navigation.NamedNavArgument
import androidx.navigation.NavType
import androidx.navigation.navArgument
import com.yugentech.quill.database.converter.AppJson
import com.yugentech.quill.database.model.Book
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

sealed class AppScreen(val route: String) {
    data object Onboarding : AppScreen("onboarding")
    data object OnboardingReplay : AppScreen("onboarding_replay")
    data object SignIn : AppScreen("sign_in")
    data object SignUp : AppScreen("sign_up")
    data object Main : AppScreen("main")
    /** Every book in one library category. */
    data object AllBooks : AppScreen("all_books") {
        const val ARG = "categoryName"
        const val ROUTE = "all_books/{$ARG}"

        // People name their own categories, so the name can hold a "/", "?" or "#". Navigation
        // decodes the argument itself
        fun createRoute(categoryName: String): String = "all_books/" + Uri.encode(categoryName)
    }
    /** A whole Discover shelf: New Arrivals or one subject, by its English name. */
    data object Shelf : AppScreen("shelf") {
        const val ARG = "shelf"
        const val ROUTE = "shelf/{$ARG}"
        fun createRoute(shelf: String): String =
            "shelf/" + URLEncoder.encode(shelf, StandardCharsets.UTF_8.toString())
    }
    data object Aira : AppScreen("aira")
    data object Queue : AppScreen("queue")
    data object Appearance : AppScreen("appearance")
    data object Language : AppScreen("language")
    data object ManageCategories : AppScreen("manageCategories") {
        const val ROUTE = "manageCategories?openAdd={openAdd}"
        val arguments = listOf(
            navArgument("openAdd") {
                type = NavType.BoolType
                defaultValue = false
            }
        )
    }
    data object Storage : AppScreen("storage")
    data object About : AppScreen("about")
    data object AboutAira : AppScreen("about_aira")
    data object MoreApps : AppScreen("more_apps")
    data object Licenses : AppScreen("licenses")
    data object WhatsNew : AppScreen("whats_new")
    data object Insights : AppScreen("insights")
    data object Subscriptions : AppScreen("subscriptions")
    data object HighlightsScreen : AppScreen("highlights")
    data object VisualsScreen : AppScreen("visuals")

    data object BookDetailsScreen : AppScreen("bookDetailsScreen") {

        const val ROUTE = "bookDetailsScreen?bookId={bookId}&bookJson={bookJson}"

        val arguments: List<NamedNavArgument> = listOf(
            navArgument("bookId") {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            },
            navArgument("bookJson") {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            }
        )

        fun createRoute(bookId: String): String {
            val encodedId = URLEncoder.encode(bookId, StandardCharsets.UTF_8.toString())
            return "bookDetailsScreen?bookId=$encodedId"
        }

        fun createRoute(book: Book): String {
            val json = AppJson.encodeToString(book)
            val encodedJson = URLEncoder.encode(json, StandardCharsets.UTF_8.toString())
            return "bookDetailsScreen?bookJson=$encodedJson"
        }
    }
}