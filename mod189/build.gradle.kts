// Bonth Client para Minecraft 1.8.9 (Forge). Se compila con Java 17 pero el resultado es Java 8, como pide la 1.8.9.
plugins {
    java
    id("gg.essential.loom") version "0.10.0.+"
    id("dev.architectury.architectury-pack200") version "0.1.3"
}

group = "bonth"
version = "0.2.0"
base { archivesName.set("bonth-client") }

loom {
    forge {
        pack200Provider.set(dev.architectury.pack200.java.Pack200Adapter())
    }
}

repositories {
    mavenCentral()
    maven("https://repo.spongepowered.org/maven/")
}

dependencies {
    minecraft("com.mojang:minecraft:1.8.9")
    mappings("de.oceanlabs.mcp:mcp_stable:22-1.8.9")
    forge("net.minecraftforge:forge:1.8.9-11.15.1.2318-1.8.9")
}


tasks.withType(JavaCompile::class) {
    options.encoding = "UTF-8"
    options.release.set(8)
}

// El jar sin remapear va aparte; el que se usa en el juego es build/libs/bonth-client-0.2.0.jar
tasks.jar { archiveClassifier.set("dev") }
