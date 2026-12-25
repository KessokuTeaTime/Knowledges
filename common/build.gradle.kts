import org.gradle.api.publish.maven.MavenPublication

architectury {
	common("fabric", "neoforge") {
		platformPackage("neoforge", "forge")
	}
}

repositories {
	exclusiveContent {
		forRepository { maven("https://api.modrinth.com/maven") }
		filter { includeModule("maven.modrinth", "jade") }
	}
}

dependencies {
	add("implementation", libs.fabric.loader)
	add("compileOnly", libs.jade)
}

publishing {
	publications {
		create<MavenPublication>("mavenCommon") {
			artifactId = "${libs.versions.archives.name.get()}-common"
			from(components["java"])
		}
	}
}
