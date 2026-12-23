package com.serpentsrequiem;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import java.util.EnumMap;
import java.util.Map;
import net.runelite.api.coords.WorldPoint;
import org.junit.Test;

public class ShrineTest
{
	@Test
	public void killTimesBestAndRate()
	{
		KillLog k = new KillLog();
		assertEquals("start not seen", null, k.killed(5_000));
		k.fighting(10_000);
		k.fighting(40_000); // resurfacing doesn't restart the clock
		assertEquals("Zulrah kill 1: 1:30 (new best), average 1:30", k.killed(100_000));
		k.fighting(160_000);
		assertEquals("Zulrah kill 2: 1:40 (best 1:30), average 1:35, 29 kills an hour", k.killed(260_000));
		k.fighting(300_000);
		k.abandon();
		assertEquals("a death isn't a kill", null, k.killed(310_000));
		assertEquals(90_000, k.getBest());
	}

	@Test
	public void sharedTilesRoundTripAndBadCodesChangeNothing()
	{
		Map<ZulrahGuide.Stand, WorldPoint> t = new EnumMap<>(ZulrahGuide.Stand.class);
		t.put(ZulrahGuide.Stand.TOP, new WorldPoint(2268, 3069, 0));
		t.put(ZulrahGuide.Stand.LEFT_TIP, new WorldPoint(2270, 3075, 0));
		String code = ZulrahTiles.toCode(t);
		assertEquals(t, ZulrahTiles.fromCode("  " + code + "\n"));
		for (String bad : new String[]{null, "", "hello", "serpents-requiem:", code + "TOP=1,2", code + "NOPE=2268,3069,0",
			"serpents-requiem:TOP=3222,3218,0"})
		{
			assertTrue(String.valueOf(bad), ZulrahTiles.fromCode(bad).isEmpty());
		}
	}

	@Test
	public void remindsAboutACarriedRecoilOnlyWhileSnakelingsAreOut()
	{
		int recoil = 2550;
		int seers = 6731;
		int[] bag = {385, recoil};
		RecoilReminder r = new RecoilReminder();
		assertFalse("no snakelings", r.update(false, seers, bag));
		assertEquals(-1, r.ring());
		assertTrue("snakelings came out", r.update(true, seers, bag));
		assertEquals(recoil, r.ring());
		assertFalse("only spoken once", r.update(true, seers, bag));
		assertEquals("still shown", recoil, r.ring());
		r.update(true, recoil, new int[]{385, seers});
		assertEquals("put on", -1, r.ring());
		assertTrue("shattered, with a spare", r.update(true, -1, bag));
		assertFalse("none carried", r.update(true, seers, new int[]{385}));
		assertEquals(-1, r.ring());
		r.update(true, 20655, bag);
		assertEquals("ring of suffering with recoil counts", -1, r.ring());
		assertTrue("the clip exists", Voice.class.getResource("recoil.wav") != null);
	}

	@Test
	public void everyRedPhaseHasASpotToDodgeTo()
	{
		int reds = 0;
		for (int r = 1; r <= 4; r++)
		{
			for (ZulrahGuide.Phase p : ZulrahGuide.rotation(r))
			{
				boolean red = p.form == ZulrahGuide.Form.RED;
				reds += red ? 1 : 0;
				assertEquals(p.title(), red, p.dodge() != null);
				assertFalse(p.title(), p.stand == p.dodge());
			}
		}
		assertEquals(8, reds);
	}

	@Test
	public void aCodeWithEverySpotStillPastes()
	{
		Map<ZulrahGuide.Stand, WorldPoint> t = new EnumMap<>(ZulrahGuide.Stand.class);
		for (ZulrahGuide.Stand s : ZulrahGuide.Stand.values())
		{
			t.put(s, new WorldPoint(2268, 3069, 0));
		}
		assertEquals(t, ZulrahTiles.fromCode(ZulrahTiles.toCode(t)));
	}

	@Test
	public void onlySnakelingsAreHighlighted()
	{
		assertTrue(Shrine.isSnakeling(2045));
		assertTrue(Shrine.isSnakeling(2046));
		assertFalse("not Zulrah", Shrine.isSnakeling(2042));
	}

	@Test
	public void secondDivePressCorrectsTheFirst()
	{
		DiveTimer timer = new DiveTimer((k, v) -> { });
		timer.load("4_2", "20000");
		ZulrahSession s = new ZulrahSession(timer);
		s.next(0);
		s.next(1_000); // pressed out of habit after it opened by itself
		s.next(9_000);
		s.choose(2, 11_000);
		assertEquals("Dive 18.0", s.status(11_000));
	}
}
