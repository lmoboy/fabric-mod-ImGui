import groovy.json.JsonOutput
import groovy.json.JsonSlurper

plugins {
    id("net.fabricmc.fabric-loom") version "1.16.3"
}

group = "cn.enaium"
version = "26.2.2+neo.imgui.${libs.versions.imgui.get()}"
repositories { mavenCentral() }
java.toolchain.languageVersion.set(JavaLanguageVersion.of(25))

dependencies {
    minecraft("com.mojang:minecraft:26.2")
    implementation("net.fabricmc:fabric-loader:0.19.3")
    for (part in listOf("binding", "lwjgl3", "natives-linux", "natives-windows", "natives-macos")) {
        include(implementation("io.github.spair:imgui-java-$part:${libs.versions.imgui.get()}") {
            exclude(group = "org.lwjgl")
        })
    }
}

loom { clientOnlyMinecraftJar() }
sourceSets {
    main {
        java.srcDirs("../core/src/main/java", "../game/26.2/src/main/java")
        resources.srcDirs("../core/src/main/resources", "../game/26.2/src/main/resources")
    }
    test { java.srcDir("../game/26.2/src/test/java") }
}

tasks.processResources {
    val replacements = mapOf("version" to project.version.toString(), "minecraft_version" to "26.2", "java_version" to "25")
    inputs.properties(replacements)
    filesMatching("fabric.mod.json") {
        filter<org.apache.tools.ant.filters.ReplaceTokens>("tokens" to replacements)
    }
    doLast {
        val config = destinationDir.resolve("fabric-gui-imgui.mixins.json")
        val json = JsonSlurper().parse(config) as MutableMap<String, Any>
        json["client"] = listOf("GameRendererMixin", "GlDeviceMixin", "GpuDeviceMixin", "MinecraftMixin", "RenderPassMixin")
        json["compatibilityLevel"] = "JAVA_25"
        config.writeText(JsonOutput.prettyPrint(JsonOutput.toJson(json)))
    }
}

tasks.jar { from("../LICENSE") }
val scissorTest by tasks.registering(JavaExec::class) {
    classpath = sourceSets.test.get().runtimeClasspath
    mainClass.set("cn.enaium.fabric.imgui.blaze3d.ScissorTest")
}
tasks.check { dependsOn(scissorTest) }

tasks.register<JavaExec>("imageTest") {
    classpath = sourceSets.test.get().runtimeClasspath
    mainClass.set("cn.enaium.fabric.imgui.ImageTest")
}
