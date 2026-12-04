plugins {
	id("maven-publish")
	alias(libs.plugins.fabric.loom)
}

project.version = "0.5.0-beta.2+26.3"
project.group = "io.github.ennuil"

dependencies {
	minecraft(libs.minecraft)
	implementation(libs.fabric.loader)

	implementation(libs.fabric.api)
}

loom {
	mods {
		register("ennuis_bigger_inventories") {
			sourceSet("main")
		}
	}

	mixin {
		useLegacyMixinAp = false
	}
}

tasks.named<ProcessResources>("processResources").configure {
	val version = project.version
	inputs.property("version", version)

	filesMatching("fabric.mod.json") {
		expand("version" to version)
	}
}

tasks.withType<JavaCompile> {
	options.release = 25
}

java {
	// Loom will automatically attach sourcesJar to a RemapSourcesJar task and to the "build" task if it is present.
	// If you remove this line, sources will not be generated.
	withSourcesJar()

	// If this mod is going to be a library, then it should also generate Javadocs in order to aid with development.
	// Uncomment this line to generate them.
	// withJavadocJar()
}

// If you plan to use a different file for the license, don't forget to change the file name here!
tasks.named<Jar>("jar").configure {
	val name = project.name
	inputs.files("LICENSE.md")
	inputs.property("name", name)

	from("LICENSE.md") {
		rename { "LICENSE_${name}.md" }
	}
}

// Configure the maven publication
publishing {
	publications {
		register<MavenPublication>("mavenJava") {
			from(components["java"])
		}
	}

	// See https://docs.gradle.org/current/userguide/publishing_maven.html for information on how to set up publishing.
	repositories {
		// Add repositories to publish to here.
		// Notice: This block does NOT have the same function as the block in the top level.
		// The repositories here will be used for publishing your artifact, not for
		// retrieving dependencies.
	}
}

tasks.test {
	// Test sources are plain main() harnesses run by migrationTest, not JUnit classes.
	failOnNoDiscoveredTests.set(false)
}

val migrationTest by tasks.registering(JavaExec::class) {
	dependsOn(tasks.testClasses)
	classpath = sourceSets["test"].runtimeClasspath
	mainClass.set("io.github.ennuil.ennuis_bigger_inventories.impl.migration.WorldExpansionTest")
}

tasks.check {
	dependsOn(migrationTest)
}
