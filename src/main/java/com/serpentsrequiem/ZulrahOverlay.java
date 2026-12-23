package com.serpentsrequiem;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.util.List;
import javax.inject.Inject;
import net.runelite.client.config.Keybind;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.util.ImageUtil;

/** Draws the page {@link ZulrahGuide} is on. */
class ZulrahOverlay extends Overlay
{
	private static final int WIDTH = 250;
	private static final BufferedImage MAGIC = load("protect-from-magic");
	private static final BufferedImage MISSILES = load("protect-from-missiles");
	private static final BufferedImage ATTACK = load("hitsplat");
	private static final BufferedImage VENOM = load("venom");
	private static final BufferedImage SNAKELING = load("snakeling");
	private static final Color NOW = Color.WHITE;
	private static final Color NEXT = new Color(255, 200, 70);

	private static final Color URGENT = new Color(255, 110, 90);

	private final ZulrahKeys keys;
	private final ZulrahTiles tiles;
	private final SerpentsRequiemConfig config;

	@Inject
	ZulrahOverlay(SerpentsRequiemPlugin plugin, ZulrahKeys keys, ZulrahTiles tiles, SerpentsRequiemConfig config)
	{
		super(plugin);
		this.keys = keys;
		this.tiles = tiles;
		this.config = config;
		setPosition(OverlayPosition.TOP_RIGHT);
	}

	@Override
	public Dimension render(Graphics2D g)
	{
		ZulrahGuide.Stand wanted = tiles.wanted();
		if (wanted != null)
		{
			return paintSetup(g, wanted, tiles.step(), tiles.problem(), config.mark(), config.next(), config.close());
		}
		return paint(g, keys.getGuide(), keys.status(), keys.jadPrayer(), Look.of(config), new Keybind[]{config.pick1(), config.pick2(), config.pick3()});
	}

	private static BufferedImage load(String name)
	{
		return ImageUtil.loadImageResource(ZulrahOverlay.class, name + ".png");
	}

	static Dimension paintSetup(Graphics2D g, ZulrahGuide.Stand wanted, int step, String problem, Keybind mark, Keybind skip, Keybind stop)
	{
		int height = 212;
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setColor(new Color(20, 20, 20, 200));
		g.fillRect(0, 0, WIDTH, height);
		Font bold = FontManager.getRunescapeBoldFont();
		Font plain = FontManager.getRunescapeFont();
		text(g, "Mark your tiles, " + step + "/" + ZulrahGuide.Stand.values().length, 8, 17, NEXT, bold);
		Graphics2D m = arena(g);
		cross(m, wanted, NOW, 2.4f);
		m.dispose();
		text(g, wanted.label, 8, 140, NOW, bold);
		text(g, problem == null ? "Face south, point at the tile" : problem, 8, 156, problem == null ? NOW : URGENT, plain);
		text(g, mark + " to mark it", 8, 172, NOW, plain);
		text(g, skip + " to skip, " + stop + " to stop", 8, 188, Color.LIGHT_GRAY, plain);
		return new Dimension(WIDTH, height);
	}

	static Dimension paint(Graphics2D g, ZulrahGuide guide, String status, String jad, Look look, Keybind[] picks)
	{
		ZulrahGuide.Phase now;
		List<ZulrahGuide.Phase> next;
		String progress;
		// Hotkeys arrive on another thread, so read one consistent page.
		synchronized (guide)
		{
			if (!guide.isOpen())
			{
				return null;
			}
			now = guide.current();
			next = guide.choices();
			progress = guide.progress();
		}

		boolean choice = next.size() > 1;
		int icons = look.anyIcons() ? 28 : 0;
		int height = 196 + icons + (look.weakness ? 16 : 0) + 16 * (choice ? next.size() : 3) - (look.prayers ? 0 : choice ? 16 : 32);
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setColor(new Color(20, 20, 20, 200));
		g.fillRect(0, 0, WIDTH, height);

		Font bold = FontManager.getRunescapeBoldFont();
		Font plain = FontManager.getRunescapeFont();
		text(g, progress, 8, 17, NEXT, bold);
		g.setFont(bold);
		text(g, status, WIDTH - 8 - g.getFontMetrics().stringWidth(status), 17, status.matches("Dive [0-2]\\..*") ? URGENT : NOW, bold);
		map(g, now, choice ? null : next.get(0), look);

		if (icons > 0)
		{
			icons(g, now, look, 8, 128);
		}
		int y = 140 + icons;
		text(g, "Now: " + now.title(), 8, y, look.text(now.form), bold);
		text(g, "Stand: " + now.stand.label, 8, y += 16, NOW, plain);
		if (jad != null)
		{
			text(g, "Pray now: " + jad, 8, y += 16, URGENT, bold);
		}
		else if (look.prayers)
		{
			text(g, "Pray: " + (now.pray == null ? "nothing needed" : now.pray), 8, y += 16, NOW, plain);
		}
		if (look.weakness)
		{
			text(g, "Weak to: " + now.weakness(), 8, y += 16, NOW, plain);
		}
		text(g, now.note == null ? "" : now.note, 8, y += 16, Color.LIGHT_GRAY, plain);
		y += 18;
		if (choice)
		{
			for (int i = 0; i < next.size(); i++)
			{
				text(g, picks[i] + "  if " + next.get(i).title(), 8, y, look.text(next.get(i).form), bold);
				y += 16;
			}
		}
		else
		{
			text(g, "Next: " + next.get(0).title(), 8, y, look.text(next.get(0).form), bold);
			text(g, "Stand: " + next.get(0).stand.label, 8, y + 16, NEXT, plain);
			if (look.prayers)
			{
				text(g, "Pray: " + (next.get(0).pray == null ? "nothing needed" : next.get(0).pray), 8, y + 32, NEXT, plain);
			}
		}
		return new Dimension(WIDTH, height);
	}

