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

	private HashMap<JButton, ResearchType> researchButtons = new HashMap<>();
	private HashMap<ResearchType, JButton> researchButtons2 = new HashMap<>();
	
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
		int maxY = 0;
		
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
			researchButtons.put(button, researchType);
			researchButtons2.put(researchType, button);
			buttonsPanel.add(button);
		}
		arrangeButtons();
	}
	
	public void updateButtons() {
		int maxY = 0;
		for(Entry<JButton, ResearchType> entry : researchButtons.entrySet()) {
			JButton button = entry.getKey();
			Research research = gameView.getFaction().getResearch(entry.getValue());
			ResearchRequirement req = research.getRequirement();
			if (research.isCompleted()) {
				button.setEnabled(false);
				button.setVisible(true);
			}
			else if (req.areRequirementsMet()) {
				button.setEnabled(true);
				button.setVisible(true);
			}
			else {
				button.setEnabled(false);
				button.setVisible(false);
			}
			
			if (button.isVisible()) {
				maxY = Math.max(maxY, button.getBounds().y + button.getBounds().height);
			}
		}
		buttonsPanel.setPreferredSize(new Dimension(ClientGUI.GUIWIDTH, maxY + 50));
		int totalHeight = progressPanel.getPreferredSize().height + buttonsPanel.getPreferredSize().height;
		scrollingPanel.setPreferredSize(new Dimension(ClientGUI.GUIWIDTH, totalHeight));
	}
	
	private int arrangeButtons() {
		int maxY = 0;
		int numUnassigned = 0;
		for(Entry<JButton, ResearchType> entry : researchButtons.entrySet()) {
			int w = 150;
			int h = 30;
			int col = 0;
			int row = 0;
			switch(entry.getValue().name) {
			case "FARMING":
				col = 0; row = 0; break;
			case "BRONZE_WORKING":
				col = 0; row = 1; break;
			case "IRON_WORKING":
				col = 1; row = 1; break;
			case "ARMORING":
				col = 2; row = 1; break;
			case "TRAPPING":
				col = 0; row = 2; break;
			case "ANIMAL_HUSBANDRY":
				col = 1; row = 2; break;
			case "DOMESTICATION":
				col = 2; row = 2; break;
			case "MASONRY":
				col = 0; row = 3; break;
			case "MATHEMATICS":
				col = 1; row = 3; break;
			case "ENGINEERING":
				col = 2; row = 3; break;
			case "MYSTICISM":
				col = 0; row = 4; break;
			case "WITCHCRAFT":
				col = 1; row = 4; break;
			case "NECROMANCY":
				col = 2; row = 4; break;
			case "CIVILIZATION":
				col = 0; row = 5; break;
			default:
				col = 4;
				row = numUnassigned;
				numUnassigned++;
				break;
			}
			int x = 0 + col*(w/2 + 10);
			int additionalHeight = (row > 1) ? (row-1)*h: 0;
			int y = 10 + row*(h + 10) + additionalHeight + (col*h);
			maxY = (y+h > maxY) ? (y+h) : maxY;
			entry.getKey().setBounds(x, y, w, h);
		}
		return maxY;
	}
	
	public JPanel getRootPanel() {
		return scrollingPanel.getRootPanel();
	}
}
