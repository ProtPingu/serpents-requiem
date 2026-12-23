package com.serpentsrequiem;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.runelite.client.config.Keybind;
import org.junit.Test;

public class ZulrahSessionTest
{
	private final Map<String, String> saved = new HashMap<>();
	private final DiveTimer timer = new DiveTimer(saved::put);
	private final ZulrahSession s = new ZulrahSession(timer);

	private String calls(long from, long to)
	{
		StringBuilder out = new StringBuilder();
		for (long t = from; t <= to; t += 50)
		{
			String w = timer.poll(t);
			if (w != null)
			{
				out.append(t - from).append(':').append(w).append(' ');
			}
		}
		return out.toString().trim();
	}

	/** Opens the guide and gets to rotation 4, phase 2, whose dive was pressed at {@code t}. */
	private void toBlue(long t)
	{
		assertEquals(List.of("green"), s.next(t - 9_000));
		assertEquals(List.of(), s.next(t));
		assertEquals("Pick color", s.status(t));
		assertEquals(List.of("blue", "praymage"), s.choose(2, t + 2_000));
	}

	@Test
	public void learnsThenCountsDown()
	{
		toBlue(100_000);
		assertEquals("Learning", s.status(103_000));
		assertEquals("", calls(102_000, 120_000));
		assertEquals(List.of("green", "move", "prayrange"), s.next(121_000));
		assertEquals("21000", saved.get("4_2"));
		assertEquals("the opening is never timed", 1, saved.size());
		s.close();

		toBlue(500_000);
		assertEquals("Dive 11.0", s.status(510_000));
		// Measured from the dive press, not from the later color pick.
		assertEquals("18000:3 19000:2 20000:1 21000:dive", calls(500_000, 530_000));
	}

	@Test
	public void pickWithoutDivePressIsNotTimed()
	{
		s.next(0);
		assertEquals(List.of("red"), s.choose(3, 10_000));
		assertEquals("", s.status(12_000));
		s.next(24_000);
		assertEquals(0, saved.size());
	}

	@Test
	public void strayPressesDontSpoilTheTiming()
	{
		timer.load("4_2", "21000,21100,20900");
		toBlue(100_000);
		s.next(103_000);
		assertEquals("too short to be a phase", null, saved.get("4_2"));
		s.close();
		toBlue(200_000);
		s.next(235_000);
		assertEquals("21000,21100,20900,35000", saved.get("4_2"));
		s.close();
		toBlue(300_000);
		assertEquals("Dive 11.0", s.status(310_000));
	}

	@Test
	public void backAndCloseStopTheCountdown()
	{
		timer.load("4_2", "21000");
		toBlue(100_000);
		assertEquals(List.of("green"), s.back());
		assertEquals("nothing left to undo", List.of(), s.back());
		assertEquals("", calls(102_000, 130_000));
		s.close();
		toBlue(200_000);
		s.close();
		assertEquals("", calls(202_000, 230_000));
	}

	@Test
	public void savedLengthsReloadAndBadOnesAreIgnored()
	{
		timer.load("4_2", "junk");
		toBlue(100_000);
		assertEquals("Learning", s.status(103_000));
	}

	@Test
	public void everyWordHasARecording()
	{
		for (String w : new String[]{"1", "2", "3", "dive", "green", "blue", "red",
			"move", "jad", "praymage", "prayrange", "mage", "range", "recoil"})
		{
			assertNotNull(w, Voice.class.getResource(w + ".wav"));
		}
	}

	@Test
	public void announcesTheJadPhase()
	{
		toBlue(100_000);
		List<String> words = List.of();
		for (int i = 0; i < 9; i++)
		{
			words = s.next(130_000 + i * 20_000);
		}
		assertEquals(List.of("green", "jad", "praymage"), words);
	}

	/** Every call must be the prayer for the attack that follows it. */
	@Test
	public void jadTimerCallsEverySwap()
	{
		JadTimer j = new JadTimer();
		assertEquals(null, j.current());
		j.start(true, 10, 1_000);
		StringBuilder out = new StringBuilder();
		for (long t = 1_000; t < 40_000; t += 50)
		{
			String w = j.poll(t);
			if (w != null)
			{
				out.append(t - 1_000).append(':').append(w).append(' ');
			}
		}
		assertEquals("0:mage 1800:range 3600:mage 5400:range 7200:mage 9000:range 10800:mage 12600:range 14400:mage",
			out.toString().trim());
		assertEquals("stops by itself", null, j.current());

		j.start(false, 8, 50_000);
		assertEquals("range", j.poll(50_000));
		assertEquals("Range", j.current());
		j.stop();
		assertEquals(null, j.poll(60_000));
	}

	private String prompt(ZulrahSession session, long now)
	{
		ZulrahSession.Prompt p = session.prompt(now, "NEXT", "JAD", List.of("P1", "P2", "P3"));
		return p == null ? null : p.urgency + ": " + p.text;
	}

