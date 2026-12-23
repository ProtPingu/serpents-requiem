package com.serpentsrequiem;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import javax.inject.Inject;
import net.runelite.client.game.ItemManager;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayPosition;

/** A box with the ring in it, for as long as {@link RecoilReminder} wants one put on. */
class RecoilOverlay extends Overlay
{
	private static final String TEXT = "Equip your ring of recoil";
	private static final int HEIGHT = 40;
	private static final int BLINK_MS = 600;

	private final Shrine shrine;
	private final SerpentsRequiemConfig config;
	private final ItemManager items;

	@Inject
	RecoilOverlay(SerpentsRequiemPlugin plugin, Shrine shrine, SerpentsRequiemConfig config, ItemManager items)
	{
		super(plugin);
		this.shrine = shrine;
		this.config = config;
		this.items = items;
		setPosition(OverlayPosition.TOP_CENTER);
	}

	@Override
	public Dimension render(Graphics2D g)
	{
		int ring = shrine.recoil().ring();
		if (ring == -1 || !config.recoilReminder())
		{
			return null;
		}
		return paint(g, items.getImage(ring), config.snakelingColor(), System.currentTimeMillis() / BLINK_MS % 2 == 0);
	}

	static Dimension paint(Graphics2D g, BufferedImage ring, Color color, boolean bright)
	{
		Font bold = FontManager.getRunescapeBoldFont();
		g.setFont(bold);
		int width = 48 + g.getFontMetrics().stringWidth(TEXT) + 10;
		g.setColor(new Color(20, 20, 20, 200));
		g.fillRect(0, 0, width, HEIGHT);
		g.setColor(bright ? color : color.darker().darker());
		g.drawRect(0, 0, width - 1, HEIGHT - 1);
		g.drawRect(1, 1, width - 3, HEIGHT - 3);
		g.drawImage(ring, 8, (HEIGHT - ring.getHeight()) / 2, null);
		g.setColor(Color.BLACK);
		g.drawString(TEXT, 49, 26);
		g.setColor(Color.WHITE);
		g.drawString(TEXT, 48, 25);
		return new Dimension(width, HEIGHT);
	}
}
