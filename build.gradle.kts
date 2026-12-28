import java.nio.file.Files
import java.nio.file.StandardCopyOption

plugins {
    idea
    `maven-publish`
    jacoco
    id("net.minecraftforge.gradle") version "6.0.54"
    id("org.parchmentmc.librarian.forgegradle") version "1.2.0"
    id("org.spongepowered.mixin") version "0.7.38"
}

mixin {
    add(sourceSets.main.get(), "threads.refmap.json")
    config("threads.mixins.json")
}

group = "com.goodcontent"
version = property("mod_version") as String
base {
    archivesName.set(property("artifact_name") as String)
}

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(17))
}

// Isolated real-client review; never included in the runtime JAR.
val learningVisual by sourceSets.creating {
    compileClasspath += sourceSets.main.get().output
    runtimeClasspath += sourceSets.main.get().output
}
configurations[learningVisual.implementationConfigurationName].extendsFrom(configurations.implementation.get())
configurations[learningVisual.runtimeOnlyConfigurationName].extendsFrom(configurations.runtimeOnly.get())
// Full-pack provider routes need their real installed mods and run in pack integration.
// Compile their scenarios here without registering them in the isolated GameTest server.
val packIntegration by sourceSets.creating {
    compileClasspath += sourceSets.main.get().output + configurations.compileClasspath.get()
}
val packRouteProviderDir = providers.gradleProperty("packRouteProviderDir").map { file(it) }
val packRouteProviderManifest = providers.gradleProperty("packRouteProviderManifest").map { file(it) }
val packRouteRun = packRouteProviderDir.isPresent || packRouteProviderManifest.isPresent
if (packRouteRun) {
    require(packRouteProviderDir.isPresent && packRouteProviderManifest.isPresent) {
        "Bind both -PpackRouteProviderDir and -PpackRouteProviderManifest for the opt-in provider fixture"
    }
    dependencies.add(packIntegration.runtimeOnlyConfigurationName,
        fileTree(packRouteProviderDir.get()) { include("*.jar") })
}

minecraft {
    mappings("official", property("minecraft_version") as String)
    copyIdeResources = true
    jarJar.enable()

    runs {
        configureEach {
            workingDirectory(project.file("run"))
            property("forge.logging.console.level", "debug")
            property("mixin.env.remapRefMap", "true")
            property("mixin.env.refMapRemappingFile", "${projectDir}/build/createSrgToMcp/output.srg")
            mods {
                create(property("mod_id") as String) {
                    source(sourceSets.main.get())
                }
            }
        }
        val baseClient = create("client")
        create("learningVisual") {
            parent(baseClient)
            args("--mixin", "threads.visual.mixins.json")
            workingDirectory(project.file("build/learning-visual"))
            args("--width", "1280", "--height", providers.gradleProperty("learningVisualHeight").orElse("720").get())
            mods { getByName(property("mod_id") as String).source(learningVisual) }
        }
        create("server") { arg("--nogui") }
        create("gameTestServer") {
            workingDirectory(project.file("run-gametest"))
            property("forge.enableGameTest", "true")
            property("forge.gameTestServer", "true")
            property("forge.enabledGameTestNamespaces", property("mod_id") as String)
            arg("--nogui")
        }
        if (packRouteRun) create("packRouteGameTestServer") {
            property("forge.enableGameTest", "true")
            property("forge.gameTestServer", "true")
            property("forge.enabledGameTestNamespaces", property("mod_id") as String)
            mods { named(property("mod_id") as String) { source(packIntegration) } }
            arg("--nogui")
        }
    }
}
extra["packRouteRun"] = packRouteRun
extra["packRouteProviderDir"] = packRouteProviderDir
extra["packRouteProviderManifest"] = packRouteProviderManifest

