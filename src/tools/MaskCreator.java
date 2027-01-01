package tools;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Point;
import java.awt.Toolkit;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.awt.event.MouseMotionListener;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

import javax.imageio.ImageIO;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.JToggleButton;

import ui.graphics.vanilla.FactionColoring;

public class MaskCreator {
	
	JFrame frame;
	JPanel buttonPanel;
	JButton openButton;
	JButton openMaskButton;
	JButton saveButton;
	JButton resetMaskButton;
	JToggleButton showHideMaskButton;
	JPanel imageView;
	final JFileChooser fc = new JFileChooser();
	
	File defaultMaskSaveTarget;
	BufferedImage loadedImage;
	BufferedImage maskImage;
	boolean showMaskImage = true;
	
	int lastX;
	int lastY;
	int lastPixelSize;
	boolean currentDragIsSettingToWhite = false;
	
	public MaskCreator() {
		fc.addChoosableFileFilter(new ImageFilter());
		fc.setAcceptAllFileFilterUsed(false);
		String currentDirectory = System.getProperty("user.dir");
		if (currentDirectory != null) {
			fc.setCurrentDirectory(new File(currentDirectory));
		}

		frame = new JFrame("Mask Creator");
		
		Dimension screenSize = Toolkit.getDefaultToolkit().getScreenSize();
		frame.setSize(screenSize.width * 9 / 10, screenSize.height * 9 / 10);
		frame.setLocationRelativeTo(null);
		frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
		
		buttonPanel = new JPanel();
		frame.add(buttonPanel, BorderLayout.NORTH);
		buttonPanel.setBackground(Color.black);
		
		openButton = new JButton("Choose Image File");
		buttonPanel.add(openButton);
		openButton.addActionListener(e -> {
			int returnVal = fc.showOpenDialog(frame);

	        if (returnVal == JFileChooser.APPROVE_OPTION) {
	            loadImage(fc.getSelectedFile());
	        }
		});
		
		openMaskButton = new JButton("Choose Mask File");
		buttonPanel.add(openMaskButton);
		openMaskButton.addActionListener(e -> {
			int returnVal = fc.showOpenDialog(frame);

	        if (returnVal == JFileChooser.APPROVE_OPTION) {
	            loadMaskImage(fc.getSelectedFile());
	        }
		});
		
		saveButton = new JButton("Save");
		buttonPanel.add(saveButton);
		saveButton.setEnabled(false);
		saveButton.addActionListener(e -> {
			if (defaultMaskSaveTarget != null) {
				fc.setSelectedFile(defaultMaskSaveTarget);
			}
			int result = fc.showSaveDialog(null);
	        if (result == JFileChooser.APPROVE_OPTION) {
	            File selectedFile = fc.getSelectedFile();
	            saveMask(selectedFile);
	        }
		});
		
		resetMaskButton = new JButton("Reset Mask");
		buttonPanel.add(resetMaskButton);
		resetMaskButton.setEnabled(false);
		resetMaskButton.addActionListener(e -> {
			resetMask();
			imageView.repaint();
		});
		
		showHideMaskButton = new JToggleButton("Hide Mask");
		buttonPanel.add(showHideMaskButton);
		showHideMaskButton.setEnabled(false);
		showHideMaskButton.setSelected(!showMaskImage);
		showHideMaskButton.addActionListener(e -> {
			showMaskImage = !showHideMaskButton.isSelected();
			if (showHideMaskButton.isSelected()) {
				showHideMaskButton.setText("Show Mask");
			}
			else {
				showHideMaskButton.setText("Hide Mask");
			}
			imageView.repaint();
		});
		
		imageView = new JPanel() {
			@Override
			public void paintComponent(Graphics g) {
				
				g.setColor(Color.black);
				g.fillRect(0, 0, imageView.getWidth(), imageView.getHeight());
				
				if (loadedImage != null) {
					int pixelWidth = (imageView.getWidth() - 10) / loadedImage.getWidth();
					int pixelHeight = (imageView.getHeight() - 10) / loadedImage.getHeight();
					int pixelSize = Math.max(1, Math.min(pixelWidth, pixelHeight));
					int imageDrawWidth = loadedImage.getWidth() * pixelSize;
					int imageDrawHeight = loadedImage.getHeight() * pixelSize;
					int x = (imageView.getWidth() - imageDrawWidth) / 2;
					int y = (imageView.getHeight() - imageDrawHeight) / 2;
					g.setColor(Color.white);
					g.drawRect(x-1, y-1, imageDrawWidth + 2, imageDrawHeight + 2);
					g.drawImage(loadedImage, x, y, imageDrawWidth, imageDrawHeight, null);
					
					if (showMaskImage) {
						final int maskInset = pixelSize/8;
						for (int row = 0; row < maskImage.getHeight(); row++) {
							for (int col = 0; col < maskImage.getWidth(); col++) {
								int color = maskImage.getRGB(col, row);
								if (color != FactionColoring.OFF) {
									g.fillRect(x + col*pixelSize + maskInset,
											y + row*pixelSize + maskInset,
											pixelSize - maskInset*2, pixelSize - maskInset*2);
								}
							}
						}
					}
					lastPixelSize = pixelSize;
					lastX = x;
					lastY = y;
				}
			}
		};
		frame.add(imageView, BorderLayout.CENTER);
		imageView.addMouseListener(new MouseListener() {
			
			@Override
			public void mouseReleased(MouseEvent e) {
			}
			
			@Override
			public void mousePressed(MouseEvent e) {
				Point clickedPoint = imageViewXYToImageCoords(e.getPoint());
				if (clickedPoint != null) {
					toggleMaskOn(clickedPoint);
				}
			}
			
			@Override
			public void mouseExited(MouseEvent e) {
				// TODO Auto-generated method stub
				
			}
			
			@Override
			public void mouseEntered(MouseEvent e) {
				// TODO Auto-generated method stub
				
			}
			
			@Override
			public void mouseClicked(MouseEvent e) {
				// TODO Auto-generated method stub
				
			}
		});
		imageView.addMouseMotionListener(new MouseMotionListener() {
			
			@Override
			public void mouseMoved(MouseEvent e) {
				// TODO Auto-generated method stub

				imageView.repaint();
			}
			
			@Override
			public void mouseDragged(MouseEvent e) {
				Point clickedPoint = imageViewXYToImageCoords(e.getPoint());
				if (clickedPoint != null) {
					draggedOnMask(clickedPoint);
				}
			}
		});
	}
	
