package com.serpentsrequiem;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.List;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.Perspective;
import net.runelite.api.Point;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.coords.WorldPoint;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;

/** Lights up the player's own marked tiles for the page the guide is on. */
class ZulrahTileOverlay extends Overlay
{
	private static final Color STAND = new Color(90, 255, 120);
	private static final Color NEXT = new Color(255, 200, 70);
	private static final Color DODGE = new Color(255, 110, 90);
	private static final Color MARKED = new Color(200, 200, 200);

	private final Client client;
	private final SerpentsRequiemConfig config;
	private final ZulrahKeys keys;
	private final ZulrahTiles tiles;

	@Inject
	ZulrahTileOverlay(SerpentsRequiemPlugin plugin, Client client, SerpentsRequiemConfig config, ZulrahKeys keys, ZulrahTiles tiles)
	{
		super(plugin);
		this.client = client;
		this.config = config;
		this.keys = keys;
		this.tiles = tiles;
		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.ABOVE_SCENE);
	}

	@Override
	public Dimension render(Graphics2D g)
	{
		if (!config.showTiles())
		{
			return null;
		}
		if (tiles.isSettingUp())
		{
			for (ZulrahGuide.Stand s : ZulrahGuide.Stand.values())
			{
				tile(g, s, MARKED, List.of(new Line(s.label, MARKED)), false);
			}
			return null;
		}

		ZulrahGuide guide = keys.getGuide();
		ZulrahGuide.Phase now;
		List<ZulrahGuide.Phase> next;
		synchronized (guide)
		{
			if (!guide.isOpen())
			{
				return null;
			}
			now = guide.current();
			next = guide.choices();
		}
		// Unknown until the player picks what Zulrah turned into.
		ZulrahGuide.Phase then = next.size() == 1 ? next.get(0) : null;
		boolean notes = config.tileNotes();
		if (then != null && then.stand != now.stand)
		{
			tile(g, then.stand, NEXT, nextLines(then, notes && config.prayers()), false);
		}
		if (now.dodge() != null)
		{
			tile(g, now.dodge(), DODGE, List.of(new Line("Step here for the tail", DODGE)), false, true);
		}
		tile(g, now.stand, STAND, nowLines(now, then, keys.jadPrayer(), notes, config.prayers()), true);
		return null;
	}

	static class Line
	{
		final String text;
		final Color color;

		Line(String text, Color color)
		{
			this.text = text;
			this.color = color;
		}
	}

	static List<Line> nowLines(ZulrahGuide.Phase now, ZulrahGuide.Phase then, String jad, boolean notes, boolean prayers)
	{
		List<Line> out = new ArrayList<>();
		out.add(new Line("Stand here", STAND));
		if (notes)
		{
			if (prayers)
			{
				out.add(jad == null ? new Line(now.prayer(), prayerColor(now.pray)) : new Line("Pray " + jad + " now", prayerColor(jad)));
			}
			if (now.note != null)
			{
				out.add(new Line(now.note, MARKED));
			}
			// When you stay put there is no second tile to carry the upcoming swap.
			if (then != null && then.stand == now.stand)
			{
				out.add(new Line(prayers ? "Next: stay, " + lower(then.prayer()) : "Next: stay", NEXT));
			}
		}
		return out;
	}

	static List<Line> nextLines(ZulrahGuide.Phase then, boolean notes)
	{
		List<Line> out = new ArrayList<>();
		out.add(new Line("Next", NEXT));
		if (notes)
		{
			out.add(new Line(then.prayer(), prayerColor(then.pray)));
		}
		return out;
	}

	private static String lower(String s)
	{
		return Character.toLowerCase(s.charAt(0)) + s.substring(1);
	}

	private static Color prayerColor(String pray)
	{
		return pray == null ? MARKED
			: pray.startsWith("Range") ? new Color(120, 235, 110)
			: new Color(100, 190, 255);
	}

	private void tile(Graphics2D g, ZulrahGuide.Stand stand, Color color, List<Line> lines, boolean arrow)
	{
		tile(g, stand, color, lines, arrow, false);
	}

	/** @param below write under the tile, for one that sits right next to another */
	private void tile(Graphics2D g, ZulrahGuide.Stand stand, Color color, List<Line> lines, boolean arrow, boolean below)
	{
		WorldPoint saved = tiles.get(stand);
		if (saved == null)
		{
			return;
		}
		// Empty anywhere but the shrine.
		for (WorldPoint wp : WorldPoint.toLocalInstance(client.getTopLevelWorldView(), saved))
		{
			LocalPoint at = LocalPoint.fromWorld(client.getTopLevelWorldView(), wp);
			Polygon poly = at == null ? null : Perspective.getCanvasTilePoly(client, at);
			if (poly == null)
			{
				continue;
			}
			Point centre = Perspective.localToCanvas(client, at, wp.getPlane());
			int drop = below ? poly.getBounds().height / 2 + 30 : 0;
			draw(g, poly, centre == null ? null : new java.awt.Point(centre.getX(), centre.getY() + drop),
				color, lines, arrow, System.currentTimeMillis());
		}
	}

	static void draw(Graphics2D g, Polygon poly, java.awt.Point centre, Color color, List<Line> lines, boolean arrow, long time)
	{
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), arrow ? 90 : 30));
		g.fillPolygon(poly);
		g.setColor(color);
		g.setStroke(new BasicStroke(arrow ? 3 : 2));
		g.drawPolygon(poly);
		if (centre == null)
		{
			return;
		}

		int y = centre.y - 14;
		if (arrow)
		{
			int tip = centre.y - 16 - (int) (8 * Math.abs(Math.sin(time / 250.0)));
			int x = centre.x;
			Polygon p = new Polygon(
				new int[]{x, x - 16, x - 6, x - 6, x + 6, x + 6, x + 16},
				new int[]{tip, tip - 18, tip - 18, tip - 40, tip - 40, tip - 18, tip - 18}, 7);
			g.setColor(color);
			g.fillPolygon(p);
			g.setColor(Color.BLACK);
			g.setStroke(new BasicStroke(2));
			g.drawPolygon(p);
			y = centre.y - 72;
		}
		g.setFont(FontManager.getRunescapeBoldFont());
		y -= 15 * (lines.size() - 1);
		for (Line line : lines)
		{
			int x = centre.x - g.getFontMetrics().stringWidth(line.text) / 2;
			g.setColor(Color.BLACK);
			g.drawString(line.text, x + 1, y + 1);
			g.setColor(line.color);
			g.drawString(line.text, x, y);
			y += 15;
		}
	}
}
