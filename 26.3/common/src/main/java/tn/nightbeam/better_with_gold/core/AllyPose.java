package tn.nightbeam.better_with_gold.core;

/**
 * How a sellsword stands, walks, runs and strikes. Works on plain numbers in vanilla's player-model units (sixteenths of
 * a block, y down, facing -z), so the same animation runs on every Minecraft version: each version's model copies its
 * parts in, calls {@link #animate} after vanilla has posed the model, and copies them back.
 *
 * <p>The upper body turns around the hips and carries the shoulders and head with it, which vanilla's flat model does
 * not do by itself. Vanilla keeps the head's look direction and the arms of an ally that aims a bow.
 */
public final class AllyPose {
	/** One model part: pivot and rotation. */
	public static final class Part {
		public float x;
		public float y;
		public float z;
		public float xRot;
		public float yRot;
		public float zRot;

		public Part set(float x, float y, float z, float xRot, float yRot, float zRot) {
			this.x = x;
			this.y = y;
			this.z = z;
			this.xRot = xRot;
			this.yRot = yRot;
			this.zRot = zRot;
			return this;
		}
	}

	/** What the main hand does when it swings. */
	public enum Style {
		/** Swords, axes and anything else that hits: three cuts in turn. */
		CUT,
		/** Menders and Arcanists: the arm goes up and forward. */
		CAST
	}

	/** Everything the pose depends on in one frame. */
	public static final class Input {
		/** Age in ticks, with the partial tick. */
		public float age;
		/** Vanilla's walk animation position and speed. */
		public float walk;
		public float speed;
		/** From {@link AllyMotion}. */
		public float stance;
		public float air;
		public float lean;
		public float attack = -1;
		public int cut;
		public boolean offhandAttack;
		public Style style = Style.CUT;
		public boolean leftHanded;
		public boolean armed;
		public boolean shield;
		/** The arms are aiming a bow: vanilla poses them. */
		public boolean aiming;
	}

	public final Part head = new Part();
	public final Part body = new Part();
	public final Part rightArm = new Part();
	public final Part leftArm = new Part();
	public final Part rightLeg = new Part();
	public final Part leftLeg = new Part();

	private static final float HIP = 12;
	private static final float SHOULDER_X = 5;
	private static final float SHOULDER_Y = 10;

	/** Main arm at the start and the end of each cut (pitch, yaw), then the torso's turn and bend at both ends. */
	private static final float[][] CUT_KEYS = {
			{-2.35F, 0.55F, -0.70F, -0.95F, 0.45F, -0.40F, -0.02F, 0.22F}, // down across the body
			{-1.15F, -1.10F, -1.50F, 0.75F, -0.45F, 0.42F, 0.08F, 0.10F}, // backhand, back out again
			{-2.95F, 0.05F, -0.55F, -0.15F, 0.12F, -0.12F, -0.16F, 0.36F}, // overhead
	};
	private static final float[] CAST_KEYS = {-2.50F, 0.25F, -1.50F, -0.05F, 0.20F, -0.18F, -0.10F, 0.12F};

	/** The model standing still, as vanilla builds it. */
	public AllyPose rest() {
		head.set(0, 0, 0, 0, 0, 0);
		body.set(0, 0, 0, 0, 0, 0);
		rightArm.set(-SHOULDER_X, 2, 0, 0, 0, 0);
		leftArm.set(SHOULDER_X, 2, 0, 0, 0, 0);
		rightLeg.set(-1.9F, HIP, 0, 0, 0, 0);
		leftLeg.set(1.9F, HIP, 0, 0, 0, 0);
		return this;
	}

