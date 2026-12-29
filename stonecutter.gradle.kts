stonecutter active "26.4.1"

stonecutter parameters {
    replacements {
        // Renamed in 1.21.11
        string(current.parsed >= "1.21.11") {
            replace("ResourceLocation", "Identifier")
        }
        // Moved in 1.21.9
        string(current.parsed >= "1.21.9") {
            replace("net.minecraft.client.resources.PlayerSkin", "net.minecraft.world.entity.player.PlayerSkin")
        }
    }
}