	private Point imageViewXYToImageCoords(Point p) {
		int x = p.x;
		int y = p.y;
		if (x < lastX
				|| x >= lastX + imageView.getWidth() * lastPixelSize
				|| y < 0
				|| y >= lastY + imageView.getHeight() * lastPixelSize) {
			return null;
		}
		int imageX = (x - lastX) / lastPixelSize;
		int imageY = (y - lastY) / lastPixelSize;
		return new Point(imageX, imageY);
	}
	
	private void loadImage(File file) {
		try {
			String filepathOfLoadedImage = file.getAbsolutePath();
			int index = filepathOfLoadedImage.lastIndexOf('.');
			if (index != -1) {
				defaultMaskSaveTarget = new File(filepathOfLoadedImage.substring(0, index) + "_mask" + filepathOfLoadedImage.substring(index));
			}
			else {
				defaultMaskSaveTarget = null;
			}
			loadedImage = ImageIO.read(file);
			resetMask();
			imageView.repaint();
			
			saveButton.setEnabled(true);
			resetMaskButton.setEnabled(true);
			showHideMaskButton.setEnabled(true);
		} catch (IOException e) {
			e.printStackTrace();
		}
	}
	
	private void loadMaskImage(File file) {
		try {
			defaultMaskSaveTarget = file;
			maskImage = ImageIO.read(file);
			imageView.repaint();
		} catch (IOException e) {
			e.printStackTrace();
		}
	}
	
	private void saveMask(File file) {
		try {
			ImageIO.write(maskImage, "png", file);
		} catch (IOException e) {
			e.printStackTrace();
		}
	}
	
	private void resetMask() {
		maskImage = new BufferedImage(loadedImage.getWidth(), loadedImage.getHeight(), BufferedImage.TYPE_BYTE_BINARY);
	}
	
	private void toggleMaskOn(Point p) {
		if (maskImage.getRGB(p.x, p.y) == Color.BLACK.getRGB()) {
			maskImage.setRGB(p.x, p.y, Color.WHITE.getRGB());
			currentDragIsSettingToWhite = true;
		}
		else {
			maskImage.setRGB(p.x, p.y, Color.BLACK.getRGB());
			currentDragIsSettingToWhite = false;
		}
		imageView.repaint();
	}
	
	private void draggedOnMask(Point p) {
		int targetColor = currentDragIsSettingToWhite ? FactionColoring.ON : FactionColoring.OFF;
		if (maskImage.getRGB(p.x, p.y) != targetColor) {
			maskImage.setRGB(p.x, p.y, targetColor);
			imageView.repaint();
		}
	}
	
	private void show() {
		frame.setVisible(true);
	}

	public static void main(String[] args) {
		MaskCreator mask = new MaskCreator();
		mask.show();
	}

}
