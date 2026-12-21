package ai.reality.agent.data.workspace

import ai.reality.agent.domain.coding.GeneratedProjectFile
import ai.reality.agent.domain.coding.ProjectStarterProvider
import ai.reality.agent.domain.model.ProjectType

object StarterTemplateCatalog : ProjectStarterProvider {
    override fun filesFor(type: ProjectType): List<GeneratedProjectFile> = when (type) {
        ProjectType.ANDROID_APP -> androidFiles()
        ProjectType.KOTLIN -> kotlinFiles()
        ProjectType.JAVA -> javaFiles()
        ProjectType.WEB_APP -> webFiles()
        ProjectType.HTML_CSS_JS -> htmlFiles()
        ProjectType.PYTHON, ProjectType.GENERAL -> pythonFiles()
        ProjectType.GAME_2D -> gameFiles()
    }

    private fun androidFiles() = listOf(
        GeneratedProjectFile(
            "settings.gradle.kts",
            """
            pluginManagement { repositories { google(); mavenCentral(); gradlePluginPortal() } }
            dependencyResolutionManagement {
                repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
                repositories { google(); mavenCentral() }
            }
            rootProject.name = "RealityStarter"
            include(":app")
            """.trimIndent(),
        ),
        GeneratedProjectFile(
            "build.gradle.kts",
            """
            plugins {
                id("com.android.application") version "8.7.3" apply false
                id("org.jetbrains.kotlin.android") version "2.0.21" apply false
                id("org.jetbrains.kotlin.plugin.compose") version "2.0.21" apply false
            }
            """.trimIndent(),
        ),
        GeneratedProjectFile(
            "app/build.gradle.kts",
            """
            plugins {
                id("com.android.application")
                id("org.jetbrains.kotlin.android")
                id("org.jetbrains.kotlin.plugin.compose")
            }
            android {
                namespace = "com.example.realitystarter"
                compileSdk = 35
                defaultConfig { applicationId = "com.example.realitystarter"; minSdk = 29; targetSdk = 35 }
                buildFeatures { compose = true }
                compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
                kotlinOptions { jvmTarget = "17" }
            }
            dependencies {
                implementation(platform("androidx.compose:compose-bom:2024.12.01"))
                implementation("androidx.activity:activity-compose:1.10.0")
                implementation("androidx.compose.ui:ui")
                implementation("androidx.compose.material3:material3")
            }
            """.trimIndent(),
        ),
        GeneratedProjectFile(
            "app/src/main/AndroidManifest.xml",
            """
            <manifest xmlns:android="http://schemas.android.com/apk/res/android">
                <application android:theme="@android:style/Theme.Material.Light.NoActionBar" android:label="Starter App">
                    <activity android:name=".MainActivity" android:exported="true">
                        <intent-filter>
                            <action android:name="android.intent.action.MAIN" />
                            <category android:name="android.intent.category.LAUNCHER" />
                        </intent-filter>
                    </activity>
                </application>
            </manifest>
            """.trimIndent(),
        ),
        GeneratedProjectFile(
            "app/src/main/java/com/example/realitystarter/MainActivity.kt",
            """
            package com.example.realitystarter

            import android.os.Bundle
            import androidx.activity.ComponentActivity
            import androidx.activity.compose.setContent
            import androidx.compose.foundation.layout.Arrangement
            import androidx.compose.foundation.layout.Column
            import androidx.compose.foundation.layout.fillMaxSize
            import androidx.compose.material3.MaterialTheme
            import androidx.compose.material3.Surface
            import androidx.compose.material3.Text
            import androidx.compose.ui.Alignment
            import androidx.compose.ui.Modifier

            class MainActivity : ComponentActivity() {
                override fun onCreate(savedInstanceState: Bundle?) {
                    super.onCreate(savedInstanceState)
                    setContent {
                        MaterialTheme {
                            Surface(Modifier.fillMaxSize()) {
                                Column(
                                    Modifier.fillMaxSize(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    Text("Your Android project is ready.")
                                }
                            }
                        }
                    }
                }
            }
            """.trimIndent(),
        ),
        GeneratedProjectFile(
            "README.md",
            "Android Compose starter. Build it in an environment with JDK 17, Android SDK 35, and Gradle 8.9.",
        ),
    )

