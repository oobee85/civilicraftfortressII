package ui.graphics.vanilla;

import java.awt.Color;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import javax.swing.ImageIcon;

import game.UnitType;
import utils.Utils;

public class FactionColoring {

	public static final int ON = Color.WHITE.getRGB();
	public static final int OFF = Color.BLACK.getRGB();

	private static HashMap<Color, HashMap<UnitType, BufferedImage>> map = new HashMap<>();
	
	public static BufferedImage getImage(UnitType type, Color factionColor, Image alreadyDrawn, int size) {
		
		if (!map.containsKey(factionColor)) {
			map.put(factionColor, new HashMap<>());
		}
		
		HashMap<UnitType, BufferedImage> typeMap = map.get(factionColor);
		if (!typeMap.containsKey(type)) {
			ImageIcon factionColorMaskImageIcon = type.getMipMap().getFactionColorMask(size);
			if (factionColorMaskImageIcon == null) {
				return null;
			}
			BufferedImage mask = Utils.toBufferedImage(factionColorMaskImageIcon.getImage(), false);
			BufferedImage colorMask = new BufferedImage(mask.getWidth(), mask.getHeight(), BufferedImage.TYPE_4BYTE_ABGR);

			int[] data = new int[mask.getWidth() * mask.getHeight() * 4];
			for (int x = 0; x < mask.getWidth(); x++) {
				for (int y = 0; y < mask.getHeight(); y++) {
					if (mask.getRGB(x, y) != OFF) {
						colorMask.setRGB(x, y, factionColor.getRGB());
					}
//					else {
//						
//					}
				}
			}
//			colorMask.getRaster().setPixels(0, 0, mask.getWidth(), mask.getHeight(), data);
			typeMap.put(type, colorMask);
		}
		
		return typeMap.get(type);
	}
}
