import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlinJvm)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

dependencies {
    implementation(project(":shared"))

    implementation(libs.compose.ui)
    implementation(libs.kotlinx.coroutinesSwing)

    implementation(libs.compose.uiToolingPreview)
}

compose.desktop {
    application {
        mainClass = "com.lowbottgames.costsplitter.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "com.lowbottgames.costsplitter"
            packageVersion = "1.0.0"

            macOS {
                iconFile = layout.projectDirectory.file("icons/icon.icns")
            }
            windows {
                iconFile = layout.projectDirectory.file("icons/icon.ico")
            }
            linux {
                iconFile = layout.projectDirectory.file("icons/icon.png")
            }
        }
    }
}
