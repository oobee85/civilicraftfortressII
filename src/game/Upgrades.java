package game;

import java.io.Serializable;

public class Upgrades implements Serializable {

	public static final transient int MAX_HEALTH_SCALE = 50;
	public static final transient int HEALING_SPEED_SCALE = -10;
	public static final transient int MOVEMENT_SPEED_SCALE = -5;
	public static final transient int TRAINING_SPEED_SCALE = -50;
	public static final transient int MELEE_ATTACK_DAMAGE_SCALE = 10;
	public static final transient int ATTACK_SPEED_SCALE = -5;
	public static final transient int PROJECTILE_DAMAGE_SCALE = 15;
	public static final transient double LIFESTEAL_SCALE = .2;

	
	private int meleeAttackDamage;
	private int attackSpeed;
	private int maxHealth;
	private int healingSpeed;
	// TODO consider making move speed a percentage speedup
	private int movementSpeed;
	private int trainingSpeed;
	private int lifesteal;
	private int projectileDamage;
	
	public void upgradeMeleeAttackDamage() {
		meleeAttackDamage += 1;
	}
	public int applyMeleeAttackDamageUpgrade(int damage) {
		return damage + meleeAttackDamage * MELEE_ATTACK_DAMAGE_SCALE;
	}
	
	public void upgradeAttackSpeed() {
		attackSpeed += 1;
	}
	public int applyAttackSpeedUpgrade(int ticks) {
		return Math.max(1, ticks + attackSpeed * ATTACK_SPEED_SCALE);
	}
	
	public void upgradeMaxHealth() {
		maxHealth += 1;
	}
	public int applyMaxHealthUpgrade(int health) {
		return health + maxHealth * MAX_HEALTH_SCALE;
	}
	
	public void upgradeHealingSpeed() {
		healingSpeed += 1;
	}
	public int applyHealingSpeedUpgrade(int ticks) {
		return Math.max(1, ticks + healingSpeed * HEALING_SPEED_SCALE);
	}
	
	public void upgradeMovementSpeed() {
		movementSpeed += 1;
	}
	public int applyMovementSpeedUpgrade(int ticks) {
		return (int) applyMovementSpeedUpgrade((double)ticks);
	}
	public double applyMovementSpeedUpgrade(double ticks) {
		return Math.max(1, ticks + movementSpeed * MOVEMENT_SPEED_SCALE);
	}
	
	public void upgradeTrainingSpeed() {
		trainingSpeed += 1;
	}
	public int applyTrainingSpeedUpgrade(int ticks) {
		return Math.max(1, ticks + trainingSpeed * TRAINING_SPEED_SCALE);
	}
	
	public void upgradeLifesteal() {
		lifesteal += 1;
	}
	public double applyLifestealUpgrade(boolean styleIsLifesteal, double damage) {
		return (styleIsLifesteal ? damage : 0) + damage * lifesteal * LIFESTEAL_SCALE;
	}
	
	public void upgradeProjectileDamage() {
		projectileDamage += 1;
	}
	public int applyProjectileDamageUpgrade(int damage) {
		return damage + projectileDamage * PROJECTILE_DAMAGE_SCALE;
	}
}
