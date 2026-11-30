plugins {
    alias(libs.plugins.kotlin.jvm) apply false
}

subprojects {
    apply(plugin = "org.jetbrains.kotlin.jvm")

    plugins.withId("org.jetbrains.kotlin.jvm") {

        extensions.configure<org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension> {
            jvmToolchain(25)
        }

        tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompilationTask<*>>().configureEach {
            compilerOptions {
                freeCompilerArgs.add("-Xjsr305=strict")
            }
        }

        // Đọc ở thời điểm cấu hình, chỉ giữ giá trị String/File để tương thích configuration cache
        val rootDir = rootProject.projectDir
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
            systemProperty("ENV_FILE", rootDir.resolve(".env").absolutePath)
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

    // dependencies phải nằm ngoài plugins.withId — catalog 'libs' chỉ accessible ở đây
    val libs = rootProject.extensions.getByType<VersionCatalogsExtension>().named("libs")

    dependencies {
        add("implementation", libs.findLibrary("kotlin-stdlib").get())
        add("implementation", libs.findLibrary("slf4j-api").get())
        add("runtimeOnly",    libs.findLibrary("logback-classic").get())

        add("testImplementation", platform(libs.findLibrary("junit-bom").get()))
        add("testImplementation", libs.findLibrary("junit-jupiter").get())
        add("testRuntimeOnly",    libs.findLibrary("junit-launcher").get())

        add("testImplementation", libs.findLibrary("allure-junit5").get())
        add("testRuntimeOnly",    libs.findLibrary("allure-playwright").get())

        if (project.name != "core") {
            add("implementation", project(":core"))
        }
    }
}