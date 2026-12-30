package world;

import java.awt.Color;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.*;
import java.util.Map.Entry;

import javax.imageio.ImageIO;

import game.*;
import game.actions.PlannedAction;
import ui.view.TerrainGenView;
import utils.*;
import wildlife.Animal;
import world.liquid.*;

public class Generation {
	
//	public static final long DEFAULT_SEED = 131313131313131313L;
	public static final long DEFAULT_SEED = 4;
	public static final int OREMULTIPLIER = 16384;

	public static void addCliff(World world, float[][] heightmap, Random rand) {
		int x = (int)(rand.nextDouble()*heightmap.length);
		int y = (int)(rand.nextDouble()*heightmap[x].length);
		
		for(int i = 0; i < 20 && x + i < heightmap.length; i++) {
			int yy = y + i/3;
			if(yy - 1 >= 0 && yy < heightmap[x+i].length) {
				heightmap[x + i][yy] /= 2;
				world.get(new TileLoc(x + i, yy)).setTerrain(Terrain.ROCK);
			}
		}
		
	}

	public static double[][] generateMap2(
			long seed,
			int width,
			int height,
			int scale,
			double minValue,
			double maxValue) {
		return generateMap2(seed, width, height, scale, minValue, maxValue, 0, 0);
	}

	public static double[][] generateMap2(
			long seed,
			int width,
			int height,
			int scale,
			double minValue,
			double maxValue,
			int offsetx,
			int offsety) {
		int numoctaves = 4;
		double amplitude = 1;
		int frequency = 1;
		double[][] map = new double[height][width];
		double scaleMult = 1.0/scale;
		for(int octave = 0; octave < numoctaves; octave++) {
			for (int y = 0; y < height; y++) {
				for (int x = 0; x < width; x++) {
					map[y][x] += amplitude * OpenSimplex2S.noise2(
							seed + octave, 
							(y - offsety)*scaleMult*frequency,
							(x - offsetx)*scaleMult*frequency
							);
				}
			}
			frequency *= 2;
			amplitude *= 0.5;
		}
		Utils.normalize(map, maxValue, minValue);
		return map;
	}

	public static float[][] generateHeightMap2(Random seedGenerator, int width, int height) {
		double[][] basic = generateMap2(
				seedGenerator.nextLong(), width, height, 50,
				0, 1);

		double[][] erosionMap = generateMap2(
				seedGenerator.nextLong(),width, height, 200,
				0, 1);
		double[][] continentalMap = generateMap2(
				seedGenerator.nextLong(), width, height, 100,
				0, 1);
		
		double[][] canyons = generateMap2(
				seedGenerator.nextLong(), width, height, 100,
				-1, 1);
		double[][] canyonPrevalence = generateMap2(
				seedGenerator.nextLong(), width, height, 250,
				-1, 1);
		SnowflakeGeneration snowflake = new SnowflakeGeneration();
		double[][] mountainMap = snowflake.generate(seedGenerator.nextLong(), width, height, 0, 1);
		TerrainGenView.addMap(basic, "basic");
		TerrainGenView.addMap(erosionMap, "erosionMap");
		TerrainGenView.addMap(continentalMap, "continentalMap");
		TerrainGenView.addMap(canyons, "canyons");
		TerrainGenView.addMap(canyonPrevalence, "canyonPrevalence");
		TerrainGenView.addMap(mountainMap, "mountainMap");

		double maximumDistanceFromCenter = Math.sqrt(width*width/4 + height*height/4) + 1;
		for (int y = 0; y < height; y++) {
			for (int x = 0; x < width; x++) {
				double distanceFromCenter = Math.sqrt((x-width/2)*(x-width/2) + (y-height/2)*(y-height/2));
				double distanceFromCenterRatio = distanceFromCenter / maximumDistanceFromCenter;
				erosionMap[y][x] = erosionMap[y][x] * distanceFromCenterRatio;
				
				if (continentalMap[y][x] < .25) {
					continentalMap[y][x] = .25;
				}
				else if (continentalMap[y][x] < .5) {
					continentalMap[y][x] = .5;
				}
				else if (continentalMap[y][x] < .75) {
					continentalMap[y][x] = .75;
				}
				else {
					continentalMap[y][x] = 1;
				}
				
				if (Math.abs(canyons[y][x]) < .05) {
					canyons[y][x] = 1;
				}
				else {
					canyons[y][x] = 0;
				}
				if (canyonPrevalence[y][x] < 0) {
					canyonPrevalence[y][x] = 0;
				}

				canyonPrevalence[y][x] = canyons[y][x] * (0.5 + 0.5*canyonPrevalence[y][x]);
//				canyonPrevalence[y][x] = canyons[y][x] * canyonPrevalence[y][x];
//				canyons[y][x] = 1 - canyons[y][x] * canyons[y][x];
				
//				erosionMap[y][x] = erosionMap[y][x] * erosionMap[y][x];
//				erosionMap[y][x] = erosionMap[y][x] > 0.5 ? 1 : 0;
			}
		}
		TerrainGenView.addMap(erosionMap, "erosionMapFromCenter");
		TerrainGenView.addMap(continentalMap, "continentalMap2");
		TerrainGenView.addMap(canyons, "canyons2");
		TerrainGenView.addMap(canyonPrevalence, "canyonPrevalence2");

		float[][] heightmap = new float[height][width];
		for (int y = 0; y < height; y++) {
			for (int x = 0; x < width; x++) {
				double h = basic[y][x] * continentalMap[y][x];
				h = h - canyonPrevalence[y][x];
				h = Math.max(h, Math.sqrt(mountainMap[y][x])*1.4);
				h = (h*h) * 0 * (erosionMap[y][x]) + (h) * (1 - erosionMap[y][x]);
//				if (erosionMap[y][x] > 0.5) {
//					h = h*h;
//				}
				heightmap[y][x] = (float) h;
			}
		}

		TerrainGenView.addMap(heightmap, "heightmap");
//		saveImage(heightmap, "map.png");
//		maps.add(heightmap);
//		saveImageChain(maps, "octaves.png");
		return heightmap;
	}
	
