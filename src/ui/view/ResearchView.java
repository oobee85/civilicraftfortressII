package ui.view;

import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.HashMap;
import java.util.Map.Entry;

import javax.swing.JButton;
import javax.swing.JPanel;

import game.Game;
import game.Research;
import game.ResearchRequirement;
import game.ResearchType;
import networking.client.ClientGUI;
import ui.KButton;
import ui.KUIConstants;
import ui.ScrollingPanel;
import ui.infopanels.ResearchInfoPanel;
import ui.utils.WrapLayout;
import utils.Utils;

public class ResearchView {

	private static final int RESEARCH_ICON_SIZE = 25;

	private ScrollingPanel scrollingPanel;

	private JPanel progressPanel;
	private JPanel buttonsPanel;
	private GameView gameView;

	private HashMap<ResearchType, JButton> researchButtons = new HashMap<>();
	private ResearchType[][] layout;
	
	public ResearchView(GameView gameView) {
		this.gameView = gameView;

		scrollingPanel = new ScrollingPanel(new Dimension(ClientGUI.GUIWIDTH, 1200));
		scrollingPanel.setFocusable(false);
		scrollingPanel.setLayout(new WrapLayout(FlowLayout.LEFT, 0, 0));

		progressPanel = new ResearchProgressView(gameView);
		progressPanel.setPreferredSize(KUIConstants.MAIN_MENU_BUTTON_SIZE);
		
		buttonsPanel = new JPanel();
		buttonsPanel.setLayout(null);
		buttonsPanel.setFocusable(false);
		
		scrollingPanel.add(progressPanel);
		scrollingPanel.add(buttonsPanel);
		
		setup();
	}
	private void setup() {
		for (int i = 0; i < Game.researchTypeList.size(); i++) {
			ResearchType researchType = Game.researchTypeList.get(i);
			KButton button = KUIConstants.setupButton(researchType.toString(),
					Utils.resizeImageIcon(researchType.getMipMap().getImageIcon(0), RESEARCH_ICON_SIZE, RESEARCH_ICON_SIZE), null);
			button.setEnabled(false);
			button.addActionListener(ignored -> {
				gameView.getGameInstance().getGUIController().research(researchType);
			});
			button.addRightClickActionListener(ignored -> {
				gameView.getGameInstance().getGUIController().switchInfoPanel(new ResearchInfoPanel(gameView.getFaction().getResearch(researchType), gameView.getFaction()));
			});
			button.addMouseListener(new MouseAdapter() {
				@Override
				public void mouseEntered(MouseEvent e) {
					gameView.getGameInstance().getGUIController().pushInfoPanel(new ResearchInfoPanel(gameView.getFaction().getResearch(researchType), gameView.getFaction()));
				}
				@Override
				public void mouseExited(MouseEvent e) {
					gameView.getGameInstance().getGUIController().popInfoPanel();
				}
			});
			researchButtons.put(researchType, button);
			buttonsPanel.add(button);
		}
		layout = new ResearchType[][] {
			new ResearchType[] {Game.researchTypeMap.get("FARMING")},
			new ResearchType[] {Game.researchTypeMap.get("BRONZE_WORKING"),
					Game.researchTypeMap.get("IRON_WORKING"),
					Game.researchTypeMap.get("ARMORING")},
			new ResearchType[] {Game.researchTypeMap.get("TRAPPING"),
					Game.researchTypeMap.get("ANIMAL_HUSBANDRY"),
					Game.researchTypeMap.get("DOMESTICATION")},
			new ResearchType[] {Game.researchTypeMap.get("MASONRY"),
					Game.researchTypeMap.get("MATHEMATICS"),
					Game.researchTypeMap.get("ENGINEERING")},
			new ResearchType[] {Game.researchTypeMap.get("MYSTICISM"),
					Game.researchTypeMap.get("WITCHCRAFT"),
					Game.researchTypeMap.get("NECROMANCY")},
			new ResearchType[] {Game.researchTypeMap.get("CIVILIZATION")},
		};
	}
	
	public void updateButtons() {
		final int BUTTON_HEIGHT = 35;
		final int Y_PADDING = 10;
		final int X_PADDING = 10;
		int maxY = 0;
		int numButtonsProcessed = 0;
		for (int buttonRow = 0; buttonRow < layout.length; buttonRow++) {
			int xoffset = 0;
			for (int buttonCol = 0; buttonCol < layout[buttonRow].length; buttonCol++) {
				Research research = gameView.getFaction().getResearch(layout[buttonRow][buttonCol]);
				JButton button = researchButtons.get(layout[buttonRow][buttonCol]);
				numButtonsProcessed++;

				int w;
				if (research.isCompleted()) {
					button.setEnabled(false);
					button.setVisible(true);
					w = 35;
				}
				else if (research.getRequirement().areRequirementsMet()) {
					button.setEnabled(true);
					button.setVisible(true);
					w = 150;
				}
				else {
					button.setEnabled(false);
					if (xoffset > 0) {
						button.setVisible(true);
						w = 35;
					}
					else {
						button.setVisible(false);
						continue;
					}
				}

				int x = xoffset;
				xoffset = x + w + X_PADDING;
				int y = buttonRow * (BUTTON_HEIGHT + Y_PADDING);
				
				if (button.isVisible()) {
					button.setBounds(x, y, w, BUTTON_HEIGHT);
					maxY = Math.max(maxY, button.getBounds().y + button.getBounds().height);
				}
			}
		}
		buttonsPanel.setPreferredSize(new Dimension(ClientGUI.GUIWIDTH, maxY + 50));
		int totalHeight = progressPanel.getPreferredSize().height + buttonsPanel.getPreferredSize().height;
		scrollingPanel.setPreferredSize(new Dimension(ClientGUI.GUIWIDTH, totalHeight));
		
		if (numButtonsProcessed != Game.researchTypeList.size()) {
			throw new RuntimeException("RESEARCH TYPE WITHOUT ASSIGNED POSITION");
		}
	}
	
	public JPanel getRootPanel() {
		return scrollingPanel.getRootPanel();
	}
}
