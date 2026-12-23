package com.serpentsrequiem;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import java.util.stream.Collectors;
import net.runelite.api.coords.WorldPoint;
import org.junit.Test;

public class ZulrahGuideTest
{
	private static String code(ZulrahGuide.Phase p)
	{
		return p.form.name().substring(0, 1) + p.spawn.name().charAt(0)
			+ (p.pray != null && p.pray.contains("swap") ? "J" : "");
	}

	/** Form, position and Jad phase of every step, as listed on the OSRS Wiki. */
	@Test
	public void rotationsMatchWiki()
	{
		String[] wiki = {
			"GM RM BM GS RM BW GS BS GWJ RM",
			"GM RM BM GW BS RM GE BS GWJ RM",
			"GM GE RM BW GS BE GM GW BM GEJ BM",
			"GM BE GS BW RM GE GS BW GM BM GEJ BM",
		};
		for (int i = 0; i < wiki.length; i++)
		{
			assertEquals(wiki[i], ZulrahGuide.rotation(i + 1).stream()
				.map(ZulrahGuideTest::code).collect(Collectors.joining(" ")));
		}
	}

	@Test
	public void picksNarrowDownTheRotation()
	{
		ZulrahGuide g = new ZulrahGuide();
		g.next();
		assertEquals(3, g.choices().size());
		g.next();
		assertEquals("waits for a pick", "Zulrah, phase 1", g.progress());
		g.choose(3);
		assertEquals("RM", code(g.current()));
		g.next();
		assertEquals(2, g.choices().size());
		g.choose(2);
		assertEquals("Rotation 2, phase 4/10", g.progress());

		g.back();
		assertEquals("back re-opens the choice", 2, g.choices().size());
		g.choose(1);
		assertEquals("Rotation 1, phase 4/10", g.progress());
	}

	/** 1 green, 2 blue, 3 red, whenever her color settles it. */
	@Test
	public void pickKeysFollowHerColor()
	{
		ZulrahGuide.Form[] keys = {ZulrahGuide.Form.GREEN, ZulrahGuide.Form.BLUE, ZulrahGuide.Form.RED};
		for (int r = 1; r <= 4; r++)
		{
			ZulrahGuide g = new ZulrahGuide();
			g.next();
			for (int i = 1; i < ZulrahGuide.rotation(r).size(); i++)
			{
				ZulrahGuide.Phase want = ZulrahGuide.rotation(r).get(i);
				java.util.List<ZulrahGuide.Phase> options = g.choices();
				if (options.size() == 1)
				{
					g.next();
					continue;
				}
				boolean sameColor = options.stream().allMatch(p -> p.form == ZulrahGuide.Form.GREEN);
				int pick = 0;
				for (int k = 1; k <= options.size(); k++)
				{
					assertTrue(sameColor || options.get(k - 1).form == keys[k - 1]);
					pick = options.get(k - 1).looksLike(want) ? k : pick;
				}
				g.choose(pick);
				assertTrue(g.current().looksLike(want));
			}
		}
	}

	@Test
	public void everyRotationWrapsAround()
	{
		for (int pick = 1; pick <= 3; pick++)
		{
			ZulrahGuide g = new ZulrahGuide();
			g.next();
			assertEquals(null, g.current().pray);
			g.choose(pick);
			for (int i = 0; i < 30 && !g.progress().equals("Zulrah, phase 1"); i++)
			{
				if (g.choices().size() > 1)
				{
					g.choose(1);
				}
				else
				{
					g.next();
				}
			}
			assertEquals("Zulrah, phase 1", g.progress());
			assertEquals("Zulrah attacks on later laps", "Range", g.current().pray);
			assertEquals(3, g.choices().size());
			g.close();
			assertFalse(g.isOpen());
			g.next();
			assertTrue(g.isOpen());
			assertEquals(null, g.current().pray);
		}
	}