	public void animate(Input in) {
		// main-hand side: 1 for the right, -1 for the left
		float m = in.leftHanded ? -1 : 1;
		float speed = clamp(in.speed, 0, 1);
		float run = smooth((speed - 0.55F) / 0.45F);
		float still = 1 - speed;
		float air = clamp(in.air, 0, 1);
		float ground = 1 - air;
		float stance = clamp(in.stance, 0, 1);
		float planted = stance * still * ground;
		float p = in.walk * 0.6662F;
		float sin = sin(p);
		float cos = cos(p);
		float gait = speed * ground;

		// attack: blend in fast, strike, hold the follow-through for a moment, then settle
		float hit = 0;
		float strike = 0;
		if (in.attack >= 0) {
			hit = smooth(in.attack / 0.12F) * (1 - smooth((in.attack - 0.55F) / 0.45F));
			strike = easeOut((in.attack - 0.08F) / 0.36F);
		}

		// legs: a real step, with the foot lifted on its way forward and the hips dropping as the legs part
		float stride = (0.80F + 0.25F * run) * gait;
		float rightX = cos * stride;
		float leftX = -cos * stride;
		float liftRight = Math.max(0, sin) * (1.3F + 1.2F * run) * gait;
		float liftLeft = Math.max(0, -sin) * (1.3F + 1.2F * run) * gait;
		float drop = HIP * (1 - cos(stride * cos)) * 0.6F;
		float idle = still * ground;
		float shift = sin(in.age * 0.035F) * 0.35F * idle * (1 - stance);
		float mainLeg = 0.24F * planted + 0.30F * hit * idle + 0.35F * air;
		float offLeg = -0.28F * planted - 0.40F * hit * idle - 0.45F * air;
		rightX += in.leftHanded ? offLeg : mainLeg;
		leftX += in.leftHanded ? mainLeg : offLeg;
		drop += 0.55F * planted + 0.5F * hit * idle;
		float spread = 0.035F * idle + 0.05F * planted + 0.08F * air;
		pose(rightLeg, 0, drop - liftRight, 0, rightX, rightLeg.yRot * 0.3F + 0.04F * idle, spread);
		pose(leftLeg, 0, drop - liftLeft, 0, leftX, leftLeg.yRot * 0.3F - 0.04F * idle, -spread);

		// torso, turning around the hips
		float breath = sin(in.age * 0.09F);
		float[] keys = in.style == Style.CAST ? CAST_KEYS : CUT_KEYS[Math.floorMod(in.cut, CUT_KEYS.length)];
		float pitch = 0.04F * gait + 0.17F * run * ground + 0.10F * stance * ground + 0.012F * breath * idle + 0.06F * air;
		float yaw = -cos * 0.17F * gait + (0.26F * planted + 0.08F * stance * gait) * m;
		float roll = sin * 0.045F * gait + in.lean * 0.16F * speed + shift * 0.05F;
		if (in.offhandAttack) {
			pitch += hit * lerp(0, 0.16F, strike);
			yaw += hit * lerp(-0.10F, 0.45F, strike) * m;
		} else {
			pitch += hit * lerp(keys[6], keys[7], strike);
			yaw = lerp(yaw, lerp(keys[4], keys[5], strike) * m, hit);
		}
		float hipX = shift;
		float hipZ = -1.4F * hit * strike;
		float bounce = stance * still * (float) Math.abs(Math.sin(in.age * 0.11F)) * 0.25F;
		float hipY = HIP + drop + bounce - 0.12F * breath * idle;
		float[] neck = attach(0, -HIP, pitch, yaw, roll);
		body.x += neck[0] + hipX;
		body.y += neck[1] + hipY;
		body.z += neck[2] + hipZ;
		body.xRot = pitch;
		body.yRot = yaw;
		body.zRot = roll;
		// the head stays on the shoulders but keeps looking where vanilla points it
		head.x += neck[0] + hipX;
		head.y += neck[1] + hipY;
		head.z += neck[2] + hipZ;
		head.zRot += roll * 0.5F;
		shoulder(rightArm, -SHOULDER_X, pitch, yaw, roll, hipX, hipY, hipZ);
		shoulder(leftArm, SHOULDER_X, pitch, yaw, roll, hipX, hipY, hipZ);
		if (in.aiming) {
			return;
		}

		// arms: they trail the legs a little, and hang loosely when there is nothing to do
		float swing = cos(p - 0.35F) * (0.75F + 0.25F * run) * gait;
		float hang = sin(in.age * 0.067F) * 0.05F;
		float open = 0.07F + 0.03F * cos(in.age * 0.09F) + 0.05F * run + 0.45F * air;
		float mainX = -swing * m * (in.armed ? 0.6F : 1) + hang - (in.armed ? 0.24F : 0.02F) - 0.25F * run - 0.35F * air;
		float mainY = 0;
		float mainZ = open;
		float offX = swing * m * (in.shield ? 0.55F : 1) - hang - (in.shield ? 0.24F : 0.02F) - 0.20F * run - 0.35F * air;
		float offY = 0;
		float offZ = -open;
		// fighting stance: weapon up, shield in front
		float ready = stance * (1 - 0.35F * gait);
		float sway = sin(in.age * 0.22F) * 0.035F;
		mainX = lerp(mainX, (in.style == Style.CAST ? -1.05F : -0.82F) + sway, ready);
		mainY = lerp(mainY, -0.18F, ready);
		mainZ = lerp(mainZ, 0.10F, ready);
		offX = lerp(offX, (in.shield ? -0.98F : -0.50F) - sway, ready);
		offY = lerp(offY, in.shield ? 0.48F : 0.22F, ready);
		offZ = lerp(offZ, -0.08F, ready);
		if (hit > 0) {
			if (in.offhandAttack) {
				offX = lerp(offX, lerp(-0.80F, -1.50F, strike), hit);
				offY = lerp(offY, lerp(0.75F, 0.10F, strike), hit);
				mainX = lerp(mainX, -0.35F, hit * 0.7F);
			} else {
				mainX = lerp(mainX, lerp(keys[0], keys[2], strike), hit);
				mainY = lerp(mainY, lerp(keys[1], keys[3], strike), hit);
				mainZ = lerp(mainZ, 0, hit);
				// the other arm goes back for balance, unless it carries a shield
				offX = lerp(offX, in.style == Style.CAST ? -0.75F : in.shield ? -0.70F : 0.45F, hit * 0.8F);
				offZ = lerp(offZ, -0.28F, hit * 0.8F);
			}
		}
		Part main = in.leftHanded ? leftArm : rightArm;
		Part off = in.leftHanded ? rightArm : leftArm;
		// an arm raised to strike keeps its own height; a hanging one follows the bend of the back
		float follow = 0.6F * (1 - 0.7F * Math.max(hit, ready));
		main.xRot = mainX + pitch * follow;
		main.yRot = mainY * m + yaw;
		main.zRot = mainZ * m + roll * 0.6F;
		off.xRot = offX + pitch * follow;
		off.yRot = offY * m + yaw;
		off.zRot = offZ * m + roll * 0.6F;
	}

