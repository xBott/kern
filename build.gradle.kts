import io.github.klahap.dotenv.DotEnvBuilder

plugins {
    java
    id("io.github.klahap.dotenv") version "1.1.3"
    id("maven-publish")
}

val rootEnvVars = DotEnvBuilder.dotEnv {
    addFile("$rootDir/.env")
}

allprojects {
    project.group = "me.bottdev"
    project.version = "0.0.52-SNAPSHOT"

    repositories {
        mavenCentral()
    }

    // After changing dependencies, update the lock files:
    // ./gradlew resolveAndLockAll --write-locks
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
                    username = rootEnvVars["REPO_USERNAME"].toString()
                    password = rootEnvVars["REPO_PASSWORD"].toString()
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
            }
        }
    }

    // Releases are always signed, snapshots are not. Uses the local gpg command, so the key
    // stays in the gpg keyring. To choose a key, set signing.gnupg.keyName in ~/.gradle/gradle.properties.
    if (!version.toString().endsWith("-SNAPSHOT")) {
        configure<SigningExtension> {
            useGpgCmd()
            sign(publishing.publications["maven"])
        }
    }

    tasks.jar {
        archiveBaseName = project.path.substring(1).replace(":", "-")
    }

    tasks.test {
        useJUnitPlatform()
    }

}