// CI and fresh-release builds provide verified runtime JARs explicitly.
// Ordinary local builds retain the canonical sibling build/libs convention.
fun betterContentJar(repository: String, artifact: String): java.io.File {
    val directory = providers.environmentVariable("BC_CUSTOM_MOD_JAR_DIR").orNull
    require(directory == null || directory.isNotBlank()) { "BC_CUSTOM_MOD_JAR_DIR must not be blank" }
    val jar = if (directory == null) file("../$repository/build/libs/$artifact") else file(directory).resolve(artifact)
    require(jar.isFile) {
        "Missing Good Content provider $artifact at $jar; prepare BC_CUSTOM_MOD_JAR_DIR or build $repository first"
    }
    return jar
}

val deathsDoorJar = betterContentJar("deaths-door-injuries-and-treatment", "deaths-door-injuries-and-treatment-1.0.0.jar")
repositories {
    if (providers.gradleProperty("combinedDeathVisual").map(String::toBoolean).getOrElse(false)) {
        exclusiveContent {
            forRepository { flatDir { dirs(deathsDoorJar.parentFile) } }
            filter { includeModule("com.goodcontent", "deaths-door-injuries-and-treatment") }
        }
    }
    maven("https://api.modrinth.com/maven") { content { includeGroup("maven.modrinth") } }
    maven("https://maven.minecraftforge.net")
    maven("https://harleyoconnor.com/maven")
    maven("https://repo.spongepowered.org/repository/maven-public/")
    maven("https://maven.llamalad7.mixinextras.org/releases/")
    maven("https://maven.createmod.net")
    maven("https://maven.valkyrienskies.org") { content { includeGroup("org.valkyrienskies.core") } }
    maven("https://www.cursemaven.com") { content { includeGroup("curse.maven") } }
    mavenCentral()
}

val betterContentApiJars = files(
    deathsDoorJar,
    betterContentJar("pillager-scouts-and-hunting-parties", "pillager-scouts-and-hunting-parties-0.5.4.jar"),
    betterContentJar("lineage-world-succession-and-inheritance", "lineage-world-succession-and-inheritance-0.1.0.jar"),
    betterContentJar("timed-dimensional-expeditions", "timed-dimensional-expeditions-1.0.0.jar"),
    betterContentJar("per-life-rpg-stats", "per-life-rpg-stats-1.0.1.jar"),
    betterContentJar("powered-chunk-loaders", "powered-chunk-loaders-0.1.0.jar"),
    betterContentJar("malum-spirit-shard-trading", "malum-spirit-shard-trading-1.0.1.jar"),
    betterContentJar("create-heat-pipes-and-coolant-loops", "create-heat-pipes-and-coolant-loops-0.1.0.jar"),
    betterContentJar("thirst-was-taken-water-collection-and-purification", "thirst-was-taken-water-collection-and-purification-1.1.0.jar"),
    betterContentJar("cross-mod-fixes-and-tweaks", "cross-mod-fixes-and-tweaks-0.1.9.jar"),
    betterContentJar("player-footprints-and-death-echoes", "player-footprints-and-death-echoes-0.1.0.jar"),
    betterContentJar("diet-nutrition-and-metabolism", "diet-nutrition-and-metabolism-0.1.1.jar"),
    betterContentJar("ore-deposits-and-surface-samples", "ore-deposits-and-surface-samples-0.3.0.jar"),
    betterContentJar("depth-scaled-cave-encounters", "depth-scaled-cave-encounters-0.2.1.jar"),
    betterContentJar("the-bumblezone-seed-nurseries", "the-bumblezone-seed-nurseries-0.1.0.jar"),
    betterContentJar("tinkers-construct-part-affixes-and-reforging", "tinkers-construct-part-affixes-and-reforging-1.0.0.jar"),
    betterContentJar("create-transmission-losses", "create-transmission-losses-0.1.0.jar"),
    betterContentJar("create-speed-based-train-fuel-use", "create-speed-based-train-fuel-use-0.1.0.jar"),
    betterContentJar("rail-beetle-automatic-track-layer", "rail-beetle-automatic-track-layer-0.1.0.jar"),
    betterContentJar("oc2r-create-machine-controls", "oc2r-create-machine-controls-0.1.0.jar"),
    betterContentJar("oc2r-wireless-cards-and-relays", "oc2r-wireless-cards-and-relays-1.0.0.jar")
)

