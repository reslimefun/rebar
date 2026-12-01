import net.minecrell.pluginyml.bukkit.BukkitPluginDescription

plugins {
    java
    id("com.gradleup.shadow")
    id("de.eldoria.plugin-yml.bukkit") version "0.9.0"
    id("xyz.jpenilla.run-paper") version "3.1.0"
    id("io.freefair.lombok") version "9.5.0"
}

version = "TEST"

repositories {
    mavenCentral()
    maven("https://repo.xenondevs.xyz/releases")
}

val minecraftVersion = property("minecraft.version").toString()

dependencies {
    compileOnly("io.papermc.paper:paper-api:$minecraftVersion.build.+")
    compileOnly(project(":rebar"))
    implementation("org.assertj:assertj-core:3.27.2")
}

java {
    toolchain.languageVersion = JavaLanguageVersion.of(25)
}

bukkit {
    name = "RebarTest"
    main = "io.github.pylonmc.rebar.test.RebarTest"
    version = project.version.toString()
    apiVersion = minecraftVersion
    depend = listOf("Rebar")
    load = BukkitPluginDescription.PluginLoadOrder.STARTUP
}

tasks.runServer {
    dependsOn(project(":rebar").tasks.shadowJar)
    // haproxy occupies the default ports on the dev machine, use a free port
    args("--server-port=25600")
    val runFolder = project.projectDir.resolve("run")
    val testsFailedFile = runFolder.resolve("tests-failed")
    doFirst {
        if (!System.getenv("NO_DELETE_RUN").toBoolean()) {
            runFolder.deleteRecursively()
        }
        runFolder.mkdirs()
        runFolder.resolve("eula.txt").writeText("eula=true")
        testsFailedFile.delete()

        val pluginFolder = runFolder.resolve("plugins")
        pluginFolder.mkdirs()
        val archive = project(":rebar").tasks.shadowJar.map { it.archiveFile }.get().get().asFile
        archive.copyTo(pluginFolder.resolve(archive.name), overwrite = true)

        // Deploy the Slimefun addon under test; the deletion above wipes it,
        // and NO_DELETE_RUN is invisible to a reused Gradle daemon, so always
        // re-copy the latest build when it exists.
        val slimefunJar = File("/mnt/hdd/slimefun/build/libs/slimefun-1.0.0-SNAPSHOT.jar")
        if (slimefunJar.isFile) {
            slimefunJar.copyTo(pluginFolder.resolve(slimefunJar.name), overwrite = true)
        }

        runFolder.resolve("gametests").deleteRecursively()
    }
    maxHeapSize = "2G"
    minecraftVersion(minecraftVersion)
    doLast {
        runFolder.resolve("gametests").deleteRecursively()
        if (testsFailedFile.exists()) {
            throw GradleException("Tests failed")
        }
    }
}