	private static void saveImage(BufferedImage image, String filename) {
		try {
			ImageIO.write(image, "png", new File(filename));
		} catch (IOException e) {
			e.printStackTrace();
		}
	}

	public static float[][] generateHeightMap(Random seedGenerator, int width, int height) {
		int power = 1;
		while(power < width || power < height) {
			power *= 2;
		}
		
		float[][] heightMap = generateHeightMap2(seedGenerator, power, power);
		float[][] croppedHeightMap = new float[width][height];
		int croppedWidth = (power - width)/2;
		int croppedHeight = (power - height)/2;
		for (int i = 0; i < width; i++) {
			for (int j = 0; j < height; j++) {
				croppedHeightMap[i][j] = heightMap[i + croppedWidth][j + croppedHeight];
			}
		}
//		Utils.normalize(croppedHeightMap, 0, 1000);
//		int center = width/2;
//		for (int i = 0; i < width; i++) {
//			for (int j = 0; j < height; j++) {
//				double dif = 1 * Math.abs(i-center)/center;
//				croppedHeightMap[i][j] +=  (float)1000 * Math.pow(dif +1, -0.1) + (float)(Math.random());
//			}
//		}
//		Utils.normalize(croppedHeightMap, 0, 1000);
		return croppedHeightMap;
	}
	
	private static TileLoc findHighest(double[][] map) {
		double highest = map[0][0];
		TileLoc highestTile = new TileLoc(0, 0);
		for(int i = 0; i < map.length; i++) {
			for(int j = 0; j < map[i].length; j++) {
				if(map[i][j] > highest) {
					highest = map[i][j];
					highestTile = new TileLoc(i, j);
				}
			}
		}
		return highestTile;
	}
	
