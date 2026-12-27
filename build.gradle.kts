plugins {
    id("java")
}

group = "com.battle.heroes"
version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()
}

dependencies {
    implementation(files("libs/heroes_task_lib-1.0-SNAPSHOT.jar"))

    testImplementation(platform("org.junit:junit-bom:5.10.0"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
    useJUnitPlatform()
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(21))
    }
}

tasks.jar {
    archiveFileName.set("heroes_task.jar")
    isPreserveFileTimestamps = false
    isReproducibleFileOrder = true
}

val prepareGame by tasks.registering(Copy::class) {
    group = "application"
    description = "Обновить студенческий JAR в каталоге игры."
    from(tasks.jar)
    into("heroes/jars")
}

val originalGameDir = layout.buildDirectory.dir("original")
val originalJar = file("heroes/original/obf.jar")
val prepareOriginalGame by tasks.registering(Sync::class) {
    into(originalGameDir)
    from("heroes/assets") { into("assets") }
    from(originalJar) { into("jars") }
}

fun JavaExec.configureHeroes() {
    group = "application"
    val launcher = file("heroes/Heroes Battle-1.0.0.jar")
    classpath = files(launcher)
    mainClass.set("com.battle.heroes.lwjgl3.Lwjgl3Launcher")
    javaLauncher.set(javaToolchains.launcherFor(java.toolchain))
    doFirst {
        check(launcher.isFile && workingDir.resolve("assets").isDirectory) {
            "Добавьте игру и каталог assets из комплекта задания. См. README.md."
        }
        val jars = workingDir.resolve("jars").listFiles().orEmpty()
        check(jars.size == 1 && jars.single().isFile && jars.single().extension == "jar") {
            "В ${workingDir.resolve("jars")} должен быть только один JAR с алгоритмами. См. README.md."
        }
    }
}

tasks.register<JavaExec>("runGame") {
    description = "Запустить игру со студенческими алгоритмами."
    configureHeroes()
    dependsOn(prepareGame)
    workingDir("heroes")
}

tasks.register<JavaExec>("runOriginalGame") {
    description = "Запустить игру с исходными алгоритмами."
    configureHeroes()
    dependsOn(prepareOriginalGame)
    workingDir(originalGameDir.get().asFile)
    doFirst {
        check(originalJar.isFile) { "Поместите исходный obf.jar в heroes/original/." }
    }
}
