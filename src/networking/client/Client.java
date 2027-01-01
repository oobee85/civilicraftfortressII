package networking.client;

import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.List;
import java.util.Map.Entry;

import javax.swing.*;
import javax.swing.Timer;

import game.*;
import game.actions.*;
import game.ai.*;
import networking.*;
import networking.message.*;
import networking.server.*;
import sounds.SoundEffect;
import sounds.SoundManager;
import ui.*;
import ui.infopanels.*;
import utils.*;
import world.*;

public class Client {

	private Connection connection;
	private ClientGUI clientGUI;

	private Game gameInstance;
	private CommandInterface localCommands;
	private CommandInterface networkingCommands;
	private volatile Object updatedTerrain = new Object();
	private HashMap<Integer, Thing> things = new HashMap<>();
	
	private ArrayList<AIInterface> ailist = new ArrayList<>();
	
	private volatile boolean isFastForwarding;
	private volatile boolean isPaused;

	public Client() {
		gameInstance = new Game(new GUIController() {
			@Override
			public void updateGUI() {
				if(gameInstance.world != null) {
					clientGUI.updateViews();
				}
			}
			@Override
			public void selectedUnit(Unit unit, boolean selected) {
				clientGUI.selectedUnit(unit, selected);
			}
			@Override
			public void selectedPlant(Plant plant, boolean selected) {
				
			}
			@Override
			public void selectedBuilding(Building building, boolean selected) {
				clientGUI.selectedBuilding(building, selected);
			}
			@Override
			public void changedFaction(Faction faction) {
				clientGUI.changedFaction(faction);
				System.out.println("CHANGED FACTION TO " + faction);
			}
			@Override
			public void switchInfoPanel(InfoPanel infoPanel) {
				clientGUI.getInfoPanelView().switchInfoPanel(infoPanel);
			}
			@Override
			public void pushInfoPanel(InfoPanel infoPanel) {
				clientGUI.getInfoPanelView().pushInfoPanel(infoPanel);
			}
			@Override
			public void popInfoPanel() {
				clientGUI.getInfoPanelView().popInfoPanel();
			}
			@Override
			public void pressedSelectedUnitPortrait(Unit unit) {
				clientGUI.getGameView().pressedSelectedUnitPortrait(unit);
			}
			@Override
			public void tryToCraftItem(ItemType type, int amount) {
				clientGUI.getGameView().getCommandInterface().craftItem(clientGUI.getGameView().getFaction(), type, amount);
			}
			@Override
			public void toggleCraftItemFocus(ItemType type, int targetAmount) {
				clientGUI.getGameView().getCommandInterface().toggleCraftItemFocus(clientGUI.getGameView().getFaction(), type, targetAmount);
			}
			@Override
			public void research(ResearchType researchType) {
				clientGUI.getGameView().getCommandInterface().research(clientGUI.getGameView().getFaction(), researchType);
			}
			@Override
			public void setFastForwarding(boolean enabled) {
				isFastForwarding = enabled;
			}
			@Override
			public void setPauseGame(boolean enabled) {
				isPaused = enabled;
			}
		});
		localCommands = Utils.makeFunctionalCommandInterface(gameInstance);
		networkingCommands = new CommandInterface() {
			@Override
			public void setBuildingRallyPoint(Building building, Tile rallyPoint) {
				sendMessage(CommandMessage.makeSetRallyPointCommand(building.id(), rallyPoint.getLocation()));
				localCommands.setBuildingRallyPoint(building, rallyPoint);
			}
//			@Override
//			public void buildThing(Unit unit, Tile target, boolean isRoad, boolean clearQueue) {
//				if(isRoad) {
//					sendMessage(CommandMessage.makeBuildRoadCommand(unit.id(), target.getLocation(), clearQueue));
//				}
//				else {
//					sendMessage(CommandMessage.makeBuildBuildingCommand(unit.id(), target.getLocation(), clearQueue));
//				}
//				localCommands.buildThing(unit, target, isRoad, clearQueue);
//			}
			@Override
			public Building planBuilding(Unit unit, Tile target, boolean clearQueue, BuildingType buildingType) {
				sendMessage(CommandMessage.makePlanBuildingCommand(unit.id(), target.getLocation(), clearQueue, buildingType.name()));
				localCommands.planAction(unit, PlannedAction.moveTo(target), clearQueue);
				return null;
			}
			@Override
			public void stop(Unit unit) {
				sendMessage(CommandMessage.makeStopCommand(unit.id()));
				localCommands.stop(unit);
			}
			@Override
			public void research(Faction faction, ResearchType researchType) {
				sendMessage(CommandMessage.makeResearchCommand(faction.id(), researchType.name()));
				localCommands.research(faction, researchType);
			}
			@Override
			public void craftItem(Faction faction, ItemType itemType, int amount) {
				sendMessage(CommandMessage.makeCraftItemCommand(faction.id(), itemType.name(), amount));
				localCommands.craftItem(faction, itemType, amount);
			}
			@Override
			public void produceUnit(Building building, UnitType unitType) {
				sendMessage(CommandMessage.makeProduceUnitCommand(building.id(), unitType.name()));
				localCommands.produceUnit(building, unitType);
			}
			@Override
			public void planAction(Unit unit, PlannedAction plan, boolean clearQueue) {
				// TODO figure out clearQueue
				sendMessage(CommandMessage.makePlannedActionCommand(unit.id(), plan, clearQueue));
				localCommands.planAction(unit, plan, clearQueue);
				// TODO figure out more generic networking stuff.
			}
			@Override
			public void toggleCraftItemFocus(Faction faction, ItemType itemType, int targetAmount) {
				sendMessage(CommandMessage.makeToggleItemFocusCommand(faction.id(), itemType.name()));
				localCommands.toggleCraftItemFocus(faction, itemType, targetAmount);
				
			}
			
		};
	}
	
