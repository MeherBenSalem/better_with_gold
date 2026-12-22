package tn.nightbeam.better_with_gold.client;

import tn.nightbeam.better_with_gold.Constants;
import tn.nightbeam.better_with_gold.compat.Compat;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.GameRenderer;
import com.mojang.math.Axis;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Canvas backed by GuiGraphics. Runs of fills and lines are batched into one draw. Minecraft 1.20.1 edition. */
public final class GuiCanvas implements Canvas {
	private static final Map<String, ItemStack> ITEMS = new HashMap<>();
	private static final Map<String, ResourceLocation> TEXTURES = new HashMap<>();
	/** Pixel size of each GUI texture; the wheel art is 512x512. */
	private static final Map<String, Integer> SIZES = Map.of("logo", 128);
	private static final int DEFAULT_SIZE = 512;
	private final GuiGraphics g;
	private final Font font;
	private BufferBuilder batch;

	public GuiCanvas(GuiGraphics g) {
		this.g = g;
		this.font = Minecraft.getInstance().font;
		g.pose().pushPose();
	}

	public void finish() {
		flush();
		g.pose().popPose();
	}

	@Override
	public int width() {
		return g.guiWidth();
	}

	@Override
	public int height() {
		return g.guiHeight();
	}

	private BufferBuilder batch() {
		if (batch == null) {
			batch = Tesselator.getInstance().getBuilder();
			batch.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
		}
		return batch;
	}

	private void quad(float x0, float y0, float x1, float y1, float x2, float y2, float x3, float y3, int c0, int c1, int c2, int c3) {
		Matrix4f m = g.pose().last().pose();
		BufferBuilder b = batch();
		vertex(b, m, x0, y0, c0);
		vertex(b, m, x1, y1, c1);
		vertex(b, m, x2, y2, c2);
		vertex(b, m, x3, y3, c3);
	}

	private static void vertex(BufferBuilder b, Matrix4f m, float x, float y, int argb) {
		b.vertex(m, x, y, 0).color((argb >> 16) & 0xFF, (argb >> 8) & 0xFF, argb & 0xFF, (argb >>> 24) & 0xFF).endVertex();
	}

	private void flush() {
		if (batch == null) {
			return;
		}
		BufferBuilder.RenderedBuffer mesh = batch.end();
		batch = null;
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		RenderSystem.disableCull();
		RenderSystem.setShader(GameRenderer::getPositionColorShader);
		BufferUploader.drawWithShader(mesh);
		RenderSystem.enableCull();
	}

	@Override
	public void fill(float x0, float y0, float x1, float y1, int argb) {
		quad(x0, y0, x0, y1, x1, y1, x1, y0, argb, argb, argb, argb);
	}

	@Override
	public void gradient(float x0, float y0, float x1, float y1, int top, int bottom) {
		quad(x0, y0, x0, y1, x1, y1, x1, y0, top, bottom, bottom, top);
	}

	@Override
	public void line(float x0, float y0, float x1, float y1, float thickness, int argb) {
		float dx = x1 - x0;
		float dy = y1 - y0;
		float length = (float) Math.sqrt(dx * dx + dy * dy);
		if (length < 0.01f) {
			return;
		}
		float nx = -dy / length * thickness / 2;
		float ny = dx / length * thickness / 2;
		quad(x0 + nx, y0 + ny, x1 + nx, y1 + ny, x1 - nx, y1 - ny, x0 - nx, y0 - ny, argb, argb, argb, argb);
	}

	@Override
	public void texture(String name, float x, float y, float w, float h, int argb) {
		flush();
		ResourceLocation id = TEXTURES.computeIfAbsent(name, n -> Compat.id(Constants.MOD_ID, "textures/gui/" + n + ".png"));
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		RenderSystem.setShaderColor(((argb >> 16) & 0xFF) / 255f, ((argb >> 8) & 0xFF) / 255f, (argb & 0xFF) / 255f, ((argb >>> 24) & 0xFF) / 255f);
		g.pose().pushPose();
		g.pose().translate(x, y, 0);
		int size = SIZES.getOrDefault(name, DEFAULT_SIZE);
		g.pose().scale(w / (float) size, h / (float) size, 1);
		g.blit(id, 0, 0, 0f, 0f, size, size, size, size);
		g.pose().popPose();
		RenderSystem.setShaderColor(1, 1, 1, 1);
	}