    private fun kotlinFiles() = listOf(
        GeneratedProjectFile("settings.gradle.kts", """rootProject.name = "KotlinStarter""""),
        GeneratedProjectFile(
            "build.gradle.kts",
            """
            plugins {
                kotlin("jvm") version "2.0.21"
                application
            }
            repositories { mavenCentral() }
            application { mainClass.set("MainKt") }
            kotlin { jvmToolchain(17) }
            """.trimIndent(),
        ),
        GeneratedProjectFile(
            "src/main/kotlin/Main.kt",
            """
            fun main() {
                println("Your Kotlin project is ready.")
            }
            """.trimIndent(),
        ),
        GeneratedProjectFile("README.md", "Kotlin/JVM starter. Run with `gradle run` in a configured Gradle environment."),
    )

    private fun javaFiles() = listOf(
        GeneratedProjectFile("settings.gradle.kts", """rootProject.name = "JavaStarter""""),
        GeneratedProjectFile(
            "build.gradle.kts",
            """
            plugins { application }
            java { toolchain { languageVersion.set(JavaLanguageVersion.of(17)) } }
            application { mainClass.set("Main") }
            """.trimIndent(),
        ),
        GeneratedProjectFile(
            "src/main/java/Main.java",
            """
            public final class Main {
                private Main() {}
                public static void main(String[] args) {
                    System.out.println("Your Java project is ready.");
                }
            }
            """.trimIndent(),
        ),
        GeneratedProjectFile("README.md", "Java 17 starter. Run with `gradle run` in a configured Gradle environment."),
    )

    private fun webFiles() = listOf(
        GeneratedProjectFile(
            "index.html",
            """
            <!doctype html>
            <html lang="en">
              <head>
                <meta charset="utf-8">
                <meta name="viewport" content="width=device-width, initial-scale=1">
                <title>Web starter</title>
                <link rel="stylesheet" href="/src/style.css">
              </head>
              <body>
                <main>
                  <h1>Your web project is ready</h1>
                  <p>Edit <code>src/main.js</code> to start building.</p>
                  <button id="hello-button" type="button">Try the app</button>
                  <output id="result" aria-live="polite"></output>
                </main>
                <script type="module" src="/src/main.js"></script>
              </body>
            </html>
            """.trimIndent(),
        ),
        GeneratedProjectFile(
            "src/main.js",
            """
            const button = document.querySelector("#hello-button");
            const result = document.querySelector("#result");
            button?.addEventListener("click", () => {
              result.textContent = "The starter application is working.";
            });
            """.trimIndent(),
        ),
        GeneratedProjectFile(
            "src/style.css",
            """
            :root { color-scheme: light dark; font-family: system-ui, sans-serif; }
            body { margin: 0; min-height: 100vh; display: grid; place-items: center; }
            main { max-width: 42rem; padding: 2rem; }
            button { padding: .7rem 1rem; }
            """.trimIndent(),
        ),
        GeneratedProjectFile(
            "package.json",
            """{"name":"web-starter","private":true,"type":"module","scripts":{"dev":"vite"},"devDependencies":{"vite":"^6.0.0"}}""",
        ),
        GeneratedProjectFile("README.md", "Web starter. Install Node.js dependencies with `npm install`, then run `npm run dev`."),
    )

    private fun htmlFiles() = listOf(
        GeneratedProjectFile(
            "index.html",
            """
            <!doctype html>
            <html lang="en">
              <head>
                <meta charset="utf-8">
                <meta name="viewport" content="width=device-width, initial-scale=1">
                <title>HTML starter</title>
                <link rel="stylesheet" href="style.css">
              </head>
              <body>
                <main>
                  <h1>Your project is ready</h1>
                  <button id="hello-button" type="button">Try the app</button>
                  <p id="result" aria-live="polite"></p>
                </main>
                <script src="main.js" defer></script>
              </body>
            </html>
            """.trimIndent(),
        ),
        GeneratedProjectFile(
            "main.js",
            """
            document.querySelector("#hello-button")?.addEventListener("click", () => {
              document.querySelector("#result").textContent = "The starter application is working.";
            });
            """.trimIndent(),
        ),
        GeneratedProjectFile("style.css", "body { font: 1rem system-ui; margin: 3rem auto; max-width: 42rem; padding: 1rem; }"),
        GeneratedProjectFile("README.md", "Open `index.html` in a modern browser to run this static starter."),
    )

    private fun pythonFiles() = listOf(
        GeneratedProjectFile(
            "src/main.py",
            """
            def main() -> None:
                print("Your Python project is ready.")


            if __name__ == "__main__":
                main()
            """.trimIndent(),
        ),
        GeneratedProjectFile(
            "tests/test_main.py",
            """
            from contextlib import redirect_stdout
            from io import StringIO
            import unittest

            from src.main import main

            class StarterTest(unittest.TestCase):
                def test_main_prints_starter_message(self):
                    output = StringIO()
                    with redirect_stdout(output):
                        main()
                    self.assertEqual(output.getvalue().strip(), "Your Python project is ready.")


            if __name__ == "__main__":
                unittest.main()
            """.trimIndent(),
        ),
        GeneratedProjectFile(
            "pyproject.toml",
            """
            [project]
            name = "python-starter"
            version = "0.1.0"
            requires-python = ">=3.10"
            """.trimIndent(),
        ),
        GeneratedProjectFile("README.md", "Run with `python3 src/main.py`; run tests with `python3 -m unittest discover -s tests`."),
    )

    private fun gameFiles() = listOf(
        GeneratedProjectFile(
            "index.html",
            """
            <!doctype html>
            <html lang="en">
              <head>
                <meta charset="utf-8">
                <meta name="viewport" content="width=device-width, initial-scale=1">
                <title>Canvas game starter</title>
                <link rel="stylesheet" href="style.css">
              </head>
              <body>
                <main>
                  <h1>Square Escape</h1>
                  <p>Move with the arrow keys or WASD. Avoid the red square.</p>
                  <canvas id="game" width="480" height="320" aria-label="Square Escape game"></canvas>
                  <p id="status" aria-live="polite">Use the keyboard to play.</p>
                </main>
                <script src="game.js" defer></script>
              </body>
            </html>
            """.trimIndent(),
        ),
        GeneratedProjectFile(
            "game.js",
            """
            const canvas = document.querySelector("#game");
            const context = canvas.getContext("2d");
            const player = { x: 30, y: 30, size: 20, speed: 4 };
            const enemy = { x: 340, y: 180, size: 28, dx: 2, dy: 2 };
            const keys = new Set();
            let running = true;
            window.addEventListener("keydown", event => keys.add(event.key.toLowerCase()));
            window.addEventListener("keyup", event => keys.delete(event.key.toLowerCase()));
            function frame() {
              if (!running) return;
              if (keys.has("arrowleft") || keys.has("a")) player.x -= player.speed;
              if (keys.has("arrowright") || keys.has("d")) player.x += player.speed;
              if (keys.has("arrowup") || keys.has("w")) player.y -= player.speed;
              if (keys.has("arrowdown") || keys.has("s")) player.y += player.speed;
              player.x = Math.max(0, Math.min(canvas.width - player.size, player.x));
              player.y = Math.max(0, Math.min(canvas.height - player.size, player.y));
              enemy.x += enemy.dx; enemy.y += enemy.dy;
              if (enemy.x < 0 || enemy.x + enemy.size > canvas.width) enemy.dx *= -1;
              if (enemy.y < 0 || enemy.y + enemy.size > canvas.height) enemy.dy *= -1;
              context.clearRect(0, 0, canvas.width, canvas.height);
              context.fillStyle = "#3688ff"; context.fillRect(player.x, player.y, player.size, player.size);
              context.fillStyle = "#ff4f5e"; context.fillRect(enemy.x, enemy.y, enemy.size, enemy.size);
              if (player.x < enemy.x + enemy.size && player.x + player.size > enemy.x &&
                  player.y < enemy.y + enemy.size && player.y + player.size > enemy.y) {
                running = false; document.querySelector("#status").textContent = "Collision! Refresh to play again.";
              }
              requestAnimationFrame(frame);
            }
            frame();
            """.trimIndent(),
        ),
        GeneratedProjectFile("style.css", "body { font: 1rem system-ui; margin: 2rem auto; max-width: 38rem; padding: 1rem; } canvas { max-width: 100%; background: #101827; border: 1px solid #53627a; }"),
        GeneratedProjectFile("README.md", "Open `index.html` in a modern browser and move the blue square with arrow keys or WASD."),
    )
}
