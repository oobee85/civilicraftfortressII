package world;

import java.util.*;
import java.util.Map.Entry;

import game.*;
import networking.server.*;
import sounds.SoundEffect;
import sounds.SoundManager;
import utils.*;

public class WorldData {

	private LinkedList<Plant> plants = new LinkedList<Plant>();
	private LinkedList<Plant> newPlants = new LinkedList<Plant>();
	private LinkedList<Unit> units = new LinkedList<Unit>();
	private LinkedList<Unit> newUnits = new LinkedList<Unit>();
	private LinkedList<Building> buildings = new LinkedList<Building>();
	private LinkedList<Building> newBuildings = new LinkedList<Building>();
	private LinkedList<Projectile> projectiles = new LinkedList<Projectile>();
	private LinkedList<Projectile> newProjectiles = new LinkedList<Projectile>();
	private LinkedList<GroundModifier> groundModifiers = new LinkedList<GroundModifier>();
	private LinkedList<GroundModifier> newGroundModifiers = new LinkedList<GroundModifier>();
	
	// Stuff server keeps track of to send to clients
	private LinkedList<Projectile> projectilesToSend = new LinkedList<>();
	private LinkedList<Thing> deadThings = new LinkedList<>();
	
	public void eraseFromExistance(Thing thing) {
		if (World.isGameStarted()) {
			thing.setDead(true);
			thing.setRemoved(true);
		}
		else {
			if (thing instanceof Plant) {
				plants.remove(thing);
				newPlants.remove(thing);
				thing.getTile().setHasPlant(null);
			}
			else if (thing instanceof Building) {
				buildings.remove(thing);
				newBuildings.remove(thing);
				thing.getFaction().removeBuilding((Building)thing);
				if(thing == thing.getTile().getRoad()) {
					thing.getTile().setRoad(null);
				}
				if(thing == thing.getTile().getBuilding()) {
					thing.getTile().setBuilding(null);
				}
			}
			else if (thing instanceof Unit) {
				units.remove(thing);
				newUnits.remove(thing);
				thing.getFaction().removeUnit((Unit)thing);
				thing.getTile().removeUnit((Unit)thing);
			}
			ThingMapper.removed(thing);
		}
	}

	public void addBuilding(Building newBuilding) {
		synchronized(newBuildings) {
			newBuildings.add(newBuilding);
		}
		newBuilding.getFaction().addBuilding(newBuilding);
	}
	public LinkedList<Building> getBuildings() {
		return buildings;
	}
	public void filterDeadBuildings(boolean simulated) {
		LinkedList<Building> buildingsNew = new LinkedList<Building>();
		for (Building building : buildings) {
			if (building.isDead() == true) {
				// check if building has inventory, and drop it
				if(!simulated && building.getInventory() != null) {
					for(Item item : building.getInventory().getItems()) {
						if(item != null) {
							building.getTile().getInventory().addItem(item);
						}
					}
				}
				
				// iterate through buildings cost and drop resources
				if (!simulated) {
					for (Entry<ItemType, Integer> entry : building.getType().getCost().entrySet()) {
						if(!building.getType().isRoad()) {
							Item item = new Item(entry.getValue() / Constants.RATIO_BUILDING_RESOURCE_DROP, entry.getKey()); // add 1/5 of resources to tile inventory
							building.getTile().getInventory().addItem(item);
						}
					}
				}
				
				building.getFaction().removeBuilding(building);
				ThingMapper.removed(building);
				if(building.getTile().getRoad() == building) {
					building.getTile().setRoad(null);
				}
				if(building.getTile().getBuilding() == building) {
					building.getTile().setBuilding(null);
				}
				addDeadThing(building);
				
				if(building.isRemoved() == false) {
					if(building.getType().isWoodConstruction()) {
						SoundManager.queueSoundEffect(SoundEffect.BUILDING_WOOD_DEATH, building.getTileLocation());
					}
					else if(building.getType().isStoneConstruction()) {
						SoundManager.queueSoundEffect(SoundEffect.BUILDING_STONE_DEATH, building.getTileLocation());
					}
					else {
						SoundManager.queueSoundEffect(SoundEffect.BUILDING_WOOD_DEATH, building.getTileLocation());
					}
				}
			} else {
				buildingsNew.add(building);
			}
		}
		synchronized(newBuildings) {
			buildingsNew.addAll(newBuildings);
			newBuildings.clear();
		}
		buildings = buildingsNew;
	}
	public void addPlant(Plant newPlant) {
		synchronized(newPlants) {
			newPlants.add(newPlant);
		}
	}
	public LinkedList<Plant> getPlants() {
		return plants;
	}
	public void filterDeadPlants() {
		LinkedList<Plant> plantsCopy = new LinkedList<Plant>();
		for(Plant plant : plants) {
			if(plant.isDead() == true) {
				ThingMapper.removed(plant);
				plant.getTile().setHasPlant(null);
				addDeadThing(plant);
				// removed is a similar thing to
				if(plant.isRemoved() == false) {
					SoundManager.queueSoundEffect(SoundEffect.DEATH_PLANT, plant.getTileLocation());
				}
				
			} else {
				plantsCopy.add(plant);
			}
		}
		synchronized(newPlants) {
			plantsCopy.addAll(newPlants);
			newPlants.clear();
		}
		plants = plantsCopy;
	}
	