	public static TileLoc makeVolcano(World world, float[][] heightMap, Random seedGenerator) {
		int x = world.getWidth()/2;
		int y = world.getHeight()/2;
//		
//		double[][] peaks = Generation.generateMap2(
//				seedGenerator.nextLong(), world.getWidth(), world.getHeight(), 
//				40, 0, 1);
//		TerrainGenView.addMap(peaks, "volcano peaks");
//		TileLoc highestPeak = findHighest(peaks);
//		peaks = Generation.generateMap2(
//				seedGenerator.nextLong(), world.getWidth(), world.getHeight(), 
//				40, 0, 1, 
//				world.getHeight()/2 - highestPeak.y(), world.getWidth()/2 - highestPeak.x());
//
//		TerrainGenView.addMap(peaks, "volcano peaks2");
//		
//		float lavaRadius = 5;
//		float volcanoRadius = 10;
//		float mountainRadius = 20;
//		float mountainEdgeRadius = 30;
//		
//		double volcanoCraterPercent = .2;
//
//		for(Tile tile : world.getTiles()) {
//			int i =  tile.getLocation().x();
//			int j =  tile.getLocation().y();
//			int dx = i - x;
//			int dy = j - y;
//			float distanceFromCenter = (float) Math.sqrt(dx*dx + dy*dy);
//			if (distanceFromCenter > mountainEdgeRadius) {
//				continue;
//			}
//			if (peaks[i][j] > 1 - volcanoCraterPercent) {
//				double offset = peaks[i][j] - (1 - volcanoCraterPercent);
//				peaks[i][j] = peaks[i][j] - 5 * offset;
//				if (distanceFromCenter <= volcanoRadius) {
//					tile.setTerrain(Terrain.VOLCANO);
//				}
//			}
//		}
////		for(int i = 0; i < world.getHeight(); i++) {
////			for(int j = 0; j < world.getWidth(); j++) {
////				if (peaks[i][j] > 1 - volcanoCraterPercent) {
////					double offset = peaks[i][j] - (1 - volcanoCraterPercent);
////					peaks[i][j] = peaks[i][j] - 5 * offset;
////				}
////			}
////		}
//		TerrainGenView.addMap(peaks, "volcano peaks3");
//		
//		for(Tile tile : world.getTiles()) {
//			int i =  tile.getLocation().x();
//			int j =  (int) (tile.getLocation().y() + (i%2)*0.5f);
//			int dx = i - x;
//			int dy = j - y;
//			float distanceFromCenter = (float) Math.sqrt(dx*dx + dy*dy);
//			if (distanceFromCenter <= mountainRadius) {
//				heightMap[i][j] = (float) peaks[i][j];
//			}
//			else if(distanceFromCenter < mountainEdgeRadius) {
//				double ratio = (distanceFromCenter - mountainRadius) 
//						/ (mountainEdgeRadius - mountainRadius);
//				float interpolatedHeight = (float) (peaks[i][j] * (1 - ratio) 
//						+ heightMap[i][j] * ratio);
//				heightMap[i][j] = interpolatedHeight;
//			}
//
//			if(distanceFromCenter < mountainEdgeRadius) {
//				if(distanceFromCenter < lavaRadius) {
//					tile.liquidType = LiquidType.LAVA;
//					tile.liquidAmount = 15f;
//				}
//			}
//		}
		return new TileLoc(x, y);
	}

	public static void generateResources(World world, Random rand) {
		for(ResourceType resource : ResourceType.values()) {
			int numVeins = (int)(world.getWidth() * world.getHeight() * resource.getNumVeins() / OREMULTIPLIER);
			
//			// if current resource isnt an ore, skip
//			if (!resource.isOre()) {
//				continue;
//			}
			
			System.out.println("Tiles of " + resource.name() + ": " + numVeins);
			
			for(Tile tile : world.getTilesRandomly()) {
				// if tile already has resource
				if(tile.getResource() != null) {
					continue;
				}
				
				
				// is the tiles height within range of ores spawn range
				if(tile.getHeight() < resource.getMinHeight() || tile.getHeight() > resource.getMaxHeight()) {
					continue;
				}
				
				// if tile cant support ore and the resource isnt an ore
				if(!tile.canOre() && resource == ResourceType.CLAY) {
					if(tile.getTerrain() == Terrain.ROCK) {
						break;
					}
					// if the tile height is within range of the spawn height
					if(tile.getHeight() >= resource.getMinHeight() && tile.getHeight() <= resource.getMaxHeight()) {
						ArrayList<Terrain> terrainList = new ArrayList<Terrain>();
						terrainList.add(Terrain.DIRT);
						terrainList.add(Terrain.GRASS);
						makeResourceVein(tile, resource, resource.getVeinSize(), rand, terrainList);
						if(--numVeins <= 0) {
							break;
						}
						continue;
					}
					
				}
				// if tile can support ore and resource is ore
				if(tile.canOre() && resource.isOre()) {
					makeOreVein(tile, resource, resource.getVeinSize(), rand);
					if(--numVeins <= 0) {
						break;
					}
					continue;
				}
				
			}
		}
		// scatter some random rocks around
		int numRegions = 5;
		int regionWidth = world.getWidth()/numRegions;
		int regionHeight = world.getHeight()/numRegions;
		int maxRadius = 2;
		for(int xdiv = 0; xdiv < numRegions; xdiv++) {
			for(int ydiv = 0; ydiv < numRegions; ydiv++) {
				List<Tile> regionTiles = Utils.getTilesBetween(
						world, 
						new Position(xdiv*regionWidth, ydiv*regionHeight), 
						new Position(xdiv*regionWidth + regionWidth, ydiv*regionHeight + regionHeight));
				Collections.shuffle(regionTiles, rand);
				Tile targetTile = regionTiles.get(0);
				int radius = (int) (rand.nextDouble()*(maxRadius + 1));
				List<Tile> targetTiles = Utils.getTilesInRadius(targetTile, world, radius);
				for(Tile tile : targetTiles) {
					if(tile.getTerrain() == Terrain.DIRT || tile.getTerrain() == Terrain.GRASS) {
						if(rand.nextDouble() < 0.75) {
							tile.setTerrain(Terrain.ROCK);
						}
					}
				}
			}
		}
	}
	