	@Test
	public void promptsCountYouIn()
	{
		assertEquals("closed", null, prompt(s, 0));
		s.next(91_000);
		assertEquals("WAIT: Press NEXT when she dives", prompt(s, 92_000));
		s.next(100_000);
		assertEquals("NOW: Which one is she? P1 Green left, P2 Blue left, P3 Red middle", prompt(s, 100_500));
		timer.load("4_2", "21000");
		s.choose(2, 102_000);
		assertEquals("nothing to press yet", null, prompt(s, 110_000));
		assertEquals("READY: Get ready: NEXT in 3", prompt(s, 118_000));
		assertEquals("READY: Get ready: NEXT in 1", prompt(s, 120_900));
		assertEquals("NOW: Press NEXT now", prompt(s, 121_000));
		assertEquals("stays until pressed", "NOW: Press NEXT now", prompt(s, 124_000));
		s.next(121_200);
		assertEquals("WAIT: Press NEXT when she dives", prompt(s, 125_000));
	}

	@Test
	public void keysThatCantWorkAreExplained()
	{
		Keybind z = new Keybind(java.awt.event.KeyEvent.VK_Z, java.awt.event.InputEvent.CTRL_DOWN_MASK);
		Keybind f6 = new Keybind(java.awt.event.KeyEvent.VK_F6, 0);
		Keybind word = new Keybind(java.awt.event.KeyEvent.VK_BACK_SPACE, java.awt.event.InputEvent.CTRL_DOWN_MASK);
		assertEquals(null, ZulrahKeys.clash(Map.of("Next", z, "Back", f6), word));
		assertEquals("unset keys don't clash", null,
			ZulrahKeys.clash(Map.of("Next", Keybind.NOT_SET, "Back", Keybind.NOT_SET), Keybind.NOT_SET));
		assertEquals(true, ZulrahKeys.clash(Map.of("Next", f6, "Back", f6), null).startsWith("F6 is set for both"));
		assertEquals(true, ZulrahKeys.clash(Map.of("Close", word), word).contains("won't work for \"Close\""));
	}

	@Test
	public void newPlayersAreToldHowToMark()
	{
		ZulrahSession.Prompt now = new ZulrahSession.Prompt("Press NEXT now", ZulrahSession.Urgency.NOW);
		assertEquals("never hides a key that's due", now,
			ZulrahSession.withMarkHint(now, ZulrahGuide.Stand.TOP, "MARK"));
		assertEquals("marked already", null, ZulrahSession.withMarkHint(null, null, "MARK"));
		assertEquals("No tile yet for \"Left tip\": point at it and press MARK",
			ZulrahSession.withMarkHint(null, ZulrahGuide.Stand.LEFT_TIP, "MARK").text);
	}

	@Test
	public void learnsHerFirstJadAttack()
	{
		Map<String, String> first = new HashMap<>();
		ZulrahSession t = new ZulrahSession(timer, new DiveTimer(first::put, TickClock.TICK_MS));
		for (int lap = 0; lap < 2; lap++)
		{
			long at = 1_000_000 * (lap + 1);
			t.next(at);
			t.next(at + 9_000);
			t.choose(2, at + 10_000);
			for (int i = 1; i <= 9; i++)
			{
				t.next(at + 9_000 + i * 20_000);
			}
			long jad = at + 9_000 + 9 * 20_000;
			assertEquals(true, t.getGuide().current().isJad());
			assertEquals(lap == 0 ? "WAIT: Press JAD on her first attack" : "READY: Get ready: JAD in 2, on her first attack",
				prompt(t, jad + 1_600));
			if (lap == 1)
			{
				assertEquals("NOW: Press JAD now, on her first attack", prompt(t, jad + 3_600));
			}
			t.jad(jad + 3_600);
			assertEquals("3600", first.get("4_11").split(",")[lap]);
			assertEquals("pressed", "WAIT: Press NEXT when she dives", prompt(t, jad + 4_000));
			t.close();
		}
	}

	/** Real ticks run long, and presses are never exact; the timing must come out whole anyway. */
	@Test
	public void theClockCountsTicksNotMilliseconds()
	{
		TickClock c = new TickClock();
		long real = 0;
		long last = 0;
		for (int i = 1; i <= 48; i++)
		{
			real += i % 5 == 0 ? 650 : 595;
			c.tick(real);
			for (int in = 0; in < 700; in += 50)
			{
				long now = c.now(real + in);
				assertEquals("never goes back", true, now >= last);
				last = in < 550 ? now : last;
			}
		}
		assertEquals(48 * 600, c.press(real));
		assertEquals("a normal reaction", 48 * 600, c.press(real + 350));
		assertEquals("a little early", 49 * 600, c.press(real + 550));
	}

	@Test
	public void switchingProfileForgetsOldLengths()
	{
		timer.load("4_2", "21000");
		timer.clear();
		toBlue(100_000);
		assertEquals("Learning", s.status(103_000));
	}
}