	public void addUnit(Unit unit) {
		synchronized(newUnits) {
			newUnits.add(unit);
		}
		unit.getFaction().addUnit(unit);
	}
	public LinkedList<Unit> getUnits() {
		return units;
	}
	
	public void filterDeadUnits(boolean simulated) {
		// UNITS
		LinkedList<Unit> unitsNew = new LinkedList<Unit>();
		for (Unit unit : units) { // cycle through unit list
			if (unit.isDead() == true) { // if the unit is dead
				
				// check if unit has inventory, and drop it
				if(!simulated && unit.getInventory() != null) {
					for(Item item : unit.getInventory().getItems()) {
						if(item != null) {
							unit.getTile().getInventory().addItem(item);
						}
					}
				}
				// if unit has a deadItem to drop, drop to tile
				if (!simulated) {
					for (Item item : unit.getType().getDeadItem()) {
						if(item != null) {
							unit.getTile().getInventory().addItem(item);
						}
					}
				}
//				SoundManager.theSoundQueue.add(SoundEffect.DEATH);
				if(unit.isRemoved() == false) {
					SoundManager.queueSoundEffect(SoundEffect.DEATH_UNIT, unit.getTileLocation());
				}
				
				
				unit.getFaction().removeUnit(unit);
				unit.getTile().removeUnit(unit);
				ThingMapper.removed(unit);
				addDeadThing(unit);
			} else {
				unitsNew.add(unit);
			}
		}
		synchronized(newUnits) {
			unitsNew.addAll(newUnits);
			newUnits.clear();
		}
		units = unitsNew;
	}
	public void addProjectile(Projectile newProjectile) {
		synchronized(newProjectiles) {
			newProjectiles.add(newProjectile);
		}
	}
	public LinkedList<Projectile> getProjectiles() {
		return projectiles;
	}
	public void filterDeadProjectiles() {
		// PROJECTILES
		LinkedList<Projectile> projectilesNew = new LinkedList<Projectile>();
		for(Projectile projectile : projectiles) {
			if(projectile.reachedTarget()) {
				projectile.getTile().removeProjectile(projectile);
				
				if(projectile.isHeavyProjectile()) {
					SoundManager.queueSoundEffect(SoundEffect.PROJECTILE_IMPACT_HEAVY, projectile.getTile().getLocation());
				}
				else if(projectile.isLightProjectile()) {
					SoundManager.queueSoundEffect(SoundEffect.PROJECTILE_IMPACT_LIGHT, projectile.getTile().getLocation());
				}
				else {
					SoundManager.queueSoundEffect(SoundEffect.PROJECTILE_IMPACT_GENERIC, projectile.getTile().getLocation());
				}
			} else {
				projectilesNew.add(projectile);
			}
		}
		synchronized(newProjectiles) {
			synchronized(projectilesToSend) {
				projectilesToSend.addAll(newProjectiles);
			}
			projectilesNew.addAll(newProjectiles);
			newProjectiles.clear();
		}
		projectiles = projectilesNew;
	}
	public LinkedList<Projectile> clearProjectilesToSend() {
		LinkedList<Projectile> copy = new LinkedList<>();
		synchronized (projectilesToSend) {
			copy.addAll(projectilesToSend);
			projectilesToSend.clear();
		}
		return copy;
	}

	public void addGroundModifier(GroundModifier gm) {
		synchronized (newGroundModifiers) {
			newGroundModifiers.add(gm);
		}
	}
	
	public void filterDeadGroundModifiers() {
		LinkedList<GroundModifier> groundModifiersNew = new LinkedList<GroundModifier>();
		for(GroundModifier modifier : groundModifiers) {
			Tile tile = modifier.getTile();
			if(modifier.isDead() == false) {
				groundModifiersNew.add(modifier);
			} else {
				tile.setModifier(null);
			}
		}
		synchronized (newGroundModifiers) {
			groundModifiersNew.addAll(newGroundModifiers);
			newGroundModifiers.clear();
		}
		groundModifiers = groundModifiersNew;
	}
	
	public void addDeadThing(Thing deadThing) {
		synchronized (deadThings) {
			deadThings.add(deadThing);
		}
	}
	public LinkedList<Thing> clearDeadThings() {
		LinkedList<Thing> copy = new LinkedList<>();
		synchronized (deadThings) {
			copy.addAll(deadThings);
			deadThings.clear();
		}
		return copy;
	}
	
	@Override
	public String toString() {
		return 	"units: " 				+ units.size() + 
				" \tbuildings: " 		+ buildings.size() + 
				" \tplants: " 			+ plants.size() + 
				" \tgroundModifiers: " 	+ groundModifiers.size() + 
				" \tprojectiles: " 		+ getProjectiles().size();
	}
}
