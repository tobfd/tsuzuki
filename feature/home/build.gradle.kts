plugins {
    alias(libs.plugins.tsuzuki.android.feature)
}

android {
    namespace = "com.tobfd.tsuzuki.feature.home"

    // Compose UI tests on Robolectric need the merged resources.
    testOptions.unitTests.isIncludeAndroidResources = true
}

dependencies {
    androidTestImplementation(project(":core:testing"))
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.robolectric)
}