	@Override
	public void textureRotated(String name, float cx, float cy, float w, float h, float degrees, int argb) {
		flush();
		ResourceLocation id = TEXTURES.computeIfAbsent(name, n -> Compat.id(Constants.MOD_ID, "textures/gui/" + n + ".png"));
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		RenderSystem.setShaderColor(((argb >> 16) & 0xFF) / 255f, ((argb >> 8) & 0xFF) / 255f, (argb & 0xFF) / 255f, ((argb >>> 24) & 0xFF) / 255f);
		int size = SIZES.getOrDefault(name, DEFAULT_SIZE);
		g.pose().pushPose();
		g.pose().translate(cx, cy, 0);
		g.pose().mulPose(Axis.ZP.rotationDegrees(degrees));
		g.pose().translate(-w / 2, -h / 2, 0);
		g.pose().scale(w / (float) size, h / (float) size, 1);
		g.blit(id, 0, 0, 0f, 0f, size, size, size, size);
		g.pose().popPose();
		RenderSystem.setShaderColor(1, 1, 1, 1);
	}

	@Override
	public boolean entity(int entityId, int x0, int y0, int x1, int y1, float mouseX, float mouseY) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null || !(mc.level.getEntity(entityId) instanceof LivingEntity living)) {
			return false;
		}
		flush();
		// the portrait shows no name tag: hide the name for the duration of the draw
		Component name = living.getCustomName();
		boolean visible = living.isCustomNameVisible();
		living.setCustomName(null);
		living.setCustomNameVisible(false);
		try {
			int scale = Math.max(8, (int) ((y1 - y0) / 2.15F));
			int x = (x0 + x1) / 2;
			int y = y1 - (y1 - y0) / 14;
			InventoryScreen.renderEntityInInventoryFollowsMouse(g, x, y, scale, x - mouseX, y - scale * 1.6F - mouseY, living);
		} finally {
			living.setCustomName(name);
			living.setCustomNameVisible(visible);
		}
		return true;
	}

	@Override
	public void item(String itemId, float x, float y, float size) {
		flush();
		ItemStack stack = ITEMS.computeIfAbsent(itemId, Compat::stack);
		g.pose().pushPose();
		g.pose().translate(x, y, 0);
		g.pose().scale(size / 16f, size / 16f, 1);
		g.renderItem(stack, 0, 0);
		g.pose().popPose();
	}

	@Override
	public void stack(ItemStack stack, float x, float y, float size) {
		if (stack.isEmpty()) {
			return;
		}
		flush();
		g.pose().pushPose();
		g.pose().translate(x, y, 0);
		g.pose().scale(size / 16f, size / 16f, 1);
		g.renderItem(stack, 0, 0);
		g.renderItemDecorations(font, stack, 0, 0);
		g.pose().popPose();
	}

	@Override
	public void veil(float x0, float y0, float x1, float y1, int argb) {
		flush();
		g.pose().pushPose();
		// items are drawn at depth 150 and their counts at 200
		g.pose().translate(0, 0, 210);
		fill(x0, y0, x1, y1, argb);
		flush();
		g.pose().popPose();
	}

	@Override
	public void text(String text, float x, float y, float scale, int argb, boolean shadow) {
		if (((argb >>> 24) & 0xFF) < 6 || text.isEmpty()) {
			return;
		}
		flush();
		g.pose().pushPose();
		g.pose().translate(x, y, 0);
		g.pose().scale(scale, scale, 1);
		g.drawString(font, text, 0, 0, argb, shadow);
		g.pose().popPose();
	}

	@Override
	public int textWidth(String text) {
		return font.width(text);
	}

	@Override
	public List<String> wrap(String text, int width) {
		List<String> lines = new ArrayList<>();
		for (FormattedText line : font.getSplitter().splitLines(text, Math.max(10, width), Style.EMPTY)) {
			lines.add(line.getString());
		}
		if (lines.isEmpty()) {
			lines.add("");
		}
		return lines;
	}

	@Override
	public void scissor(int x0, int y0, int x1, int y1) {
		flush();
		g.enableScissor(x0, y0, x1, y1);
	}

	@Override
	public void endScissor() {
		flush();
		g.disableScissor();
	}

	@Override
	public void raise() {
		flush();
		g.pose().translate(0, 0, 250);
	}
}