dependencies {
    minecraft("net.minecraftforge:forge:${property("minecraft_version")}-${property("forge_version")}")
    implementation(files(betterContentJar("hud-notification-library", "hud-notification-library-1.0.1.jar")))
    add(learningVisual.compileOnlyConfigurationName, files(deathsDoorJar))
    if (providers.gradleProperty("combinedDeathVisual").map(String::toBoolean).getOrElse(false)) {
        add(learningVisual.runtimeOnlyConfigurationName, fg.deobf("com.goodcontent:deaths-door-injuries-and-treatment:1.0.0"))
    }
    compileOnly(betterContentApiJars)
    testCompileOnly(betterContentApiJars)
    testRuntimeOnly(betterContentApiJars)
    testRuntimeOnly("org.jetbrains.kotlin:kotlin-stdlib:2.0.0")
    compileOnly(fg.deobf("curse.maven:hyle-609850:7736352"))
    compileOnly(fg.deobf("curse.maven:diet-443570:4813904"))
    compileOnly(fg.deobf("curse.maven:occultism-361026:8194681"))
    compileOnly(fg.deobf("curse.maven:malum-484064:6646111"))
    compileOnly(fg.deobf("curse.maven:thirst-was-taken-679270:6660408"))
    compileOnly(fg.deobf("curse.maven:cold-sweat-506194:9391559"))
    compileOnly(fg.deobf("curse.maven:pollution-of-the-realms-269973:9919400"))
    compileOnly(fg.deobf("curse.maven:little-logistics-570050:4799459"))
    compileOnly(fg.deobf("curse.maven:weather-storms-tornadoes-237746:5244118"))
    compileOnly(fg.deobf("curse.maven:creativecore-257814:7649757"))
    compileOnly(fg.deobf("curse.maven:ambientsounds-254284:7550220"))
    compileOnly(fg.deobf("curse.maven:oculus-581495:6020952"))
    compileOnly(fg.deobf("curse.maven:sophisticated-core-618298:10158083"))
    compileOnly(fg.deobf("curse.maven:sophisticated-storage-619320:10219308"))
    compileOnly(fg.deobf("curse.maven:curios-api-309927:6418456"))
    compileOnly(fg.deobf("curse.maven:mantle-74924:9446748"))
    compileOnly(fg.deobf("curse.maven:tinkers-construct-74072:8944121"))
    compileOnly(fg.deobf("curse.maven:pneumaticcraft-repressurized-281849:8411196"))
    compileOnly(fg.deobf("maven.modrinth:create-sifting:1.20.1-1.8.6-6.0.6"))
    compileOnly(fg.deobf("curse.maven:ars-nouveau-401955:6688854"))
    compileOnly(fg.deobf("curse.maven:blood-magic-224791:8516586"))
    compileOnly(fg.deobf("curse.maven:goety-586095:9943040"))
    compileOnly(fg.deobf("curse.maven:applied-energistics-2-223794:9357405"))
    compileOnly(fg.deobf("curse.maven:ars-energistique-905641:5504444"))
    compileOnly(fg.deobf("curse.maven:create-creating-space-858897:8640738"))
    compileOnly(fg.deobf("curse.maven:power-grid-1321420:8880703"))
    compileOnly(fg.deobf("com.simibubi.create:create-${property("minecraft_version")}:6.0.8-291:slim"))
    compileOnly(fg.deobf("com.ferreusveritas.dynamictrees:DynamicTrees-1.20.1:1.4.11"))
    compileOnly(fg.deobf("curse.maven:serene-seasons-291874:8246702"))
    compileOnly(fg.deobf("curse.maven:polymorph-388800:6450982"))
    compileOnly(fg.deobf("curse.maven:architectury-api-419699:5137938"))
    compileOnly(fg.deobf("curse.maven:ftb-library-forge-404465:7296748"))
    compileOnly(fg.deobf("curse.maven:ftb-teams-forge-404468:7499810"))
    compileOnly(fg.deobf("curse.maven:emi-580555:8081375"))
    compileOnly(fg.deobf("net.createmod.ponder:Ponder-Forge-1.20.1:1.0.92"))
    compileOnly(fg.deobf("curse.maven:epic-fight-mod-405076:8049910"))
    compileOnly(fg.deobf("curse.maven:valkyrien-skies-258371:7906689"))
    compileOnly(fg.deobf("curse.maven:relics-445274:7708970"))
    compileOnly(fg.deobf("curse.maven:realistic-block-physics-375616:6393411"))
    compileOnly(fg.deobf("curse.maven:realistic-physics-1030082:6026115"))
    compileOnly(fg.deobf("curse.maven:rehooked-1096531:6341096"))
    testRuntimeOnly(fg.deobf("curse.maven:rehooked-1096531:6341096"))
    compileOnly(fg.deobf("curse.maven:patchouli-306770:7731017"))
    compileOnly("org.valkyrienskies.core:api:1.1.0+cf208d8b56")
    annotationProcessor("org.spongepowered:mixin:0.8.5:processor")
    testImplementation("org.junit.jupiter:junit-jupiter:5.10.2")
    testImplementation("com.google.code.gson:gson:2.10.1")
}

