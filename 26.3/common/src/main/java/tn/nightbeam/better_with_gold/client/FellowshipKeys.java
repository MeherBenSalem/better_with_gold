package tn.nightbeam.better_with_gold.client;

import tn.nightbeam.better_with_gold.Constants;
import tn.nightbeam.better_with_gold.compat.Compat;
import tn.nightbeam.better_with_gold.net.Net;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Key bindings: hold G for the command wheel, U for the roster, and five unbound sellsword slots. Minecraft 26.3 edition. */
public final class FellowshipKeys {
	public static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(Compat.id(Constants.MOD_ID, "fellowship"));
	public static final KeyMapping WHEEL = new KeyMapping("key.better_with_gold.command_wheel", InputConstants.KEY_G, CATEGORY);
	public static final KeyMapping ROSTER = new KeyMapping("key.better_with_gold.roster", InputConstants.KEY_U, CATEGORY);
	/** Unbound until the player picks a key in Controls. */
	public static final KeyMapping TOGGLE_PARTY_FRAMES = new KeyMapping("key.better_with_gold.toggle_party_frames", InputConstants.UNKNOWN.getValue(), CATEGORY);
	/** Unbound until the player picks a key in Controls. Moves the party frames to the next corner. */
	public static final KeyMapping MOVE_PARTY_FRAMES = new KeyMapping("key.better_with_gold.move_party_frames", InputConstants.UNKNOWN.getValue(), CATEGORY);
	/** Sellsword slots 1 to 5, unbound until the player picks keys in Controls. Each summons or stows its ally. */
	public static final KeyMapping[] SLOTS = new KeyMapping[5];

	static {
		for (int i = 0; i < SLOTS.length; i++) {
			SLOTS[i] = new KeyMapping("key.better_with_gold.slot_" + (i + 1), InputConstants.UNKNOWN.getValue(), CATEGORY);
		}
	}

	static {
		tn.nightbeam.better_with_gold.core.HudPrefs.setFile(() -> tn.nightbeam.better_with_gold.platform.Services.PLATFORM.configDirectory()
				.resolve(tn.nightbeam.better_with_gold.Constants.MOD_ID).resolve("client.json"));
	}

	private FellowshipKeys() {
	}

	public static List<KeyMapping> all() {
		List<KeyMapping> all = new ArrayList<>(List.of(WHEEL, ROSTER, TOGGLE_PARTY_FRAMES, MOVE_PARTY_FRAMES));
		all.addAll(Arrays.asList(SLOTS));
		return all;
	}

	public static void tick(Minecraft minecraft) {
		if (minecraft.player == null) {
			return;
		}
		while (WHEEL.consumeClick()) {
			if (minecraft.gui.screen() == null) {
				Entity target = minecraft.crosshairPickEntity;
				minecraft.gui.setScreen(new CommandWheelScreen(target == null ? -1 : target.getId(), target == null ? "" : target.getName().getString()));
			}
		}
		while (TOGGLE_PARTY_FRAMES.consumeClick()) {
			tn.nightbeam.better_with_gold.core.HudPrefs.togglePartyFrames();
		}
		while (MOVE_PARTY_FRAMES.consumeClick()) {
			tn.nightbeam.better_with_gold.core.HudPrefs.movePartyFrames();
		}
		for (int i = 0; i < SLOTS.length; i++) {
			while (SLOTS[i].consumeClick()) {
				JsonObject msg = Net.message(Net.SLOT_TOGGLE);
				msg.addProperty("s", i + 1);
				ClientFellowship.send(msg);
			}
		}
		while (ROSTER.consumeClick()) {
			if (minecraft.gui.screen() == null) {
				ScreenOpener.openRoster("");
			}
		}
	}
}