	public void loadGame() {
		WorldInfo worldInfo = Utils.loadFromFile("save1.civ");
		worldInfoUpdate(worldInfo);
		for(Faction f : worldInfo.getFactions()) {
			factionUpdate(f);
		}
		setupSinglePlayer(false);
	}
	
	public void setupSinglePlayer(boolean createWorld) {
		clientGUI.startedSinglePlayer();
		Thread t = new Thread(() -> {
			clientGUI.getGameView().setCommandInterface(localCommands);
			if(createWorld) {
				LinkedList<PlayerInfo> players = new LinkedList<>();
				players.add(clientGUI.getPlayerInfo());
				for(int i = 0; i < Settings.NUM_AI; i++) {
					players.add(new PlayerInfo("Bot " + i, null));
				}
				clientGUI.getGameView().centerViewOnTile(new TileLoc(Settings.WORLD_WIDTH/10, Settings.WORLD_HEIGHT/10), 10);
				gameInstance.generateWorld(Settings.WORLD_WIDTH, Settings.WORLD_HEIGHT, false, players);
				clientGUI.getGameView().getDrawer().updateTerrainImages();
			}
			boolean assignedPlayer = false;
			for(Faction f : gameInstance.world.getFactions()) {
				if(f.isPlayer()) {
					if(!assignedPlayer) {
						gameInstance.getGUIController().changedFaction(f);
						assignedPlayer = true;
					}
					else {
						// create and assign ai
						ailist.add(new BuildOrderAI(localCommands, f, gameInstance.world));
					}
				}
			}
			NeutralAI neutralAI = new NeutralAI(
					localCommands,
					gameInstance.world.getFaction(World.NO_FACTION_ID),
					gameInstance.world);
			ailist.add(neutralAI);
			UndeadAI undeadAI = new UndeadAI(
					localCommands,
					gameInstance.world.getFaction(World.UNDEAD_FACTION_ID),
					gameInstance.world);
			ailist.add(undeadAI);
			

//			SwingUtilities.invokeLater(() -> {
				clientGUI.repaint();
				startLocalGameLoopThread(false);
				SwingUtilities.invokeLater(() -> {
					clientGUI.getGameView().centerViewOnTile(new TileLoc(Settings.WORLD_WIDTH/3, Settings.WORLD_HEIGHT/3), Settings.DEFAULT_TILE_SIZE);
					clientGUI.getGameView().recenterCameraOnPlayer();
					clientGUI.getGameView().enableMouse();
				});
//			});
				SoundManager.startMusic();
		});
		t.start();
	}
	public void sendMessage(Object message) {
		connection.sendMessage(message);
	}
	
