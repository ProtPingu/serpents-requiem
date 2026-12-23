package com.serpentsrequiem;

/**
 * A metronome for the phase where she alternates ranged and magic. The player starts it on
 * her first attack and it keeps time from there. No RuneLite types: nothing from the game
 * may be fed in here.
 */
class JadTimer
{
	/** Zulrah attacks every 3 ticks, in {@link TickClock} time. */
	static final long ATTACK_MS = 1_800;

	private boolean rangeNext;
	private int callsLeft;
	private long callAt;
	private long endsAt;
	private String current;

	/** Her first attack just came out, so the first call is the prayer for the second. */
	synchronized void start(boolean rangeFirst, int attacks, long now)
	{
		rangeNext = !rangeFirst;
		callsLeft = attacks - 1;
		callAt = now;
		endsAt = now + callsLeft * ATTACK_MS;
		current = rangeFirst ? "Range" : "Mage";
	}

	synchronized void stop()
	{
		callsLeft = 0;
		current = null;
	}

	/** The prayer to say now, or null. Call often. */
	synchronized String poll(long now)
	{
		if (callsLeft > 0 && now >= callAt)
		{
			current = rangeNext ? "Range" : "Mage";
			rangeNext = !rangeNext;
			callsLeft--;
			callAt += ATTACK_MS;
			return current.toLowerCase(java.util.Locale.ROOT);
		}
		if (current != null && now >= endsAt)
		{
			stop();
		}
		return null;
	}

	/** The prayer to have on right now, or null when it isn't running. */
	synchronized String current()
	{
		return current;
	}
}