	@Test
	public void markedTilesSurviveSaving()
	{
		WorldPoint p = new WorldPoint(2268, 3069, 0);
		assertEquals(p, ZulrahTiles.decode(ZulrahTiles.encode(p)));
		for (String bad : new String[]{null, "", "1,2", "a,b,c", "1,2,3,4"})
		{
			assertEquals(null, ZulrahTiles.decode(bad));
		}
	}

	@Test
	public void setupAsksForEachSpotOnceThenEnds()
	{
		int step = 0;
		int asked = 1;
		while ((step = ZulrahTiles.after(step, 5)) >= 0)
		{
			asked++;
		}
		assertEquals(5, asked);
		assertEquals("stays stopped", -1, ZulrahTiles.after(-1, 5));
	}

	private static String text(java.util.List<ZulrahTileOverlay.Line> lines)
	{
		return lines.stream().map(l -> l.text).collect(Collectors.joining(" | "));
	}

	@Test
	public void tileNotesShowPrayerAndNextSwap()
	{
		java.util.List<ZulrahGuide.Phase> r = ZulrahGuide.rotation(4);
		assertEquals("Stand here | Pray Mage | Snakelings", text(ZulrahTileOverlay.nowLines(r.get(1), r.get(2), null, true, true)));
		assertEquals("Next | Pray Range", text(ZulrahTileOverlay.nextLines(r.get(2), true)));
		assertEquals("Stand here | Pray Range | Venom clouds | Next: stay, pray Mage",
			text(ZulrahTileOverlay.nowLines(r.get(2), r.get(3), null, true, true)));
		assertEquals("Stand here | No prayer needed | No attacks yet, clouds only",
			text(ZulrahTileOverlay.nowLines(r.get(0), null, null, true, true)));
		assertEquals("Stand here", text(ZulrahTileOverlay.nowLines(r.get(2), r.get(3), null, false, true)));
	}

	/** attacks/venom/snakelings of every phase, as listed on the OSRS Wiki. */
	@Test
	public void phaseCountsMatchWiki()
	{
		String[] wiki = {
			"0/4/0 2/0/0 4/0/0 5/2/4 2/0/0 5/0/0 0/3/4 5/2/3 10/4/0 2/0/0",
			"0/4/0 2/0/0 4/0/0 0/3/4 5/2/4 2/0/0 5/0/0 5/2/3 10/4/0 2/0/0",
			"0/4/0 5/0/3 2/3/3 5/0/0 5/0/0 5/0/0 0/3/3 5/0/0 5/2/3 10/0/0 0/0/4",
			"0/4/0 6/0/4 4/2/0 4/0/4 2/2/0 4/0/0 0/3/6 5/0/4 5/0/0 4/3/0 8/0/0 0/0/4",
		};
		for (int i = 0; i < wiki.length; i++)
		{
			assertEquals(wiki[i], ZulrahGuide.rotation(i + 1).stream()
				.map(p -> p.attacks + "/" + p.venom + "/" + p.snakelings).collect(Collectors.joining(" ")));
		}
	}

	private static java.awt.image.BufferedImage draw(ZulrahGuide g, Look look)
	{
		java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(260, 340, java.awt.image.BufferedImage.TYPE_INT_RGB);
		net.runelite.client.config.Keybind[] picks = {
			net.runelite.client.config.Keybind.NOT_SET, net.runelite.client.config.Keybind.NOT_SET, net.runelite.client.config.Keybind.NOT_SET};
		ZulrahOverlay.paint(img.createGraphics(), g, "", null, look, picks);
		return img;
	}

	private static boolean same(java.awt.image.BufferedImage a, java.awt.image.BufferedImage b)
	{
		return java.util.Arrays.equals(a.getRGB(0, 0, 260, 340, null, 0, 260), b.getRGB(0, 0, 260, 340, null, 0, 260));
	}