// Retain the old advice catalogue and renderers for the existing test and visual fixtures only.
tasks.withType<Jar>().configureEach {
    exclude("assets/threads/death_hints/**")
    for (name in listOf("DeathHint", "HintLifecycle", "PauseHintLayout")) {
        exclude("com/goodcontent/threads/$name*.class")
    }
}

val compiledRefmap = layout.buildDirectory.file("tmp/compileJava/compileJava-refmap.json")
val runtimeArchive = layout.buildDirectory.file("reobfJar/output.jar")
val canonicalArchive = layout.buildDirectory.file("libs/${base.archivesName.get()}-$version.jar")
tasks.named<Jar>("jar") {
    destinationDirectory.set(layout.buildDirectory.dir("intermediate-jars"))
    dependsOn(tasks.named("compileJava"))
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    from(compiledRefmap) { rename { "threads.refmap.json" } }
    finalizedBy("reobfJar")
}
tasks.named<Jar>("jarJar") { destinationDirectory.set(layout.buildDirectory.dir("intermediate-jars")) }
val runtimeCheck = file("gradle/check-runtime-archive.py")
val validateRuntimeArchive by tasks.registering(Exec::class) {
    dependsOn(tasks.named("reobfJar"))
    inputs.files(runtimeArchive, compiledRefmap, runtimeCheck)
    commandLine("python3", "-B", runtimeCheck, runtimeArchive.get().asFile, compiledRefmap.get().asFile)
}
val stageRuntimeJar by tasks.registering {
    group = "build"
    description = "Stages the verified reobfuscated runtime jar at its canonical filename."
    dependsOn(validateRuntimeArchive)
    inputs.file(runtimeArchive)
    outputs.file(canonicalArchive)
    doLast {
        val target = canonicalArchive.get().asFile.toPath()
        Files.createDirectories(target.parent)
        val temporary = Files.createTempFile(target.parent, ".threads-runtime-", ".part")
        try {
            val source = runtimeArchive.get().asFile.toPath()
            Files.copy(source, temporary, StandardCopyOption.REPLACE_EXISTING)
            check(Files.mismatch(source, temporary) == -1L) { "Runtime copy differs from the reobfuscated artifact" }
            Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
        } finally { Files.deleteIfExists(temporary) }
    }
}

tasks.named("assemble") {
    dependsOn(stageRuntimeJar)
}

