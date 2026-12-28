package rogo.deathanimations.client;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.repository.PackRepository;
import rogo.deathanimations.DeathAnimations;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

/**
 * "Custom sounds": .ogg files you put in config/rogos-death-animations/sounds.
 * Minecraft can only play sounds from resource packs, so we build a small pack from that folder,
 * turn it on and reload (like F3+T).
 */
public final class MySounds {
	public static final String PACK_FOLDER = "Rogos Death Animations - Custom sounds";
	/** the pack's old name (before 1.0), removed when we build the new one */
	private static final String OLD_PACK_FOLDER = "Rogos Death Animations - My sounds";
	private static final String NAMESPACE = "rogos-death-animations";
	private static List<String> ids = new ArrayList<>();

	private MySounds() {
	}

	/** Where you put your .ogg files. */
	public static Path folder() {
		return FabricLoader.getInstance().getConfigDir().resolve("rogos-death-animations").resolve("sounds");
	}

	private static Path packDir() {
		return FabricLoader.getInstance().getGameDir().resolve("resourcepacks").resolve(PACK_FOLDER);
	}

	/** The sound ids of your sounds (as of the last build), A to Z. */
	public static List<String> ids() {
		return ids;
	}

	/** "My Kill!.ogg" -> "my_kill" (Minecraft only allows a-z, 0-9, _ and - in names) */
	static String cleanName(String fileName) {
		String base = fileName.substring(0, fileName.length() - 4).toLowerCase(Locale.ROOT);
		String clean = base.replaceAll("[^a-z0-9_-]+", "_").replaceAll("_+", "_").replaceAll("^_|_$", "");
		return clean.isEmpty() ? "sound" : clean;
	}

	/** True if the sounds pack is turned on in Resource Packs (without it, your own sounds can't play). */
	public static boolean packOn() {
		return Minecraft.getInstance().getResourcePackRepository().getSelectedIds().contains("file/" + PACK_FOLDER);
	}

	/** Copies your .ogg files into the pack and writes its sound list. Returns how many sounds there are. */
	public static int build() {
		List<String> found = new ArrayList<>();
		try {
			Files.createDirectories(folder());
			// the pack used to be called "My sounds": remove that old copy (the mod made it, nothing of yours is in it)
			Path oldPack = packDir().getParent().resolve(OLD_PACK_FOLDER);
			if (Files.exists(oldPack)) {
				try (Stream<Path> walk = Files.walk(oldPack)) {
					for (Path p : walk.sorted(Comparator.reverseOrder()).toList()) Files.deleteIfExists(p);
				}
			}
			Path pack = packDir();
			Path soundsDir = pack.resolve("assets").resolve(NAMESPACE).resolve("sounds").resolve("my");
			// start clean, so removed files disappear too
			if (Files.exists(soundsDir)) {
				try (Stream<Path> old = Files.walk(soundsDir)) {
					for (Path p : old.sorted(Comparator.reverseOrder()).toList()) Files.deleteIfExists(p);
				}
			}
			Files.createDirectories(soundsDir);

			StringBuilder json = new StringBuilder("{\n");
			try (Stream<Path> files = Files.list(folder())) {
				for (Path file : files.sorted().toList()) {
					String name = file.getFileName().toString();
					if (!Files.isRegularFile(file) || !name.toLowerCase(Locale.ROOT).endsWith(".ogg")) continue;
					String clean = cleanName(name);
					String unique = clean;
					for (int i = 2; found.contains(NAMESPACE + ":my." + unique); i++) unique = clean + "_" + i;
					Files.copy(file, soundsDir.resolve(unique + ".ogg"));
					if (!found.isEmpty()) json.append(",\n");
					json.append("  \"my.").append(unique).append("\": {\"sounds\": [\"")
							.append(NAMESPACE).append(":my/").append(unique).append("\"]}");
					found.add(NAMESPACE + ":my." + unique);
				}
			}
			json.append("\n}\n");
			Files.writeString(pack.resolve("assets").resolve(NAMESPACE).resolve("sounds.json"), json.toString(), StandardCharsets.UTF_8);
			// formats 34 (1.21.1) to 104 (26.4.1): old versions read pack_format + supported_formats, new ones min/max_format
			Files.writeString(pack.resolve("pack.mcmeta"), """
					{
					  "pack": {
					    "description": "Custom sounds for Rogo's Death Animations",
					    "pack_format": 34,
					    "supported_formats": [34, 104],
					    "min_format": 34,
					    "max_format": 104
					  }
					}
					""", StandardCharsets.UTF_8);
			// the mod's icon as the pack's picture
			FabricLoader.getInstance().getModContainer(DeathAnimations.MOD_ID)
					.flatMap(mod -> mod.findPath("assets/" + NAMESPACE + "/icon.png"))
					.ifPresent(icon -> {
						try {
							Files.copy(icon, pack.resolve("pack.png"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
						} catch (IOException e) {
							DeathAnimations.LOGGER.warn("Couldn't copy the pack icon", e);
						}
					});
		} catch (IOException e) {
			DeathAnimations.LOGGER.warn("Couldn't build the Custom sounds pack", e);
		}
		found.sort(SoundList.BY_NAME);
		ids = found;
		return found.size();
	}

	/** Build the pack, make sure it's turned on, and reload resources so the sounds can play. */
	public static int buildAndReload() {
		int count = build();
		Minecraft mc = Minecraft.getInstance();
		PackRepository repo = mc.getResourcePackRepository();
		repo.reload(); // notice the pack folder (it may be new)
		String id = "file/" + PACK_FOLDER;
		if (repo.isAvailable(id) && !repo.getSelectedIds().contains(id)) {
			List<String> selected = new ArrayList<>(repo.getSelectedIds());
			selected.add(id);
			repo.setSelected(selected);
			mc.options.updateResourcePacks(repo); // saves it and reloads
		} else {
			mc.reloadResourcePacks();
		}
		return count;
	}

	/** Opens the folder in your file explorer. */
	public static void openFolder() {
		try {
			Files.createDirectories(folder());
			String path = folder().toAbsolutePath().toString();
			String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
			ProcessBuilder process = os.contains("win") ? new ProcessBuilder("explorer.exe", path)
					: os.contains("mac") ? new ProcessBuilder("open", path)
					: new ProcessBuilder("xdg-open", path);
			process.start();
		} catch (IOException e) {
			DeathAnimations.LOGGER.warn("Couldn't open the Custom sounds folder", e);
		}
	}
}
