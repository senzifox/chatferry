plugins {
	id("net.fabricmc.fabric-loom") version "1.20.2"
}

version = providers.gradleProperty("mod_version").get()
group = providers.gradleProperty("maven_group").get()

base {
	archivesName = "${providers.gradleProperty("archives_base_name").get()}-fabric-${providers.gradleProperty("minecraft_version").get()}"
}

loom {
	accessWidenerPath = file("src/main/resources/chatferry.accesswidener")
}

dependencies {
	minecraft("com.mojang:minecraft:${providers.gradleProperty("minecraft_version").get()}")
	implementation("net.fabricmc:fabric-loader:${providers.gradleProperty("loader_version").get()}")
	implementation("net.fabricmc.fabric-api:fabric-api:${providers.gradleProperty("fabric_api_version").get()}")

	testImplementation(platform("org.junit:junit-bom:${providers.gradleProperty("junit_version").get()}"))
	testImplementation("org.junit.jupiter:junit-jupiter")
	testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

java {
	withSourcesJar()
	sourceCompatibility = JavaVersion.VERSION_25
	targetCompatibility = JavaVersion.VERSION_25
}

tasks {
	withType<JavaCompile>().configureEach {
		options.encoding = "UTF-8"
		options.release = 25
	}

	processResources {
		val expansions = mapOf(
			"version" to project.version.toString(),
			"minecraft" to providers.gradleProperty("minecraft_compat").get(),
			"fabric_api" to providers.gradleProperty("fabric_api_version").get().substringBefore('+'),
		)
		inputs.properties(expansions)
		filesMatching("fabric.mod.json") { expand(expansions) }
	}

	test {
		useJUnitPlatform()
	}
}
