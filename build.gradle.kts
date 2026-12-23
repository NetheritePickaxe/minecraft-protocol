import com.hiczp.minecraft.buildlogic.applyMinecraftFixtureArtifactsConvention
import com.hiczp.minecraft.buildlogic.applyMinecraftTestFixtureServiceConvention
import org.jetbrains.kotlin.gradle.targets.js.testing.KotlinJsTest
import org.jetbrains.kotlin.gradle.targets.js.testing.karma.KotlinKarma
import org.jetbrains.kotlin.gradle.targets.js.testing.mocha.KotlinMocha
import org.jetbrains.kotlin.gradle.tasks.KotlinNativeLink
import org.jetbrains.kotlin.konan.target.HostManager

plugins {
    alias(libs.plugins.kotlinJvm) apply false
    alias(libs.plugins.kotlinMultiplatform) apply false
    alias(libs.plugins.kotlinSerialization) apply false
    alias(libs.plugins.kotlinxRpc) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.androidKotlinMultiplatformLibrary) apply false
    alias(libs.plugins.kotlinCompose) apply false
    alias(libs.plugins.ktorfit) apply false
}

// pickaxestom M5a：以我们自己的坐标发布与当前 Minecraft 同步的 CzP 构建；不发布 Maven Central。
group = "org.pickaxe.tom.czp"
version = "26.3-pickaxe.1"

val nativeHost = HostManager.host

val minecraftTestFixtures = applyMinecraftFixtureArtifactsConvention()
applyMinecraftTestFixtureServiceConvention(minecraftTestFixtures)

subprojects {
    group = rootProject.group
    version = rootProject.version

    pluginManager.apply("maven-publish")

    // 所有 KMP / JVM 构件都保留 MIT 许可与 NOTICE；sources jar 由 Kotlin/JVM 发布链生成。
    tasks.withType<org.gradle.api.tasks.bundling.Jar>().configureEach {
        from(rootProject.file("LICENSE")) {
            into("META-INF")
            rename { "LICENSE" }
        }
        from(rootProject.file("NOTICE")) {
            into("META-INF")
            rename { "NOTICE" }
        }
    }

    configure<org.gradle.api.publish.PublishingExtension> {
        publications.withType<org.gradle.api.publish.maven.MavenPublication>().configureEach {
            pom {
                name.set(project.name)
                description.set(project.description ?: "CzP MC 26.3 protocol library")
                url.set("https://github.com/czp3009/minecraft-protocol")
                licenses {
                    license {
                        name.set("MIT License")
                        url.set("https://opensource.org/licenses/MIT")
                        distribution.set("repo")
                    }
                }
                scm {
                    url.set("https://github.com/czp3009/minecraft-protocol")
                    connection.set("scm:git:https://github.com/czp3009/minecraft-protocol.git")
                    developerConnection.set("scm:git:https://github.com/czp3009/minecraft-protocol.git")
                }
            }
        }
    }

    tasks.withType<Test>().configureEach {
        systemProperty("kotlinx.coroutines.test.default_timeout", "2m")
    }

    pluginManager.withPlugin("org.jetbrains.kotlin.multiplatform") {
        // Cross-host KLIB compilation is portable, but final linking can consume target-native libraries whose
        // toolchains are incompatible with the current host. Final binaries are therefore built on their own host.
        tasks.withType<KotlinNativeLink>().configureEach {
            if (binary.target.konanTarget != nativeHost) {
                onlyIf("the Kotlin/Native binary target matches the current host") { false }
            }
        }

        tasks.withType<KotlinJsTest>().configureEach {
            onTestFrameworkSet {
                when (this) {
                    is KotlinKarma -> useConfigDirectory(
                        compilation.target.project.rootDir
                            .resolve("karma.config.d"),
                    )

                    is KotlinMocha -> timeout = "2m"
                }
            }
        }
    }
}