	public static void makeBiome(Tile tile, Terrain newTerrain, int size, int maxHeightDifference, Terrain toReplace[], Random rand) {
		HashMap<Tile, Double> visited = new HashMap<>();
		List<Terrain> replaceable = new LinkedList<Terrain>();
		for(Terrain terr: toReplace) {
			replaceable.add(terr);
		}
		
		PriorityQueue<Tile> search = new PriorityQueue<>((x, y) ->  { 
			double distancex = visited.get(x);
			double distancey = visited.get(y);
			if(distancey < distancex) {
				return 1;
			}
			else if(distancey > distancex) {
				return -1;
			}
			else {
				return 0;
			}
		});
		visited.put(tile, 0.0);
		search.add(tile);
		
		while(size > 0 && !search.isEmpty()) {
			Tile potential = search.poll();
			
			for(Tile ti : potential.getNeighbors()) {
				if(visited.containsKey(ti)) {
					continue;
				}
				visited.put(ti, ti.getLocation().distanceTo(tile.getLocation()) + rand.nextDouble()*10);
				search.add(ti);
			}
			if(Math.abs(tile.getHeight() - potential.getHeight()) < maxHeightDifference) {
				if(replaceable.contains(potential.getTerrain())) {
					if(newTerrain == Terrain.OCEAN) {
						tile.setHeight(tile.getHeight());
						tile.liquidType = LiquidType.WATER;
						tile.liquidAmount += 200;
					}else {
						potential.setTerrain(newTerrain);
					}
					
//					float height = potential.getHeight();
//					potential.setHeight((float)(height + (60 - potential.distanceTo(tile)*2)));
					size--;
				}
			}
			
			
		}
		
		
		
	}
	public static void makeResourceVein(Tile t, ResourceType resource, int veinSize, Random rand, ArrayList<Terrain> terrainList) {
		HashMap<Tile, Double> visited = new HashMap<>();
		
		PriorityQueue<Tile> search = new PriorityQueue<>((x, y) ->  { 
			double distancex = visited.get(x);
			double distancey = visited.get(y);
			if(distancey < distancex) {
				return 1;
			}
			else if(distancey > distancex) {
				return -1;
			}
			else {
				return 0;
			}
		});
		visited.put(t, 0.0);
		search.add(t);
		
		while(veinSize > 0 && !search.isEmpty()) {
			Tile potential = search.poll();
			
			for(Tile ti : potential.getNeighbors()) {
				if(visited.containsKey(ti)) {
					continue;
				}
				
				visited.put(ti, ti.getLocation().distanceTo(t.getLocation()) + rand.nextDouble()*10);
				search.add(ti);
			}
			
			for(Terrain terrain: terrainList) {
				if(potential.getTerrain() != terrain) {
					continue;
				}
				if(potential.getTerrain() == terrain) {
					if(potential.getResource() == null) {
						potential.setResource(resource);
						veinSize--;
					}
				}
			}
			
		}
		
		
		
	}
	
	public static void makeOreVein(Tile t, ResourceType resource, int veinSize, Random rand) {
		HashMap<Tile, Double> visited = new HashMap<>();
		
		PriorityQueue<Tile> search = new PriorityQueue<>((x, y) ->  { 
			double distancex = visited.get(x);
			double distancey = visited.get(y);
			if(distancey < distancex) {
				return 1;
			}
			else if(distancey > distancex) {
				return -1;
			}
			else {
				return 0;
			}
		});
		visited.put(t, 0.0);
		search.add(t);
		
		while(veinSize > 0 && !search.isEmpty()) {
			Tile potential = search.poll();
			
			for(Tile ti : potential.getNeighbors()) {
				if(visited.containsKey(ti)) {
					continue;
				}
				
				visited.put(ti, ti.getLocation().distanceTo(t.getLocation()) + rand.nextDouble()*10);
				search.add(ti);
			}
			
			
			if(resource.isOre() && potential.canOre()  && potential.getResource() == null) {
				potential.setResource(resource);
				veinSize--;
			}
		}
		
		
		
	}