	/** What this phase will do: prayers in order, then attacks, venom clouds and snakelings. */
	private static void icons(Graphics2D g, ZulrahGuide.Phase p, Look look, int x, int y)
	{
		if (look.prayerIcons && p.pray != null)
		{
			boolean jad = p.isJad();
			boolean rangeFirst = p.startsWithRange();
			x = icon(g, rangeFirst ? MISSILES : MAGIC, "", x, y);
			if (jad)
			{
				x = icon(g, rangeFirst ? MAGIC : MISSILES, "", x, y);
			}
		}
		if (look.attackIcons && p.attacks > 0)
		{
			x = icon(g, ATTACK, "x" + p.attacks, x, y);
		}
		if (look.venomIcons && p.venom > 0)
		{
			x = icon(g, VENOM, "x" + p.venom, x, y);
		}
		if (look.snakelingIcons && p.snakelings > 0)
		{
			icon(g, SNAKELING, "x" + p.snakelings, x, y);
		}
	}

	private static int icon(Graphics2D g, BufferedImage img, String label, int x, int y)
	{
		g.drawImage(img, x, y + (24 - img.getHeight()) / 2, null);
		x += img.getWidth() + 2;
		if (!label.isEmpty())
		{
			Font bold = FontManager.getRunescapeBoldFont();
			text(g, label, x, y + 17, NOW, bold);
			g.setFont(bold);
			x += g.getFontMetrics().stringWidth(label);
		}
		return x + 8;
	}

	/** Draws the empty shrine and returns graphics in map coordinates; dispose them after use. */
	private static Graphics2D arena(Graphics2D g)
	{
		Graphics2D m = (Graphics2D) g.create();
		m.translate(61, 38);
		m.scale(1.6, 1.4);

		Path2D arena = new Path2D.Double();
		arena.moveTo(17, 50);
		arena.curveTo(8, 38, 18, 30, 18, 24);
		arena.curveTo(22, 4, 58, 4, 62, 24);
		arena.curveTo(62, 30, 72, 38, 63, 50);
		m.setStroke(new BasicStroke(17, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		m.setColor(new Color(120, 120, 110));
		m.draw(arena);
		m.setStroke(new BasicStroke(15, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		m.setColor(new Color(55, 60, 55));
		m.draw(arena);
		m.setColor(new Color(160, 160, 150));
		m.fillRect(25, 15, 4, 4);
		m.fillRect(51, 15, 4, 4);
		return m;
	}

	private static void map(Graphics2D g, ZulrahGuide.Phase now, ZulrahGuide.Phase next, Look look)
	{
		Graphics2D m = arena(g);

		if (next != null)
		{
			m.setStroke(new BasicStroke(1.5f));
			m.setColor(look.color(next.form));
			m.drawOval(next.spawn.x - 7, next.spawn.y - 7, 14, 14);
			if (next.stand != now.stand)
			{
				cross(m, next.stand, NEXT, 1.3f);
			}
		}
		m.setColor(look.color(now.form));
		m.fillOval(now.spawn.x - 5, now.spawn.y - 5, 10, 10);
		if (now.dodge() != null)
		{
			cross(m, now.dodge(), URGENT, 1.6f);
		}
		cross(m, now.stand, NOW, 2.4f);
		m.dispose();
	}

	private static void cross(Graphics2D m, ZulrahGuide.Stand at, Color color, float width)
	{
		Stroke old = m.getStroke();
		m.setStroke(new BasicStroke(width));
		m.setColor(color);
		m.drawLine(at.x - 3, at.y - 3, at.x + 3, at.y + 3);
		m.drawLine(at.x - 3, at.y + 3, at.x + 3, at.y - 3);
		m.setStroke(old);
	}

	private static void text(Graphics2D g, String s, int x, int y, Color color, Font font)
	{
		g.setFont(font);
		g.setColor(Color.BLACK);
		g.drawString(s, x + 1, y + 1);
		g.setColor(color);
		g.drawString(s, x, y);
	}
}
