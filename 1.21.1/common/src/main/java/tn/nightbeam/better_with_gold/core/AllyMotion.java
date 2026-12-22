package tn.nightbeam.better_with_gold.core;

/**
 * The part of a sellsword's animation that needs memory: how far it is into its fighting stance, its current attack and
 * how it leans into a turn. One per ally, ticked on the client only and read with a partial tick by the renderer, so
 * nothing snaps from one pose to the next. Plain Java; {@link AllyPose} turns these numbers into a pose.
 */
public final class AllyMotion {
	/** Length of one attack. Longer than vanilla's 6-tick swing, so there is time for a follow-through. */
	public static final int ATTACK_TICKS = 10;
	/** Different cuts a sellsword goes through when it keeps attacking. */
	public static final int CUTS = 3;
	/** An attack this long after the last one starts again with the first cut. */
	private static final int COMBO_TICKS = 40;

	private float stance;
	private float stanceO;
	private float air;
	private float airO;
	private float lean;
	private float leanO;
	private float lastYaw = Float.NaN;
	private float lastSwing;
	private int attackTick = -1;
	private int sinceAttack = COMBO_TICKS;
	private int cut = -1;
	private boolean offhand;

	/**
	 * Advances one client tick.
	 *
	 * @param fighting whether the ally has an enemy
	 * @param swing    vanilla's swing progress (0 when idle): a new swing starts an attack
	 * @param offhandSwing whether that swing is the off hand's (the Bulwark's Challenge)
	 * @param bodyYaw  body rotation in degrees
	 * @param grounded whether the ally stands on something (or swims or rides)
	 */
	public void tick(boolean fighting, float swing, boolean offhandSwing, float bodyYaw, boolean grounded) {
		stanceO = stance;
		airO = air;
		leanO = lean;
		stance = approach(stance, fighting ? 1 : 0, fighting ? 0.3F : 0.12F);
		air = approach(air, grounded ? 0 : 1, grounded ? 0.45F : 0.25F);
		float turn = Float.isNaN(lastYaw) ? 0 : wrap(bodyYaw - lastYaw);
		lastYaw = bodyYaw;
		lean = approach(lean, Math.max(-1, Math.min(1, turn / 18F)), 0.25F);
		if (attackTick >= 0 && ++attackTick >= ATTACK_TICKS) {
			attackTick = -1;
		}
		sinceAttack = Math.min(COMBO_TICKS, sinceAttack + 1);
		if (swing > 0 && (lastSwing <= 0 || swing < lastSwing)) {
			attack(offhandSwing);
		}
		lastSwing = swing;
	}

	private void attack(boolean withOffhand) {
		offhand = withOffhand;
		if (!withOffhand) {
			cut = sinceAttack >= COMBO_TICKS ? 0 : (cut + 1) % CUTS;
		}
		// An attack that cuts another one short skips the wind-up, which is already behind it.
		attackTick = attackTick >= 0 ? 1 : 0;
		sinceAttack = 0;
	}

	/** 0 at rest, 1 in the fighting stance. */
	public float stance(float partial) {
		return stanceO + (stance - stanceO) * partial;
	}

	/** 0 on the ground, 1 in the air. */
	public float air(float partial) {
		return airO + (air - airO) * partial;
	}

	/** -1 to 1: how hard the ally is turning, for leaning into the turn. */
	public float lean(float partial) {
		return leanO + (lean - leanO) * partial;
	}

	/** Progress of the current attack from 0 to 1, or -1 when there is none. */
	public float attack(float partial) {
		return attackTick < 0 ? -1 : Math.min(1, (attackTick + partial) / ATTACK_TICKS);
	}

	/** Which of the {@link #CUTS} the current attack is. */
	public int cut() {
		return Math.max(0, cut);
	}

	public boolean offhand() {
		return offhand;
	}

	private static float approach(float value, float target, float rate) {
		float next = value + (target - value) * rate;
		return Math.abs(target - next) < 0.002F ? target : next;
	}

	private static float wrap(float degrees) {
		float d = degrees % 360F;
		return d >= 180F ? d - 360F : d < -180F ? d + 360F : d;
	}
}