	public void connectToServer(InetAddress ip) {
		System.out.println("Connecting to " + ip);
		Socket socket = null;
		try {
			socket = new Socket(ip, Server.PORT);
			connection = new Connection(socket);
			System.out.println("Connected to " + ip);
			connection.setDisconnectCallback(() -> {
				clientGUI.disconnected();
				System.out.println("reached callback");
			});
			sendMessage(new ClientMessage(ClientMessageType.INFO, clientGUI.getPlayerInfo()));
			clientGUI.connected(connection.getPanel());
			clientGUI.getGameView().setCommandInterface(networkingCommands);
			startReceiving();

			clientGUI.repaint();
			SwingUtilities.invokeLater(() -> {
//				clientGUI.getGameView().centerViewOnTile(new TileLoc(Settings.WORLD_WIDTH/3, Settings.WORLD_HEIGHT/3), Settings.DEFAULT_TILE_SIZE);
//				clientGUI.getGameView().recenterCameraOnPlayer();
				clientGUI.getGameView().enableMouse();
			});
			
		} catch (IOException e) {
			e.printStackTrace();
		}
	}
	public void disconnect() {
		try {
			connection.close();
		} catch (IOException e) {
			e.printStackTrace();
		}
	}
	
	private void startLocalGameLoopThread(boolean simulated) {
		final long millisPerTick = Server.MILLISECONDS_PER_TICK;
		Thread gameLoopThread = new Thread(() -> {
			while (true) {
				try {
					
					
					long start = System.currentTimeMillis();
					
					// IF PAUSED BUTTON PRESSED BUT NOT
					if(!isPaused) {
						if(simulated) {
							gameInstance.simulatedGameTick();
						}
						else {
							gameInstance.gameTick();
						}
					}
					gameInstance.world.getData().clearDeadThings();
					gameInstance.world.getData().clearProjectilesToSend();
					synchronized (updatedTerrain) {
						updatedTerrain.notify();
					}
					long elapsed = System.currentTimeMillis() - start;
					clientGUI.getGameView().setPreviousTickTime(elapsed);
					if(World.ticks % 200 == 1) {
//						System.out.println("time elapsed for tick: " + elapsed + "ms");
					}
					long sleeptime = millisPerTick - elapsed;
					if(sleeptime > 0 && !isFastForwarding) {
						Thread.sleep(sleeptime);
					}
				}
				catch(Exception e) {
					try (FileWriter fw = new FileWriter("ERROR_LOG.txt", true);
							BufferedWriter bw = new BufferedWriter(fw);
							PrintWriter out = new PrintWriter(bw)) {
						e.printStackTrace(out);
					} catch (IOException ee) {
					}
					e.printStackTrace();
					if(e instanceof InterruptedException) {
						break;
					}
				}
			}
		});
		gameLoopThread.start();
		
		Thread aiThread = new Thread(() -> {
			try {
				while(true) {
					for(AIInterface ai : ailist) {
						ai.tick();
					}
					Thread.sleep(Settings.AIDELAY);
				}
			} catch (InterruptedException e) {
				e.printStackTrace();
			}
		});
		aiThread.start();
	}
	private boolean tilesReceived;
	private void worldInfoUpdate(WorldInfo worldInfo) {

		boolean firstUpdate = gameInstance.worldInfoUpdate(worldInfo, null, things);

		if(worldInfo.getTileInfos().length > 0) {
			tilesReceived = true;
		}
		if(!tilesReceived) {
			return;
		}
		
		synchronized (updatedTerrain) {
			updatedTerrain.notify();
		}
		if(firstUpdate) {
			startLocalGameLoopThread(true);
			clientGUI.worldReceived();
		}
		clientGUI.repaint();
	}
	
