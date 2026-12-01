// The iOS app's framework, "Shared". It is the composition root on iOS: it builds the data
// layer's repository and hands it to the presentation layer. Android does the same in androidApp.
plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

kotlin {
    listOf(
        iosArm64(),
        iosSimulatorArm64()
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "Shared"
            isStatic = true
        }
    }
    sourceSets {
        commonMain.dependencies {
            implementation(project(":data"))
            implementation(project(":presentation"))
            implementation(libs.compose.ui)
        }
    }
}
