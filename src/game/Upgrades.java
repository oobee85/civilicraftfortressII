package game;

import java.io.Serializable;

public class Upgrades implements Serializable {

	public static final int MAX_HEALTH_SCALE = 50;
	public static final int HEALING_SPEED_SCALE = -10;
	public static final int MOVEMENT_SPEED_SCALE = -5;
	public static final int TRAINING_SPEED_SCALE = -50;
	public static final int MELEE_ATTACK_DAMAGE_SCALE = 10;
	public static final int ATTACK_SPEED_SCALE = -5;
	public static final int PROJECTILE_DAMAGE_SCALE = 15;

	
	// TODO make these private and make getter functions that do the math to apply
	public int meleeAttackDamage;
	public int attackSpeed;
	public int maxHealth;
	public int healingSpeed;
	// TODO consider making move speed a percentage speedup
	public int movementSpeed;
	public int trainingSpeed;
	public int lifesteal;
	public int projectileDamage;
}
