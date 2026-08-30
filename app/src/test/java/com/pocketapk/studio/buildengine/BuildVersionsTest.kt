package com.pocketapk.studio.buildengine

import com.pocketapk.studio.core.common.AppConstants
import org.junit.Assert.assertTrue
import org.junit.Test

class BuildVersionsTest {

    @Test
    fun `version matrix is internally consistent`() {
        // AGP 8.7.x requires Gradle >= 8.9.
        val gradleMajor = AppConstants.Versions.GRADLE.substringBefore('.').toInt()
        val gradleMinor = AppConstants.Versions.GRADLE.substringAfter('.').toInt()
        assertTrue(gradleMajor >= 8)
        assertTrue(gradleMajor == 8 && gradleMinor >= 9 || gradleMajor > 8)

        // Kotlin 2.0+ requires JDK 17+.
        assertTrue(AppConstants.Versions.JDK.toInt() >= 17)

        // compileSdk must be >= minSdk and >= targetSdk's floor.
        assertTrue(AppConstants.Versions.COMPILE_SDK >= AppConstants.Versions.MIN_SDK)
        assertTrue(AppConstants.Versions.COMPILE_SDK >= AppConstants.Versions.TARGET_SDK - 2)
    }
}