	private void oldMakeLake(int volume, Tile[][] world, double[][] heightMap) {
		
		// Fill tiles until volume reached
		PriorityQueue<TileLoc> queue = new PriorityQueue<TileLoc>((p1, p2) -> {
			return heightMap[p1.x()][p1.y()] - heightMap[p2.x()][p2.y()] > 0 ? 1 : -1;
		});
		boolean[][] visited = new boolean[world.length][world[0].length];
		queue.add(new TileLoc((int) (Math.random() * world.length), (int) (Math.random() * world[0].length)));
		while(!queue.isEmpty() && volume > 0) {
			TileLoc next = queue.poll();
			int i = next.x();
			int j = next.y();
//			world[i][j].liquidAmount += volume/5;
//			if(!world[i][j].checkTerrain(Terrain.WATER)) {
//				world[i][j].setTerrain(Terrain.WATER);
//				volume--;
//			}
			// Add adjacent tiles to the queue
			if(i > 0 && !visited[i-1][j]) {
				queue.add(new TileLoc(i-1, j));
				visited[i-1][j] = true;
			}
			if(j > 0 && !visited[i][j-1]) {
				queue.add(new TileLoc(i, j-1));
				visited[i][j-1] = true;
			}
			if(i + 1 < world.length && !visited[i+1][j]) {
				queue.add(new TileLoc(i+1, j));
				visited[i+1][j] = true;
			}
			if(j + 1 < world[0].length && !visited[i][j+1]) {
				queue.add(new TileLoc(i, j+1));
				visited[i][j+1] = true;
			}
		}
	}

	public static void makeLake(double volume, World world, Random rand) {
		// Fill tiles until volume reached
		PriorityQueue<TileLoc> queue = new PriorityQueue<TileLoc>((p1, p2) -> {
			return (world.get(p1).getHeight() + world.get(p1).liquidAmount) - (world.get(p2).getHeight() + world.get(p2).liquidAmount) > 0 ? 1 : -1;
		});
		TileLoc startingLoc = new TileLoc((int) (rand.nextDouble() * world.getWidth()), (int) (rand.nextDouble() * world.getHeight()));
		queue.add(startingLoc);
		while(!queue.isEmpty() && volume > 0) {
			TileLoc next = queue.poll();
			Tile tile = world.get(next);
			tile.liquidAmount += 100;
//			float height = tile.getHeight();
//			tile.setHeight(height - 100);
			volume -= 100;
			queue.add(next);
			for(Tile neighbor : tile.getNeighbors()) {
				queue.add(neighbor.getLocation());
			}
		}
	}
	public static void generateWildLife(World world) {
		for(Tile tile : world.getTilesRandomly()) {
			TileLoc loc = tile.getLocation();
			
			if(Math.random() < 0.01) {
				if(tile.checkTerrain(Terrain.GRASS) || tile.checkTerrain(Terrain.DIRT)) {
					world.makeAnimal(Game.unitTypeMap.get("DEER"), world, loc);
				}
				
				if(tile.liquidAmount > tile.liquidType.getMinimumDamageAmount()) {
					if(tile.liquidType != LiquidType.LAVA) {
						world.makeAnimal(Game.unitTypeMap.get("FISH"), world, loc);
					}
					
				}
			}
			
			if(Math.random() < 0.01) {
				if(tile.checkTerrain(Terrain.DIRT)) {
					world.makeAnimal(Game.unitTypeMap.get("HORSE"), world, loc);
				}
			}
			
			if(Math.random() < 0.01) {
				if(tile.checkTerrain(Terrain.GRASS)) {
					world.makeAnimal(Game.unitTypeMap.get("PIG"), world, loc);
				}
			}
			if(Math.random() < 0.01) {
				if(tile.checkTerrain(Terrain.GRASS)) {
					world.makeAnimal(Game.unitTypeMap.get("SHEEP"), world, loc);
				}
			}
			if(Math.random() < 0.01) {
				if(tile.checkTerrain(Terrain.GRASS)) {
					world.makeAnimal(Game.unitTypeMap.get("COW"), world, loc);
				}
			}
			
			
			if(tile.getTerrain() == Terrain.ROCK && Math.random() < 0.001) {
				world.makeAnimal(Game.unitTypeMap.get("WOLF"), world, loc);
			}
		}
//		world.spawnDragon(null);
	}
	
}
