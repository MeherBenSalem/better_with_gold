package tn.nightbeam.better_with_gold.core;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.function.Supplier;

/**
 * Each player's own HUD choices, kept on their computer in config/better_with_gold/client.json: whether the party
 * frames are shown, and which corner of the screen they sit in. A missing or broken file means "shown, top left".
 */
public final class HudPrefs {
	/** Where the party frames sit. The key moves them clockwise, one corner at a time. */
	public enum Corner {
		TOP_LEFT("top_left"), TOP_RIGHT("top_right"), BOTTOM_RIGHT("bottom_right"), BOTTOM_LEFT("bottom_left");

		private final String id;

		Corner(String id) {
			this.id = id;
		}

		public String id() {
			return id;
		}

		public boolean right() {
			return this == TOP_RIGHT || this == BOTTOM_RIGHT;
		}

		public boolean bottom() {
			return this == BOTTOM_RIGHT || this == BOTTOM_LEFT;
		}

		public Corner next() {
			return values()[(ordinal() + 1) % values().length];
		}

		static Corner parse(String id) {
			String key = id == null ? "" : id.trim().toLowerCase(Locale.ROOT).replace('-', '_').replace(' ', '_');
			for (Corner corner : values()) {
				if (corner.id.equals(key)) {
					return corner;
				}
			}
			return TOP_LEFT;
		}
	}

	private static Supplier<Path> fileSupplier;
	private static Path file;
	private static Boolean showPartyFrames;
	private static Corner corner;

	private HudPrefs() {
	}

	/** Where client.json lives; the client sets this once at start-up. */
	public static void setFile(Supplier<Path> supplier) {
		fileSupplier = supplier;
		file = null;
		showPartyFrames = null;
		corner = null;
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
		JsonObject json = load(file());
		json.addProperty("showPartyFrames", shown);
		save(file(), json);
		return shown;
	}

	public static Corner partyFramesCorner() {
		if (corner == null) {
			JsonObject json = load(file());
			corner = json.has("partyFramesCorner") ? Corner.parse(safeString(json, "partyFramesCorner")) : Corner.TOP_LEFT;
		}
		return corner;
	}

	/** Moves the party frames to the next corner, clockwise, and saves the choice. */
	public static Corner movePartyFrames() {
		Corner next = partyFramesCorner().next();
		corner = next;
		JsonObject json = load(file());
		json.addProperty("partyFramesCorner", next.id());
		save(file(), json);
		return next;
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
		JsonObject json = load(path);
		try {
			return !json.has("showPartyFrames") || json.get("showPartyFrames").getAsBoolean();
		} catch (RuntimeException ex) {
			return true;
		}
	}

	private static String safeString(JsonObject json, String key) {
		try {
			return json.get(key).getAsString();
		} catch (RuntimeException ex) {
			return "";
		}
	}

	/** The file's contents, or an empty object when it is missing or broken. */
	private static JsonObject load(Path path) {
		if (path == null || !Files.isRegularFile(path)) {
			return new JsonObject();
		}
		try {
			return JsonParser.parseString(Files.readString(path, StandardCharsets.UTF_8)).getAsJsonObject();
		} catch (IOException | RuntimeException ex) {
			return new JsonObject();
		}
	}

	private static void save(Path path, JsonObject json) {
		if (path == null) {
			return;
		}
		try {
			Files.createDirectories(path.getParent());
			Files.writeString(path, ClassCatalog.GSON.toJson(json), StandardCharsets.UTF_8);
		} catch (IOException ignored) {
			// A read-only config folder keeps the choice for this session only.
		}
	}
}
