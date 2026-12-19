plugins {
    id("maven-publish")
}

java {
    withSourcesJar()
    withJavadocJar()
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:26.4.build.+")
    implementation("net.thenextlvl:static-binder:0.1.3")
}

tasks.compileJava {
    options.compilerArgs.addAll(listOf("--add-reads", "net.thenextlvl.holograms=ALL-UNNAMED"))
}

tasks.withType<Javadoc>().configureEach {
    val options = options as StandardJavadocDocletOptions
    options.tags("apiNote:a:API Note:", "implSpec:a:Implementation Requirements:")
    options.addStringOption("-add-reads", "net.thenextlvl.holograms=ALL-UNNAMED")
}

publishing {
    publications.create<MavenPublication>("maven") {
        artifactId = "holograms"
        groupId = "net.thenextlvl"
        pom.url.set("https://thenextlvl.net/docs/holograms")
        pom.scm {
            val repository = "TheNextLvl-net/holograms"
            url.set("https://github.com/$repository")
            connection.set("scm:git:git://github.com/$repository.git")
            developerConnection.set("scm:git:ssh://github.com/$repository.git")
        }
        from(components["java"])
    }
    repositories.maven {
        val channel = if ((version as String).contains("-pre")) "snapshots" else "releases"
        url = uri("https://repo.thenextlvl.net/$channel")
        credentials {
            username = System.getenv("REPOSITORY_USER")
            password = System.getenv("REPOSITORY_TOKEN")
        }
    }
}