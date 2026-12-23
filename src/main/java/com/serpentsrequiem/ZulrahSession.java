package com.serpentsrequiem;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Turns key presses into guide pages and dive timing. Each method returns the words
 * to say, in order. Pure logic, driven only by the player's keys.
 */
class ZulrahSession
{
	private static final long NONE = -1;
	private static final long READY_MS = 3_000;

	private final ZulrahGuide guide = new ZulrahGuide();
	private final DiveTimer timer;
	/** How long after the dive her first attack of the Jad phase was pressed. */
	private final DiveTimer firstAttack;
	private boolean jadPressed;
	/** When the dive was pressed while her next color is still to be picked. */
	private long diveMarked = NONE;

	enum Urgency
	{
		WAIT, READY, NOW
	}

	/** Which key comes next. */
	static class Prompt
	{
		final String text;
		final Urgency urgency;

		Prompt(String text, Urgency urgency)
		{
			this.text = text;
			this.urgency = urgency;
		}
	}

	ZulrahSession(DiveTimer timer)
	{
		this(timer, new DiveTimer((phase, lengths) -> { }));
	}

	ZulrahSession(DiveTimer timer, DiveTimer firstAttack)
	{
		this.timer = timer;
		this.firstAttack = firstAttack;
	}

	/** Starts timing the phase the guide is on. Its dive was pressed at {@code at}. */
	private void startPhase(long at, long now)
	{
		timer.start(guide.timingKey(), at, now);
		firstAttack.cancel();
		if (guide.current().isJad())
		{
			firstAttack.start(guide.timingKey(), at, now);
		}
		jadPressed = false;
	}

	private void stopTiming()
	{
		timer.cancel();
		firstAttack.cancel();
		jadPressed = false;
	}

	/** The Jad key was pressed, on her first attack of the phase. */
	synchronized void jad(long now)
	{
		firstAttack.finish(now);
		jadPressed = true;
	}

	/**
	 * What to press next, and how soon. Exact once a phase has been learned from earlier presses.
	 *
	 * @param jadKey null when the Jad timer is off
	 */
	synchronized Prompt prompt(long now, String nextKey, String jadKey, List<String> pickKeys)
	{
		if (!guide.isOpen())
		{
			return null;
		}
		if (diveMarked != NONE)
		{
			List<ZulrahGuide.Phase> options = guide.choices();
			StringBuilder text = new StringBuilder("Which one is she?");
			for (int i = 0; i < options.size(); i++)
			{
				text.append(i == 0 ? " " : ", ").append(pickKeys.get(i)).append(' ').append(options.get(i).title().replace(",", ""));
			}
			return new Prompt(text.toString(), Urgency.NOW);
		}
		Prompt dive = countIn(timer.msLeft(now), nextKey, "");
		if (dive != null)
		{
			return dive;
		}
		if (jadKey != null && !jadPressed && guide.current().isJad())
		{
			Prompt jad = countIn(firstAttack.msLeft(now), jadKey, ", on her first attack");
			return jad != null ? jad : new Prompt("Press " + jadKey + " on her first attack", Urgency.WAIT);
		}
		return timer.msLeft(now) < 0 ? new Prompt("Press " + nextKey + " when she dives", Urgency.WAIT) : null;
	}

	/** Tells a new player how to get a tile, but never in the way of a key that's due. */
	static Prompt withMarkHint(Prompt prompt, ZulrahGuide.Stand unmarked, String markKey)
	{
		if (unmarked == null || prompt != null && prompt.urgency != Urgency.WAIT)
		{
			return prompt;
		}
		String hint = "No tile yet for \"" + unmarked.label + "\": point at it and press " + markKey;
		return new Prompt(prompt == null ? hint : prompt.text + ".  " + hint, Urgency.WAIT);
	}

	private static Prompt countIn(long left, String key, String when)
	{
		if (left < 0 || left > READY_MS)
		{
			return null;
		}
		return left == 0
			? new Prompt("Press " + key + " now" + when, Urgency.NOW)
			: new Prompt("Get ready: " + key + " in " + (left + 999) / 1000 + when, Urgency.READY);
	}

	/** Pressed as she dives, or to open the guide. */
	synchronized List<String> next(long now)
	{
		if (!guide.isOpen())
		{
			// The guide can be opened at any point in the first phase, so it can't be timed.
			stopTiming();
			guide.next();
			return words(null);
		}
		if (guide.choices().size() > 1)
		{
			if (diveMarked == NONE)
			{
				timer.finish(now);
			}
			// A second press corrects an early one.
			diveMarked = now;
			return List.of();
		}
		timer.finish(now);
		ZulrahGuide.Stand from = guide.current().stand;
		guide.next();
		startPhase(now, now);
		return words(from);
	}

	synchronized List<String> choose(int number, long now)
	{
		int options = guide.choices().size();
		if (options < 2 || number < 1 || number > options)
		{
			return List.of();
		}
		ZulrahGuide.Stand from = guide.current().stand;
		guide.choose(number);
		if (diveMarked == NONE)
		{
			stopTiming();
		}
		else
		{
			startPhase(diveMarked, now);
		}
		diveMarked = NONE;
		return words(from);
	}

	synchronized List<String> back()
	{
		if (!guide.isOpen())
		{
			return List.of();
		}
		stopTiming();
		diveMarked = NONE;
		ZulrahGuide.Stand from = guide.current().stand;
		return guide.back() ? words(from) : List.of();
	}

	synchronized void close()
	{
		stopTiming();
		diveMarked = NONE;
		guide.close();
	}

	synchronized String status(long now)
	{
		if (diveMarked != NONE)
		{
			return "Pick color";
		}
		long left = timer.msLeft(now);
		return left >= 0 ? String.format(Locale.ROOT, "Dive %.1f", left / 1000.0) : timer.isLearning() ? "Learning" : "";
	}

	ZulrahGuide getGuide()
	{
		return guide;
	}

	/** Her color, whether to move from {@code from}, then the prayer. */
	private List<String> words(ZulrahGuide.Stand from)
	{
		ZulrahGuide.Phase p = guide.current();
		List<String> out = new ArrayList<>();
		out.add(p.form.name().toLowerCase(Locale.ROOT));
		if (from != null && from != p.stand)
		{
			out.add("move");
		}
		if (p.isJad())
		{
			out.add("jad");
		}
		if (p.pray != null)
		{
			out.add(p.startsWithRange() ? "prayrange" : "praymage");
		}
		return out;
	}
}
