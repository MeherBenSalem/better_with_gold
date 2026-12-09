package tn.nightbeam.better_with_gold.core;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Supplier;

/**
 * Each player's own HUD choices, kept on their computer in config/better_with_gold/client.json. For now only
 * whether the party frames in the top-left corner are shown. A missing or broken file means "shown".
 */
public final class HudPrefs {
	private static Supplier<Path> fileSupplier;
	private static Path file;
	private static Boolean showPartyFrames;

	private HudPrefs() {
	}

	/** Where client.json lives; the client sets this once at start-up. */
	public static void setFile(Supplier<Path> supplier) {
		fileSupplier = supplier;
		file = null;
		showPartyFrames = null;
	}

	public static boolean showPartyFrames() {
		if (showPartyFrames == null) {
			showPartyFrames = read(file());
		}
		return showPartyFrames;
	}

	/** Shows the party frames if they were hidden, hides them if they were shown, and saves the choice. */
	public static boolean togglePartyFrames() {
		boolean shown = !showPartyFrames();
		showPartyFrames = shown;
		write(file(), shown);
		return shown;
	}

	private static Path file() {
		if (file == null && fileSupplier != null) {
			try {
				file = fileSupplier.get();
			} catch (RuntimeException ex) {
				file = null;
			}
		}
		return file;
	}

	static boolean read(Path path) {
		if (path == null || !Files.isRegularFile(path)) {
			return true;
		}
		try {
			JsonObject json = JsonParser.parseString(Files.readString(path, StandardCharsets.UTF_8)).getAsJsonObject();
			return !json.has("showPartyFrames") || json.get("showPartyFrames").getAsBoolean();
		} catch (IOException | RuntimeException ex) {
			return true;
		}
	}

	static void write(Path path, boolean shown) {
		if (path == null) {
			return;
		}
		try {
			JsonObject json = new JsonObject();
			if (Files.isRegularFile(path)) {
				try {
					json = JsonParser.parseString(Files.readString(path, StandardCharsets.UTF_8)).getAsJsonObject();
				} catch (RuntimeException ex) {
					json = new JsonObject();
				}
			}
			json.addProperty("showPartyFrames", shown);
			Files.createDirectories(path.getParent());
			Files.writeString(path, ClassCatalog.GSON.toJson(json), StandardCharsets.UTF_8);
		} catch (IOException ignored) {
			// A read-only config folder keeps the choice for this session only.
		}
	}
}
