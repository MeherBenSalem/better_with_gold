package tn.nightbeam.better_with_gold.client;

import tn.nightbeam.better_with_gold.Constants;
import tn.nightbeam.better_with_gold.ally.AllyEntity;
import tn.nightbeam.better_with_gold.compat.Compat;
import tn.nightbeam.better_with_gold.core.AllyMotion;
import tn.nightbeam.better_with_gold.core.AllyPose;
import tn.nightbeam.better_with_gold.core.Role;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidArmorModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.HashMap;
import java.util.Map;

/** Allies use the player model with a skin per class and variant, plus worn armour. Minecraft 1.20.1 edition. */
public class AllyRenderer extends HumanoidMobRenderer<AllyEntity, PlayerModel<AllyEntity>> {
	private static final Map<String, ResourceLocation> TEXTURES = new HashMap<>();

	public AllyRenderer(EntityRendererProvider.Context context) {
		super(context, new Model(context.bakeLayer(ModelLayers.PLAYER)), 0.5F);
		addLayer(new HumanoidArmorLayer<>(this, new HumanoidArmorModel<>(context.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)),
				new HumanoidArmorModel<>(context.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)), context.getModelManager()));
	}

	@Override
	public ResourceLocation getTextureLocation(AllyEntity entity) {
		return texture(entity.classId(), entity.variant());
	}

	static ResourceLocation texture(String classId, int variant) {
		String key = classId + "_" + variant;
		return TEXTURES.computeIfAbsent(key, k -> {
			ResourceLocation id = Compat.id(Constants.MOD_ID, "textures/entity/ally/" + k + ".png");
			if (Minecraft.getInstance().getResourceManager().getResource(id).isPresent()) {
				return id;
			}
			ResourceLocation first = Compat.id(Constants.MOD_ID, "textures/entity/ally/" + classId + "_0.png");
			if (Minecraft.getInstance().getResourceManager().getResource(first).isPresent()) {
				return first;
			}
			return Compat.id(Constants.MOD_ID, "textures/entity/ally/bulwark_0.png");
		});
	}

	public static void clearCache() {
		TEXTURES.clear();
	}

	/** Bow pose while fighting with a bow; everything else is Fellowship's own animation ({@link AllyPose}). */
	public static class Model extends PlayerModel<AllyEntity> {
		private final AllyPose pose = new AllyPose();
		private final AllyPose.Input input = new AllyPose.Input();
		private float partialTick;

		public Model(ModelPart root) {
			super(root, false);
		}

		@Override
		public void prepareMobModel(AllyEntity entity, float limbSwing, float limbSwingAmount, float partialTick) {
			this.partialTick = partialTick;
			ItemStack main = entity.getMainHandItem();
			ItemStack off = entity.getOffhandItem();
			HumanoidModel.ArmPose mainPose = main.isEmpty() ? ArmPose.EMPTY : main.is(Items.BOW) && entity.isAggressive() ? ArmPose.BOW_AND_ARROW : ArmPose.ITEM;
			HumanoidModel.ArmPose offPose = off.isEmpty() ? ArmPose.EMPTY : ArmPose.ITEM;
			if (entity.getMainArm() == HumanoidArm.RIGHT) {
				rightArmPose = mainPose;
				leftArmPose = offPose;
			} else {
				leftArmPose = mainPose;
				rightArmPose = offPose;
			}
			super.prepareMobModel(entity, limbSwing, limbSwingAmount, partialTick);
		}

		@Override
		public void setupAnim(AllyEntity entity, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
			// Vanilla does not reset every value this animation changes, and the model is shared by all allies.
			for (ModelPart part : new ModelPart[]{head, body, rightArm, leftArm, rightLeg, leftLeg}) {
				part.resetPose();
			}
			super.setupAnim(entity, limbSwing, limbSwingAmount, age, headYaw, headPitch);
			if (!riding && !young && swimAmount <= 0 && !entity.isFallFlying() && !entity.isDowned() && entity.isAlive()) {
				AllyMotion motion = entity.motion();
				Role role = entity.role();
				input.age = age;
				input.walk = limbSwing;
				input.speed = limbSwingAmount;
				input.stance = motion.stance(partialTick);
				input.air = motion.air(partialTick);
				input.lean = motion.lean(partialTick);
				input.attack = motion.attack(partialTick);
				input.cut = motion.cut();
				input.offhandAttack = motion.offhand();
				input.style = role == Role.HEALER || role == Role.CASTER ? AllyPose.Style.CAST : AllyPose.Style.CUT;
				input.leftHanded = entity.getMainArm() == HumanoidArm.LEFT;
				input.armed = !entity.getMainHandItem().isEmpty();
				input.shield = !entity.getOffhandItem().isEmpty();
				input.aiming = rightArmPose == ArmPose.BOW_AND_ARROW || leftArmPose == ArmPose.BOW_AND_ARROW;
				pose.rest();
				read(head, pose.head);
				if (input.aiming) {
					read(rightArm, pose.rightArm);
					read(leftArm, pose.leftArm);
				}
				pose.animate(input);
				write(pose.head, head);
				write(pose.body, body);
				write(pose.rightArm, rightArm);
				write(pose.leftArm, leftArm);
				write(pose.rightLeg, rightLeg);
				write(pose.leftLeg, leftLeg);
			}
			hat.copyFrom(head);
			jacket.copyFrom(body);
			rightSleeve.copyFrom(rightArm);
			leftSleeve.copyFrom(leftArm);
			rightPants.copyFrom(rightLeg);
			leftPants.copyFrom(leftLeg);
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
}