	/** Every setting in the panel has to change what is drawn. */
	@Test
	public void eachColorAndIconSettingWorks()
	{
		java.awt.Color blue = new java.awt.Color(0x0033FF);
		java.awt.Color green = new java.awt.Color(0x19C204);
		java.awt.Color red = new java.awt.Color(0xFB0007);
		java.awt.Color pink = java.awt.Color.PINK;

		// Rotation 1, phase 4: green with a prayer, attacks, venom and snakelings; red next.
		ZulrahGuide g = new ZulrahGuide();
		g.next();
		g.choose(3);
		g.next();
		g.choose(1);
		java.awt.image.BufferedImage all = draw(g, new Look(blue, green, red, true, true, true, true, true, true));
		assertTrue(same(all, draw(g, new Look(blue, green, red, true, true, true, true, true, true))));
		assertFalse("range color", same(all, draw(g, new Look(blue, pink, red, true, true, true, true, true, true))));
		assertFalse("melee color", same(all, draw(g, new Look(blue, green, pink, true, true, true, true, true, true))));
		assertFalse("prayer icons", same(all, draw(g, new Look(blue, green, red, false, true, true, true, true, true))));
		assertFalse("attack icons", same(all, draw(g, new Look(blue, green, red, true, false, true, true, true, true))));
		assertFalse("venom icons", same(all, draw(g, new Look(blue, green, red, true, true, false, true, true, true))));
		assertFalse("snakeling icons", same(all, draw(g, new Look(blue, green, red, true, true, true, false, true, true))));
		g.next();
		assertFalse("mage color", same(draw(g, new Look(blue, green, red, true, true, true, true, true, true)),
			draw(g, new Look(pink, green, red, true, true, true, true, true, true))));
	}

	@Test
	public void backUndoesAnyPageTurn()
	{
		ZulrahGuide g = new ZulrahGuide();
		g.next();
		g.choose(2);
		for (int i = 0; i < 10; i++)
		{
			g.next();
		}
		assertEquals("Rotation 4, phase 12/12", g.progress());
		g.next();
		assertEquals("Zulrah, phase 1", g.progress());
		assertTrue(g.back());
		assertEquals("a stray press on the last phase", "Rotation 4, phase 12/12", g.progress());
		for (int i = 0; i < 11; i++)
		{
			assertTrue(g.back());
		}
		assertEquals("Zulrah, phase 1", g.progress());
		assertEquals("still the opening", null, g.current().pray);
		assertFalse(g.back());
	}

	@Test
	public void onlyShrineTilesCanBeMarked()
	{
		assertTrue(ZulrahTiles.atShrine(new WorldPoint(2268, 3069, 0)));
		assertTrue(ZulrahTiles.atShrine(new WorldPoint(2268, 3075, 0)));
		assertFalse(ZulrahTiles.atShrine(new WorldPoint(3222, 3218, 0)));
	}

	@Test
	public void weaknessAndJadShowInTheBox()
	{
		assertEquals("Magic", ZulrahGuide.rotation(1).get(1).weakness());
		assertEquals("Ranged", ZulrahGuide.rotation(1).get(2).weakness());
		assertEquals("Magic", ZulrahGuide.rotation(1).get(3).weakness());
		java.util.List<ZulrahGuide.Phase> r = ZulrahGuide.rotation(4);
		assertEquals("Stand here | Pray Range now", text(ZulrahTileOverlay.nowLines(r.get(10), r.get(11), "Range", true, true)));
	}

	/** With the main switch off, no text, icon or tile line may mention a prayer. */
	@Test
	public void prayerSwitchHidesEverything()
	{
		java.util.List<ZulrahGuide.Phase> r = ZulrahGuide.rotation(4);
		assertEquals("Stand here | Venom clouds | Next: stay",
			text(ZulrahTileOverlay.nowLines(r.get(2), r.get(3), null, true, false)));
		ZulrahGuide g = new ZulrahGuide();
		g.next();
		g.choose(2);
		java.awt.Color c = java.awt.Color.GREEN;
		assertFalse(same(draw(g, new Look(c, c, c, false, true, true, true, true, true)),
			draw(g, new Look(c, c, c, false, true, true, true, true, false))));
	}
}
