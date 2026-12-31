package ui.view;

import static game.ItemType.*;

import java.awt.*;
import java.awt.event.*;

import javax.swing.JLabel;
import javax.swing.JPanel;

import game.*;
import ui.*;
import ui.infopanels.ItemTypeInfoPanel;
import utils.Utils;

public class ResourceView extends JPanel {

	private static final int RESOURCE_ICON_SIZE = 19;
	private static final Dimension RESOURCE_BUTTON_SIZE = new Dimension(70, 21);

	private Faction faction;
	private KLabel[] resourceIndicators = new KLabel[ItemType.values().length];
	private boolean[] resourceIndicatorsDiscovered = new boolean[ItemType.values().length];
	
	private KLabel[] upgradeIndicators = new KLabel[1];
	private boolean[] upgradesDiscovered = new boolean[upgradeIndicators.length];
	
	private GUIController guiController;
	public ResourceView(GUIController guiController) {
		this.guiController = guiController;
		this.setFocusable(false);
		this.setLayout(new GridBagLayout());
		setupButtons();
	}
	
	public void setupButtons() {
		for (int i = 0; i < ItemType.values().length; i++) {
			ItemType type = ItemType.values()[i];
			KLabel label = KUIConstants.setupLabel("",
					Utils.resizeImageIcon(type.getMipMap().getImageIcon(0), RESOURCE_ICON_SIZE, RESOURCE_ICON_SIZE),
					RESOURCE_BUTTON_SIZE);
			label.setVisible(false);
			label.setFont(KUIConstants.buttonFontMini);
			label.addMouseListener(new MouseAdapter() {
				@Override
				public void mouseEntered(MouseEvent e) {
					guiController.pushInfoPanel(new ItemTypeInfoPanel(type, faction));
				}
				@Override
				public void mouseExited(MouseEvent e) {
					guiController.popInfoPanel();
				}
			});
			resourceIndicators[i] = label;
		}
		
//		for (int i = 0; i < upgradeIndicators.length; i++) {
//			ItemType type = ItemType.BETTER_WEAPONS;
//			KLabel label = KUIConstants.setupLabel("",
//					Utils.resizeImageIcon(type.getMipMap().getImageIcon(0), RESOURCE_ICON_SIZE, RESOURCE_ICON_SIZE),
//					RESOURCE_BUTTON_SIZE);
//			label.setVisible(true);
//			label.setFont(KUIConstants.buttonFontMini);
//			label.addMouseListener(new MouseAdapter() {
//				@Override
//				public void mouseEntered(MouseEvent e) {
//					guiController.pushInfoPanel(new ItemTypeInfoPanel(type, faction));
//				}
//				@Override
//				public void mouseExited(MouseEvent e) {
//					guiController.popInfoPanel();
//				}
//			});
//			upgradeIndicators[i] = label;
//		}
		
		// inventory rows
		ItemType[][] rows = new ItemType[][] {
			new ItemType[] {
					FOOD, WOOD, CLAY, COPPER_ORE, SILVER_ORE, IRON_ORE,
					MITHRIL_ORE, GOLD_ORE, ADAMANTITE_ORE, RUNITE_ORE, TITANIUM_ORE
			},
			new ItemType[] {
					MAGIC, STONE, BRICK, COAL, BRONZE_BAR, IRON_BAR, MITHRIL_BAR,
					GOLD_BAR, ADAMANTITE_BAR, RUNITE_BAR, TITANIUM_BAR, HORSE
			},
		};
		int maxCol = 0;
		for(int row = 0; row < rows.length; row++) {
			maxCol = Math.max(maxCol, rows[row].length);
		}
		for(int row = 0; row < rows.length; row++) {
			for(int column = 0; column < rows[row].length; column++) {
				GridBagConstraints c = new GridBagConstraints();
				c.gridx = column; c.gridy = row;
				this.add(resourceIndicators[rows[row][column].ordinal()], c);
			}
		}
		
//		// upgrade rows
//		ItemType[][] upgradeRows = new ItemType[][] {
//			new ItemType[] {
//					BETTER_WEAPONS, IMPROVED_SPARRING, SHIELDS, MEDICINE,
//			},
//			new ItemType[] {
//					BETTER_FORMATIONS, FASTER_TRAINING, UNDYING_ARMY, BROADHEADS,
//			},
//		};
//		GridBagConstraints c = new GridBagConstraints();
//		c.gridx = maxCol + 1; c.gridy = 0;
//		c.weightx = 1;
//		this.add(new JLabel(), c);
//		for(int row = 0; row < upgradeRows.length; row++) {
//			for(int column = 0; column < upgradeRows[row].length; column++) {
//				c = new GridBagConstraints();
//				c.gridx = column + maxCol + 2; c.gridy = row;
//				this.add(upgradeIndicators[0], c);
//			}
//		}
	}
	
	public void updateItems() {
		if(faction != null) {
			for (int i = 0; i < ItemType.values().length; i++) {
				int amount = faction.getInventory().getItemAmount(ItemType.values()[i]);
				resourceIndicators[i].setFont((amount >= 1000) ? KUIConstants.buttonFontMinimini : KUIConstants.buttonFontMini);
				resourceIndicators[i].setText("" + amount);
				resourceIndicators[i].setVisible(resourceIndicatorsDiscovered[i] || amount > 0);
				if(amount > 0) {
					resourceIndicatorsDiscovered[i] = true;
				}
			}
		}
	}
	
	public void changeFaction(Faction faction) {
		this.faction = faction;
		for(int i = 0; i < resourceIndicatorsDiscovered.length; i++) {
			resourceIndicatorsDiscovered[i] = false;
		}
	}
}
