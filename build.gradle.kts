plugins {
    java
}

group = "com.platinko"
version = "1.0.0"

repositories {
    mavenCentral()

    maven("https://repo.purpurmc.org/snapshots")
    maven("https://maven.maxhenkel.de/repository/public/")
}

dependencies {
    compileOnly("org.purpurmc.purpur:purpur-api:${property("purpurApiVersion")}")
    compileOnly("de.maxhenkel.voicechat:voicechat-api:${property("voicechatApiVersion")}")
}

java {
    toolchain {
        languageVersion.set(
            JavaLanguageVersion.of(property("javaVersion").toString().toInt())
        )
    }
}

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
}

tasks.processResources {
    filesMatching("plugin.yml") {
        expand("version" to project.version)
    }
}