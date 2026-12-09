import de.undercouch.gradle.tasks.download.Download

plugins {
    `java-library`
    signing
    id("com.vanniktech.maven.publish") version "0.36.0"
    alias(libs.plugins.kotlin)
    id("de.undercouch.download") version "5.7.0"
}

group = "dev.freya02"
version = "4.4.0_DEV"

val jvmVersion = 25
java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(jvmVersion)
    }
}

val downloadEmojiJson = tasks.register<Download>("downloadEmojiJson") {
    description = "Downloads the emoji JSON"
    src("https://raw.githubusercontent.com/Paillat-dev/discord-emojis/refs/heads/master/build/emojis.json")
    dest(layout.buildDirectory)
    onlyIfModified(true)
}

val generateEmojisTask = tasks.register<GenerateEmojisTask>("generateEmojis") {
    description = "Generates emoji classes from the JSON"
    inputJson = downloadEmojiJson.map { it.outputFiles.single() }
}

sourceSets {
    main {
        java {
            srcDir(generateEmojisTask.map { it.outputDir })
        }

        resources {
            srcDir(generateEmojisTask.map { it.resourcesDir })
        }
    }
}

val targetJavaVersion = 11
tasks.named<JavaCompile>("compileJava") {
    options.release = targetJavaVersion
}

tasks.withType<Javadoc> {
    isFailOnError = true

    options {
        this as StandardJavadocDocletOptions
        locale = "en"
        charSet = "UTF-8"
        encoding = "UTF-8"
        docTitle = "jda-emojis ${project.version}"
        windowTitle = "$docTitle Documentation"
        links(
            "https://docs.oracle.com/en/java/javase/$targetJavaVersion/docs/api",
            "https://docs.jda.wiki",
        )
//        isUse = true
        isSplitIndex = true

        // Always 9+
        addBooleanOption("html5", true)
        addStringOption("-release", targetJavaVersion.toString())
        addBooleanOption("-no-fonts", true)
        addBooleanOption("Xdoclint:all,-missing", true)
    }
}

repositories {
    mavenCentral()
}

dependencies {
    api(libs.jspecify)
    compileOnly(libs.jda)

    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
    testImplementation(kotlin("test"))
    testImplementation(libs.jda)
    testImplementation(libs.jackson.databind)
    testImplementation(libs.jackson.module.kotlin)
}

tasks.named<Test>("test") {
    useJUnitPlatform()
}

val mavenCentralUsername: String? = project.findProperty("mavenCentralUsername") as String?
val mavenCentralPassword: String? = project.findProperty("mavenCentralPassword") as String?
/**
 * 1. Generate a key pair with `gpg --gen-key`, it will ask for a key name and an email address
 * 2. Start editing the key with `gpg --edit-key <key name>`, you should see a `gpg>` prompt
 * 3. (Optional) Modify the expiry of your primary key with `expire`
 * 4. If a subkey (`ssb`) was generated automatically, you can delete it by selecting it with `key 1` and running `delkey`
 * 5. Add a subkey with `addkey`, select `RSA (sign only)`
 * 6. Save everything with `save`, it will exit the gpg prompt
 * 7. Show the subkey IDs with `gpg -K --keyid-format short`, you should see two keys:
 *    - `sec ed25519/<primary key id> <created on> [SC]`, with the line below being the public key
 *    - `ssb rsa<length>/<subkey id> <created on> [S]`
 * 8. Set `mavenGpgKeyId` with the subkey id
 * 9. Set `mavenGpgSecretKey` with the secret key using `gpg --export-secret-key --armor <public key>`
 */
val mavenGpgKeyId: String? = project.findProperty("mavenGpgKeyId") as String?
val mavenGpgSecretKey: String? = project.findProperty("mavenGpgSecretKey") as String?

val canSign = mavenGpgKeyId != null && mavenGpgSecretKey != null
val canPublish = mavenCentralUsername != null && mavenCentralPassword != null && canSign

if (canPublish) {
    version = (version as String).replace("_DEV", "")

    signing {
        isRequired = canPublish

        useInMemoryPgpKeys(mavenGpgKeyId, mavenGpgSecretKey, "")
    }

    mavenPublishing {
        publishToMavenCentral(automaticRelease = true)

        signAllPublications()

        pom {
            name = "jda-emojis"
            description = "Brings emojis to your JDA projects"
            url = "https://github.com/freya022/jda-emojis"

            licenses {
                license {
                    name = "Apache License, Version 2.0"
                    url = "https://opensource.org/license/apache-2-0"
                    distribution = "repo"
                }
            }

            developers {
                developer {
                    name = "freya022"
                    email = "41875020+freya022@users.noreply.github.com"
                    url = "https://github.com/freya022"
                }
            }

            scm {
                connection = "scm:git:https://github.com/freya022/jda-emojis.git"
                developerConnection = connection
                url = "https://github.com/freya022/jda-emojis"
            }
        }
    }
}
