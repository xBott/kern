import io.github.klahap.dotenv.DotEnvBuilder

plugins {
    java
    id("io.github.klahap.dotenv") version "1.1.3"
    id("maven-publish")
}

val rootEnvVars = DotEnvBuilder.dotEnv {
    addFileIfExists("$rootDir/.env")
}

fun credential(name: String): String? =
    (rootEnvVars[name] ?: providers.environmentVariable(name).orNull)?.takeIf { it.isNotBlank() }

val repoUsername = credential("REPO_USERNAME")
val repoPassword = credential("REPO_PASSWORD")
val signingKey = credential("SIGNING_KEY")
val signingPassword = credential("SIGNING_PASSWORD")
val nextVersion = "0.2.0-SNAPSHOT"

allprojects {
    project.group = "me.bottdev"
    project.version = providers.gradleProperty("releaseVersion").getOrElse(nextVersion)

    repositories {
        mavenCentral()
    }

    dependencyLocking {
        lockAllConfigurations()
    }

    tasks.register("resolveAndLockAll") {
        notCompatibleWithConfigurationCache("Resolves configurations at execution time")
        doFirst {
            require(gradle.startParameter.isWriteDependencyLocks) { "Run with --write-locks" }
        }
        doLast {
            configurations.filter { it.isCanBeResolved }.forEach { it.resolve() }
        }
    }
}

subprojects {
    apply(plugin = "java-library")
    apply(plugin = "io.github.klahap.dotenv")
    apply(plugin = "maven-publish")
    apply(plugin = "signing")

    extra["envVars"] = rootEnvVars

    java {
        withSourcesJar()
        withJavadocJar()

        toolchain.languageVersion.set(JavaLanguageVersion.of(25))
    }

    dependencies {
        testImplementation(platform(rootProject.libs.junit.bom))
        testImplementation(rootProject.libs.junit.jupiter)
        testImplementation(rootProject.libs.mockito.core)
        testImplementation(rootProject.libs.mockito.junit.jupiter)
        testImplementation(rootProject.libs.assertj.core)
        testRuntimeOnly("org.junit.platform:junit-platform-launcher")

        compileOnly(rootProject.libs.lombok)
        testCompileOnly(rootProject.libs.lombok)
        annotationProcessor(rootProject.libs.lombok)
    }

    publishing {
        repositories {
            maven {

                name = project.name
                url = if (version.toString().endsWith("-SNAPSHOT"))
                    uri("https://reposlite.nimbra.net/snapshots")
                else
                    uri("https://reposlite.nimbra.net/releases")

                credentials {
                    username = repoUsername
                    password = repoPassword
                }

                authentication {
                    create<BasicAuthentication>("basic")
                }
            }
        }

        publications {
            create<MavenPublication>("maven") {
                groupId = "me.bottdev"
                artifactId = project.path.substring(1).replace(":", "-")
                version = "${project.version}"
                from(components["java"])

                pom {
                    licenses {
                        license {
                            name = "Apache-2.0"
                            url = "https://www.apache.org/licenses/LICENSE-2.0.txt"
                        }
                    }
                }

            }
        }
    }

    val hasCredentials = repoUsername != null && repoPassword != null
    val checkCredentials = tasks.register("checkCredentials") {
        doLast {
            if (!hasCredentials) throw GradleException(
                "Publishing needs REPO_USERNAME and REPO_PASSWORD, set in .env or as environment variables"
            )
        }
    }
    // Uploads start only when all modules are built, so they run in parallel and a failed build publishes nothing.
    val preparationTasks = listOf("jar", "sourcesJar", "javadocJar",
        "generatePomFileForMavenPublication", "generateMetadataFileForMavenPublication")
    tasks.withType<PublishToMavenRepository>().configureEach {
        dependsOn(checkCredentials)
        mustRunAfter(rootProject.subprojects.flatMap { module -> preparationTasks.map { "${module.path}:$it" } })
    }

    // Parent folders such as kern-meta have no code of their own.
    if (childProjects.isNotEmpty()) {
        tasks.withType<AbstractPublishToMaven>().configureEach { enabled = false }
    }

    // Releases are signed only when SIGNING_KEY is set.
    if (signingKey != null && !version.toString().endsWith("-SNAPSHOT")) {
        configure<SigningExtension> {
            useInMemoryPgpKeys(signingKey, signingPassword)
            sign(publishing.publications["maven"])
        }
    }

    tasks.jar {
        archiveBaseName = project.path.substring(1).replace(":", "-")
    }

    tasks.test {
        useJUnitPlatform()
    }

    tasks.withType<Jar>().configureEach {
        from(rootProject.file("LICENSE")) { into("META-INF") }
    }

}