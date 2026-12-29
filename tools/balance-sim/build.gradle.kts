plugins { kotlin("jvm") version "2.0.0"; application }
repositories { mavenCentral(); google() }
kotlin { jvmToolchain(17) }
sourceSets { main { kotlin.srcDirs("stub", "src", "../../games/legionlanes/src/main/java/com/baraka/game/legionlanes/model", "../../games/legionlanes/src/main/java/com/baraka/game/legionlanes/systems"); kotlin.exclude("**/LanePalette.kt") } }
application { mainClass.set("com.baraka.game.legionlanes.systems.SimMainKt") }
