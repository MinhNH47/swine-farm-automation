plugins {
    alias(libs.plugins.kotlin.jvm) apply false
}

// Cấu hình chung cho mọi module; mỗi module tự áp plugin Kotlin trong khối plugins { } của mình.
subprojects {
    plugins.withId("org.jetbrains.kotlin.jvm") {

        extensions.configure<org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension> {
            jvmToolchain(25)
        }

        tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompilationTask<*>>().configureEach {
            compilerOptions {
                freeCompilerArgs.add("-Xjsr305=strict")
            }
        }

        // Thư viện test (JUnit, Allure) khai báo riêng ở tests/build.gradle.kts, module duy nhất có test
        val libs = rootProject.extensions.getByType<VersionCatalogsExtension>().named("libs")
        dependencies {
            add("implementation", libs.findLibrary("slf4j-api").get())
            add("runtimeOnly", libs.findLibrary("logback-classic").get())
            if (project.name != "core") add("implementation", project(":core"))
        }

        // Đọc ở thời điểm cấu hình, chỉ giữ giá trị String/File để tương thích configuration cache
        val rootDir = rootProject.projectDir
        val envFile = providers.environmentVariable("ENV_FILE").orElse(rootDir.resolve(".env").absolutePath).get()
        val tagFilter = providers.gradleProperty("includeTags").orNull
            ?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() }
            .orEmpty()
        // Mật khẩu (*_PASS) không nhận qua -P để không lộ trong lịch sử lệnh; khai báo trong .env
        val sfProperties = providers.gradlePropertiesPrefixedBy("SF_").get().filterKeys { !it.endsWith("_PASS") }

        tasks.withType<Test>().configureEach {
            // -PincludeTags=TCUXUI,TCUXUI_002; tag "manual" bị loại trừ khi không được nêu
            useJUnitPlatform {
                if (tagFilter.isNotEmpty()) includeTags(*tagFilter.toTypedArray())
                if ("manual" !in tagFilter) excludeTags("manual")
            }

            workingDir = rootDir
            systemProperty("ENV_FILE", envFile)
            // -PSF_HEADLESS=false ... chuyển thành System property cho EnvConfig
            systemProperties(sfProperties)

            jvmArgs(
                "-Dfile.encoding=UTF-8",
                "-Dsun.stdout.encoding=UTF-8",
                "-Dsun.stderr.encoding=UTF-8",
                "--enable-native-access=ALL-UNNAMED"
            )

            testLogging {
                events("passed", "skipped", "failed")
                exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
                showExceptions = true
                showCauses = true
                showStackTraces = true
            }
        }
    }
}
