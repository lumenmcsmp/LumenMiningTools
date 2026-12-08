plugins {
    id("net.fabricmc.fabric-loom") version "1.14-SNAPSHOT"
}

group = "dev.lumenmc"
version = "${property("mod.version")}+${property("deps.minecraft")}"
base.archivesName = "lumenminingtools"

repositories {
    mavenCentral()
    maven("https://maven.terraformersmc.com/releases/") {
        content { includeGroupAndSubgroups("com.terraformersmc") }
    }
}

dependencies {
    minecraft("com.mojang:minecraft:${property("deps.minecraft")}")
    implementation("net.fabricmc:fabric-loader:${property("deps.fabric_loader")}")
    implementation("net.fabricmc.fabric-api:fabric-api:${property("deps.fabric_api")}")
    compileOnly("com.terraformersmc:modmenu:${property("deps.modmenu")}")
    // LumenUI (client only, optional at runtime). Release jar in libs/, not committed.
    compileOnly(files("libs/lumenui-${property("deps.lumenui")}+${property("deps.minecraft")}.jar"))
    localRuntime(files("libs/lumenui-${property("deps.lumenui")}+${property("deps.minecraft")}.jar"))
    testImplementation(platform("org.junit:junit-bom:5.11.4"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test { useJUnitPlatform() }

fabricApi {
    configureTests {
        createSourceSet = true
        modId = "lumenminingtools-gametest"
        enableGameTests = false
        enableClientGameTests = false
        eula = true
        clearRunDirectory = true
    }
}

java {
    withSourcesJar()
    sourceCompatibility = JavaVersion.VERSION_25
    targetCompatibility = JavaVersion.VERSION_25
}

tasks.processResources {
    inputs.property("version", project.version)
    filesMatching("fabric.mod.json") { expand("version" to project.version) }
}

loom {
    runs {
        create("serverTest") {
            server()
            name = "Server test"
            runDir = "build/servertest-run"
            source(sourceSets["gametest"])
            property("lumenminingtools.servertest", "true")
            ideConfigGenerated(false)
        }
    }
}

// Headless dedicated-server test with a fake player: exits non-zero on failure.
tasks.register("prepareServerTest") {
    val dir = layout.buildDirectory.dir("servertest-run")
    doFirst {
        val d = dir.get().asFile
        d.mkdirs()
        File(d, "eula.txt").writeText("eula=true\n")
        File(d, "server.properties").writeText(
            "online-mode=false\nlevel-type=minecraft\\:flat\ngenerator-settings={\"layers\":[{\"block\":\"minecraft:stone\",\"height\":1}],\"biome\":\"minecraft:plains\"}\n" +
            "server-port=${findProperty("testPort") ?: "25845"}\nspawn-protection=0\nview-distance=4\nsimulation-distance=4\nspawn-monsters=false\nspawn-animals=false\n" +
            "generate-structures=false\nlevel-name=world\nmax-tick-time=-1\n")
        File(d, "world").deleteRecursively()
    }
}
tasks.matching { it.name == "runServerTest" }.configureEach { dependsOn("prepareServerTest") }