	private static void pose(Part part, float dx, float dy, float dz, float xRot, float yRot, float zRot) {
		part.x += dx;
		part.y += dy;
		part.z += dz;
		part.xRot = xRot;
		part.yRot = yRot;
		part.zRot = zRot;
	}

	private static void shoulder(Part arm, float side, float pitch, float yaw, float roll, float hipX, float hipY, float hipZ) {
		float[] at = attach(side, -SHOULDER_Y, pitch, yaw, roll);
		// vanilla's pivot is (side, 2, 0); keep anything it added on top
		arm.x += at[0] - side + hipX;
		arm.y += at[1] - (HIP - SHOULDER_Y) + hipY;
		arm.z += at[2] + hipZ;
	}

	/** Where a point of the torso (relative to the hips) ends up, in the order the model applies rotations: x, y, z. */
	private static float[] attach(float x, float y, float pitch, float yaw, float roll) {
		float y1 = y * cos(pitch);
		float z1 = y * sin(pitch);
		float x2 = x * cos(yaw) + z1 * sin(yaw);
		float z2 = -x * sin(yaw) + z1 * cos(yaw);
		return new float[] {x2 * cos(roll) - y1 * sin(roll), x2 * sin(roll) + y1 * cos(roll), z2};
	}

	private static float sin(float a) {
		return (float) Math.sin(a);
	}

	private static float cos(float a) {
		return (float) Math.cos(a);
	}

	private static float lerp(float a, float b, float t) {
		return a + (b - a) * t;
	}

	private static float clamp(float v, float min, float max) {
		return Math.max(min, Math.min(max, v));
	}

	private static float smooth(float t) {
		float c = clamp(t, 0, 1);
		return c * c * (3 - 2 * c);
	}

	private static float easeOut(float t) {
		float u = 1 - clamp(t, 0, 1);
		return 1 - u * u * u;
	}
}
