package com.yugentech.quill.ui.about.attributions.components



internal class Library(val name: String, val author: String, val license: String, val url: String)

private const val APACHE_2 = "Apache License 2.0"

/** The code Quill is built on. Shown in groups, one for each licence. */
internal val Libraries = listOf(
    Library("Kotlin", "JetBrains", APACHE_2, "https://kotlinlang.org/"),
    Library("Jetpack Compose", "Google", APACHE_2, "https://developer.android.com/jetpack/compose"),
    Library("Material Design 3", "Google", APACHE_2, "https://m3.material.io/"),
    Library("Backdrop", "Kyant", APACHE_2, "https://github.com/Kyant0/AndroidLiquidGlass"),
    Library("Haze", "Chris Banes", APACHE_2, "https://github.com/chrisbanes/haze"),
    Library("Lottie for Compose", "Airbnb", APACHE_2, "https://github.com/airbnb/lottie-android"),
    Library("Reorderable", "Calvin Liang", APACHE_2, "https://github.com/Calvin-LL/Reorderable"),
    Library("Coil", "Coil Contributors", APACHE_2, "https://coil-kt.github.io/coil/"),
    Library("Coroutines", "JetBrains", APACHE_2, "https://github.com/Kotlin/kotlinx.coroutines"),
    Library("Kotlinx Serialization", "JetBrains", APACHE_2, "https://github.com/Kotlin/kotlinx.serialization"),
    Library("Ktor Client", "JetBrains", APACHE_2, "https://ktor.io/"),
    Library("Room", "Android Jetpack", APACHE_2, "https://developer.android.com/training/data-storage/room"),
    Library("DataStore", "Android Jetpack", APACHE_2, "https://developer.android.com/topic/libraries/architecture/datastore"),
    Library("WorkManager", "Android Jetpack", APACHE_2, "https://developer.android.com/topic/libraries/architecture/workmanager"),
    Library("WebKit", "Android Jetpack", APACHE_2, "https://developer.android.com/reference/androidx/webkit/package-summary"),
    Library("Media3", "Android Jetpack", APACHE_2, "https://developer.android.com/media/media3"),
    Library("Koin", "InsertKoinIO", APACHE_2, "https://insert-koin.io/"),
    Library("Firebase", "Google", APACHE_2, "https://firebase.google.com/"),
    Library("Timber", "Jake Wharton", APACHE_2, "https://github.com/JakeWharton/timber"),
    Library("Readium", "Readium Foundation", "BSD 3-Clause License", "https://github.com/readium/kotlin-toolkit"),
    Library("ONNX Runtime", "Microsoft", "MIT License", "https://github.com/microsoft/onnxruntime"),
    Library(
        "Google Play Billing",
        "Google",
        "Android Software Development Kit License",
        "https://developer.android.com/google/play/billing"
    )
)
