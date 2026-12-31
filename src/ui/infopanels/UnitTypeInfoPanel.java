package ui.infopanels;

import java.awt.*;
import java.util.*;
import java.util.Map.*;

import game.*;
import game.components.*;
import ui.*;
import utils.*;

public class UnitTypeInfoPanel extends InfoPanel {

	private static final Image attackImage = Utils.loadImage("Images/interfaces/attack.png");
	private static final Image attackspeedImage = Utils.loadImage("Images/interfaces/attackspeed.png");
	private static final Image visionImage = Utils.loadImage("Images/interfaces/vision.png");
	private static final Image movespeedImage = Utils.loadImage("Images/interfaces/movespeed.png");
	private static final Image healthImage = Utils.loadImage("Images/interfaces/redhitsplat.png");
	
	
	UnitType showing;
	private Faction faction;

	public UnitTypeInfoPanel(UnitType showing, Faction faction) {
		super(showing.toString(), showing.getMipMap().getImage(DEFAULT_IMAGE_SIZE));
		this.showing = showing;
		this.faction = faction;
	}
	
	public static void drawCombatStats(Graphics g, UnitType unitType, Faction faction, int x, int y) {
		
		CombatStats stats = unitType.getCombatStats();
		int moveSpeed = stats.getMoveSpeed();
		int health = stats.getHealth();
		Upgrades upgrades = null;
		
		if(faction != null) {
			upgrades = faction.getUpgrades();
			moveSpeed += upgrades.movementSpeed * Upgrades.MOVEMENT_SPEED_SCALE;
			health += upgrades.maxHealth * Upgrades.MAX_HEALTH_SCALE;
		}
		
		
		g.setFont(KUIConstants.combatStatsFont);
		g.setColor(Color.black);
		int fontSize = g.getFont().getSize();
		int iconSize = 20;
		int gap = 2;
		int xoffset = (int) (iconSize*2.5);
		
		
		g.drawImage(movespeedImage, x, y, iconSize, iconSize, null);
		g.drawString(moveSpeed + "", x + iconSize + gap, y + iconSize/2 + fontSize/3);
		
//		y += iconSize + gap;
		g.drawImage(healthImage, x + xoffset, y, iconSize, iconSize, null);
		g.drawString(health + "", x + iconSize + gap + xoffset, y + iconSize/2 + fontSize/3);
		
		for(AttackStyle style : unitType.getAttackStyles()) {
			int damage = style.getDamage();
			int cooldown = style.getCooldown();
			int range = style.getRange();
			int minRange = style.getMinRange();
			
			if(upgrades != null) {
				if (range > 1) {
					damage += upgrades.projectileDamage * Upgrades.PROJECTILE_DAMAGE_SCALE;
				}
				else {
					damage += upgrades.meleeAttackDamage * Upgrades.MELEE_ATTACK_DAMAGE_SCALE;
				}
				cooldown += upgrades.attackSpeed * Upgrades.ATTACK_SPEED_SCALE;
				cooldown = cooldown < 0 ? 0 : cooldown;
			}
			
			y += iconSize + gap;
			g.drawRect(x, y-1, + 2*iconSize + 4*gap + xoffset, 2*(iconSize + gap));
			
			g.drawImage(attackspeedImage, x , y, iconSize, iconSize, null);
			g.drawString(cooldown + "", x + iconSize + gap, y + iconSize/2 + fontSize/3);
			
			g.drawImage(attackImage, x + xoffset, y, iconSize, iconSize, null);
			g.drawString(damage + "", x + iconSize + gap + xoffset, y + iconSize/2 + fontSize/3);

			y += iconSize + gap;
			g.drawImage(visionImage, x, y, iconSize, iconSize, null);
			String rangeStr = range + "";
			if(style.getMinRange() > 0) {
				rangeStr = minRange +"-" + rangeStr;
			}
			g.drawString(rangeStr, x + iconSize + gap, y + iconSize/2 + fontSize/3);
		}
	}

	private static final int ITEM_ICON_SIZE = 16;
	public static void drawCosts(Graphics g, HashMap<ItemType, Integer> costs, int x, int y, Faction faction) {
		g.setFont(KUIConstants.combatStatsFont);
		int fontSize = g.getFont().getSize();
		int gap = 1;
		
		for(Entry<ItemType, Integer> entry : costs.entrySet()) {
			g.drawImage(entry.getKey().getMipMap().getImage(ITEM_ICON_SIZE), x, y, ITEM_ICON_SIZE, ITEM_ICON_SIZE, null);
			int currentAmount = faction.getInventory().getItemAmount(entry.getKey());
			String str = currentAmount + "/" + entry.getValue() + " " + entry.getKey().toString();
			g.setColor(currentAmount >= entry.getValue() ? Color.black : Color.red);
			g.drawString(str, x + ITEM_ICON_SIZE + gap + 1, y + ITEM_ICON_SIZE/2 + fontSize/3);
			y += ITEM_ICON_SIZE + gap;
		}
	}
	
	
	public static void drawInventory(Graphics g, Inventory inventory, int x, int y) {
		int fontSize = g.getFont().getSize();
		int gap = 1;
		
		for(Item item : inventory.getItems()) {
			if(item != null && item.getAmount() != 0) {
				g.drawImage(item.getType().getMipMap().getImage(ITEM_ICON_SIZE), x, y, ITEM_ICON_SIZE, ITEM_ICON_SIZE, null);
				String str = item.getAmount() + "/" + inventory.getMaxStack();
				g.setColor(Color.black);
				g.drawString(str, x + ITEM_ICON_SIZE + gap + 1, y + ITEM_ICON_SIZE/2 + fontSize/3);
				y += ITEM_ICON_SIZE + gap;
			}
		}
	}
	
	@Override
	public void paintComponent(Graphics g) {
		super.paintComponent(g);
		
		if(showing == null) {
			return;
		}
		int x = getImageSize();
		g.setColor(Color.black);
		g.setFont(KUIConstants.infoFontSmaller);
		int offset = g.getFont().getSize();
		if(showing.getResearchRequirement() != null) {
			g.drawString(Game.researchTypeMap.get(showing.getResearchRequirement()).toString(), x, y += offset);
		}

		if(showing.getCost() != null) {
			drawCosts(g, showing.getCost(), x, y + 6, faction);
		}
		drawCombatStats(g, showing, faction, getWidth() - 100, 4);
	}
}