	private void factionUpdate(Faction factionUpdate) {
		Faction faction = gameInstance.world.getFaction(factionUpdate.id());

		for (ResearchType type : Game.researchTypeList) {
			Research researchUpdate = factionUpdate.getResearch(type);
			Research local = faction.getResearch(type);
			local.setCompleted(researchUpdate.isCompleted());
			local.setResearchPointsSpend(researchUpdate.getPointsSpent());
			local.setPayedFor(researchUpdate.isPayedFor());
		}
		
		Research latestCompletedResearch = factionUpdate.getLatestCompletedResearch();
		if(latestCompletedResearch != null) {
			Research potentialTarget = faction.getResearch(latestCompletedResearch.type());
			potentialTarget.setCompleted(latestCompletedResearch.isCompleted());
			potentialTarget.setResearchPointsSpend(latestCompletedResearch.getPointsSpent());
		}
		
		Research targetUpdate = factionUpdate.getResearchTarget();
		if(targetUpdate != null) {
			Research potentialTarget = faction.getResearch(targetUpdate.type());
			potentialTarget.setPayedFor(targetUpdate.isPayedFor());
			potentialTarget.setCompleted(targetUpdate.isCompleted());
			potentialTarget.setResearchPointsSpend(targetUpdate.getPointsSpent());
			if(faction.getResearchTarget() != potentialTarget) {
				faction.setResearchTarget(potentialTarget.type());
			}
		}
		else {
			faction.resetResearchTarget();
		}
		
		
		Item[] itemsUpdate = factionUpdate.getInventory().getItems();
		for(Item itemUpdate : itemsUpdate) {
			if (itemUpdate == null) {
				continue;
			}
			faction.getInventory().setAmount(itemUpdate.getType(), itemUpdate.getAmount());
		}
		
		if(clientGUI.getGameView().getFaction() != faction) {
			clientGUI.getGameView().getGameInstance().getGUIController().changedFaction(faction);
		}
	}
	
	public void startReceiving() {
		Thread thread = new Thread(() -> {
			try {
				while(true) {
					Object message = connection.getMessage();
//					System.err.println("processing message " + message);
					if(message instanceof ServerMessage) {
						ServerMessage serverMessage = (ServerMessage)message;
						if(serverMessage.getServerMessageType() == ServerMessageType.LOBBY) {
							LobbyListMessage lobbyListMessage = (LobbyListMessage) serverMessage;
							clientGUI.updatedLobbyList(lobbyListMessage.getLobbyList());
						}
					}
					else if(message instanceof WorldInfo) {
//						System.out.println("Current client tick: " + World.ticks + ", tick received from server: " + ((WorldInfo)message).getTick());
//						long start = System.currentTimeMillis();
						worldInfoUpdate((WorldInfo)message);
//						long delta = System.currentTimeMillis() - start;
//						System.out.println("it took " + delta + "ms to process the WorldInfo");
					}
					else if(message instanceof Faction) {
						factionUpdate((Faction)message);
					}
				}
			} catch (InterruptedException e) {
				e.printStackTrace();
			}
		});
		thread.start();
	}
	
	public void setGUI(ClientGUI clientGUI) {
		this.clientGUI = clientGUI;
		clientGUI.setGameInstance(gameInstance);

		Timer repaintingThread = new Timer(30, new ActionListener() {
			@Override
			public void actionPerformed(ActionEvent arg0) {
				gameInstance.getGUIController().updateGUI();
				clientGUI.repaint();
			}
		});
		Thread terrainImageThread = new Thread(() -> {
			while (true) {
				try {
					synchronized (updatedTerrain) {
						updatedTerrain.wait();
					}
					clientGUI.updateTerrainImages();
				} catch (Exception e1) {
					e1.printStackTrace();
					if(e1 instanceof InterruptedException) {
						break;
					}
				}
			}
		});
		repaintingThread.start();
		terrainImageThread.start();
	}
}
