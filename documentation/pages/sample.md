# Running the sample

 - Desktop: `./gradlew :sample:composeApp:run`
 - Android: `./gradlew :sample:androidApp:assembleDebug`
 - iOS: open `sample/iosApp/iosApp.xcodeproj` in Xcode and run the standard configuration
 - Web (Wasm JS): `./gradlew :sample:composeApp:wasmJsBrowserDevelopmentRun`

The web build also runs as the [live demo](https://mihraiz.github.io/KSwatch/demo/).

Requires JDK 17 or newer. Add a `local.properties` file to the project root with the path to the Android SDK.
