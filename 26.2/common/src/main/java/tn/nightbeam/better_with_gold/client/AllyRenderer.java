package tn.nightbeam.better_with_gold.client;

import tn.nightbeam.better_with_gold.Constants;
import tn.nightbeam.better_with_gold.ally.AllyEntity;
import tn.nightbeam.better_with_gold.compat.Compat;
import tn.nightbeam.better_with_gold.core.AllyMotion;
import tn.nightbeam.better_with_gold.core.AllyPose;
import tn.nightbeam.better_with_gold.core.Role;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.ArmorModelSet;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.Items;

import java.util.HashMap;
import java.util.Map;

/**
 * Allies use the player's shape with a skin per class and variant, plus worn armour. The render state is a plain
 * humanoid one: 26.2 and 26.3 send every avatar (player) render state to the player renderer, which would draw the
 * default skin. Minecraft 26.2 edition.
 */
public class AllyRenderer extends HumanoidMobRenderer<AllyEntity, AllyRenderer.State, HumanoidModel<AllyRenderer.State>> {
	private static final Map<String, Identifier> TEXTURES = new HashMap<>();

	public static class State extends HumanoidRenderState {
		public Identifier texture;
		/** What Fellowship's own animation needs; vanilla poses the model alone when {@code animated} is false. */
		public final AllyPose.Input input = new AllyPose.Input();
		public boolean animated;
	}

	/** The player's shape with Fellowship's own animation ({@link AllyPose}). Worn armour uses it too, so it moves along. */
	public static class Model extends HumanoidModel<State> {
		private final AllyPose pose = new AllyPose();

		public Model(ModelPart root) {
			super(root);
		}

		@Override
		public void setupAnim(State state) {
			super.setupAnim(state);
			if (!state.animated) {
				return;
			}
			pose.rest();
			read(head, pose.head);
			if (state.input.aiming) {
				read(rightArm, pose.rightArm);
				read(leftArm, pose.leftArm);
			}
			pose.animate(state.input);
			write(pose.head, head);
			write(pose.body, body);
			write(pose.rightArm, rightArm);
			write(pose.leftArm, leftArm);
			write(pose.rightLeg, rightLeg);
			write(pose.leftLeg, leftLeg);
		}

		/** Keeps the turn vanilla gave a part (head and bow arms). */
		private static void read(ModelPart from, AllyPose.Part to) {
			to.xRot = from.xRot;
			to.yRot = from.yRot;
			to.zRot = from.zRot;
		}

		private static void write(AllyPose.Part from, ModelPart to) {
			to.x = from.x;
			to.y = from.y;
			to.z = from.z;
			to.xRot = from.xRot;
			to.yRot = from.yRot;
			to.zRot = from.zRot;
		}
	}

	public AllyRenderer(EntityRendererProvider.Context context) {
		super(context, new Model(context.bakeLayer(ModelLayers.PLAYER)), 0.5F);
		addLayer(new HumanoidArmorLayer<>(this, ArmorModelSet.bake(ModelLayers.PLAYER_ARMOR, context.getModelSet(), Model::new),
				context.getEquipmentRenderer()));
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(AllyEntity entity, State state, float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		state.texture = texture(entity.classId(), entity.variant());
		state.animated = !state.isPassenger && !state.isBaby && state.swimAmount <= 0 && !state.isFallFlying && !entity.isDowned() && entity.isAlive();
		AllyMotion motion = entity.motion();
		AllyPose.Input input = state.input;
		Role role = entity.role();
		input.age = state.ageInTicks;
		input.walk = state.walkAnimationPos;
		input.speed = state.walkAnimationSpeed;
		input.stance = motion.stance(partialTicks);
		input.air = motion.air(partialTicks);
		input.lean = motion.lean(partialTicks);
		input.attack = motion.attack(partialTicks);
		input.cut = motion.cut();
		input.offhandAttack = motion.offhand();
		input.style = role == Role.HEALER || role == Role.CASTER ? AllyPose.Style.CAST : AllyPose.Style.CUT;
		input.leftHanded = entity.getMainArm() == HumanoidArm.LEFT;
		input.armed = !entity.getMainHandItem().isEmpty();
		input.shield = !entity.getOffhandItem().isEmpty();
		input.aiming = state.rightArmPose == HumanoidModel.ArmPose.BOW_AND_ARROW || state.leftArmPose == HumanoidModel.ArmPose.BOW_AND_ARROW;
	}

	@Override
	public Identifier getTextureLocation(State state) {
		return state.texture != null ? state.texture : texture("bulwark", 0);
	}

	@Override
	protected HumanoidModel.ArmPose getArmPose(AllyEntity mob, HumanoidArm arm) {
		if (mob.getItemHeldByArm(arm).isEmpty()) {
			return HumanoidModel.ArmPose.EMPTY;
		}
		return mob.getMainArm() == arm && mob.isAggressive() && mob.getMainHandItem().is(Items.BOW) ? HumanoidModel.ArmPose.BOW_AND_ARROW : HumanoidModel.ArmPose.ITEM;
	}

	static Identifier texture(String classId, int variant) {
		String key = classId + "_" + variant;
		return TEXTURES.computeIfAbsent(key, k -> {
			Identifier id = Compat.id(Constants.MOD_ID, "textures/entity/ally/" + k + ".png");
			if (Minecraft.getInstance().getResourceManager().getResource(id).isPresent()) {
				return id;
			}
			Identifier first = Compat.id(Constants.MOD_ID, "textures/entity/ally/" + classId + "_0.png");
			if (Minecraft.getInstance().getResourceManager().getResource(first).isPresent()) {
				return first;
			}
			return Compat.id(Constants.MOD_ID, "textures/entity/ally/bulwark_0.png");
		});
	}

	public static void clearCache() {
		TEXTURES.clear();
	}
}