// Source-only five-aspect compilation against current Physiology classes, not an
// unapproved new runtime JAR. Normal release builds keep their existing dependencies.
val physiologyCompileClasses = providers.gradleProperty("physiologyCompileClasses").map { file(it) }
tasks.withType<JavaCompile>().configureEach { options.release.set(17) }
tasks.register<JavaCompile>("compilePhysiologySourceCompatibility") {
    description = "Checks the current Physiology API without compiling any shipping classes against it."
    source(sourceSets.main.get().allJava)
    classpath = files(physiologyCompileClasses) + sourceSets.main.get().compileClasspath
    javaCompiler.set(tasks.named<JavaCompile>("compileJava").flatMap { it.javaCompiler })
    options.compilerArgs.add("-proc:none")
    destinationDirectory.set(layout.buildDirectory.dir("source-check/physiology/classes"))
    doFirst {
        require(physiologyCompileClasses.orNull?.isDirectory == true) { "Supply -PphysiologyCompileClasses=<compiled classes directory>" }
    }
}

tasks.named<JavaCompile>("compileJava") {
    // Incremental javac can compile only non-Mixin sources and omit the generated refmap.
    // The staged JAR must always contain mappings for its accessor mixin.
    options.isIncremental = false
    outputs.files(compiledRefmap, layout.buildDirectory.file("tmp/compileJava/compileJava-mappings.tsrg"))
}

tasks.test {
    val optionalCompileClasspath = configurations.compileClasspath.get()
    inputs.files(optionalCompileClasspath).withPropertyName("nativeHookClassBytes").withNormalizer(ClasspathNormalizer::class.java)
    doFirst { systemProperty("threads.optionalCompileClasspath", optionalCompileClasspath.asPath) }
    useJUnitPlatform()
    finalizedBy(tasks.jacocoTestReport)
}

val verifyNoReflection by tasks.registering(JavaExec::class) {
    group = "verification"
    description = "Rejects symbolic runtime reflection in compiled main, test and fixture classes."
    val checkedClasses = files(sourceSets.map { it.output.classesDirs })
    dependsOn(checkedClasses)
    inputs.files(checkedClasses)
    classpath = sourceSets.test.get().runtimeClasspath
    mainClass.set("com.goodcontent.threads.ReflectionBoundary")
    argumentProviders.add(CommandLineArgumentProvider { checkedClasses.files.sorted().map { it.absolutePath } })
}

tasks.named("check") {
    dependsOn(verifyNoReflection)
}

tasks.register("headlessGameTest") {
    group = "verification"
    description = "Runs Forge game tests in a headless dedicated server."
    dependsOn(tasks.named("runGameTestServer"))
}

tasks.register("verifyFast") {
    group = "verification"
    description = "Runs deterministic unit/resource checks without Forge game tests."
    dependsOn(tasks.named("check"))
    dependsOn(tasks.named("compilePackIntegrationJava"))
}

tasks.register("verifyFull") {
    group = "verification"
    description = "Runs the full verification lane including headless Forge game tests."
    dependsOn(tasks.named("verifyFast"))
    dependsOn(tasks.named("headlessGameTest"))
    dependsOn("verifyRuntimeJar")
}

val verifyRuntimeJar by tasks.registering {
    group = "verification"
    description = "Checks that the staged artifact is exactly the verified reobfuscated archive."
    dependsOn(stageRuntimeJar)
    inputs.files(canonicalArchive, runtimeArchive)
    doLast {
        check(Files.mismatch(canonicalArchive.get().asFile.toPath(), runtimeArchive.get().asFile.toPath()) == -1L) {
            "Staged artifact is not the verified reobfuscated archive"
        }
    }
}

tasks.processResources {
    val props = mapOf(
        "minecraft_version" to project.property("minecraft_version"),
        "forge_version" to project.property("forge_version"),
        "mod_id" to project.property("mod_id"),
        "mod_name" to project.property("mod_name"),
        "mod_version" to project.property("mod_version")
    )
    inputs.properties(props)
    filesMatching(listOf("META-INF/mods.toml", "pack.mcmeta")) {
        expand(props)
    }
}

apply(from = "gradle/gametest-evidence.gradle")
