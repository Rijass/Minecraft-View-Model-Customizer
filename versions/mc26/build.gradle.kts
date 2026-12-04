plugins {
    id("net.fabricmc.fabric-loom") version "1.17.21"
}

version = project.property("mod_version") as String
group = project.property("maven_group") as String

base {
    archivesName.set("${project.property("archives_base_name")}-mc${project.property("minecraft_version")}")
}

repositories {
    mavenCentral()
    maven("https://maven.fabricmc.net/")
}

sourceSets.main {
    java.srcDir("../../shared/src/main/java")
    resources.srcDir("../../shared/src/main/resources")
}

dependencies {
    minecraft("com.mojang:minecraft:${project.property("minecraft_version")}")
    implementation("net.fabricmc:fabric-loader:${project.property("loader_version")}")
    implementation("net.fabricmc.fabric-api:fabric-api:${project.property("fabric_version")}")
}

tasks.processResources {
    inputs.property("version", project.version)
    filteringCharset = "UTF-8"
    filesMatching("fabric.mod.json") { expand("version" to project.version) }
}

java {
    sourceCompatibility = JavaVersion.VERSION_25
    targetCompatibility = JavaVersion.VERSION_25
}

tasks.withType<JavaCompile>().configureEach { options.release.set(25) }
