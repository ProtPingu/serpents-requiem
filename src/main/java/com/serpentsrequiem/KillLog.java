package com.serpentsrequiem;

/** Kill times for this session and the best ever. Looks back at finished kills only. */
class KillLog
{
	private static final long NONE = -1;

	private long best;
	private long sessionStart = NONE;
	private long fightStart = NONE;
	private long total;
	private int kills;

	/** Best kill in milliseconds, or 0 when there is none. */
	void setBest(long best)
	{
		this.best = best;
	}

	long getBest()
	{
		return best;
	}

	/** Zulrah is up. Only the first call of a fight counts, because she resurfaces many times. */
	void fighting(long now)
	{
		if (fightStart == NONE)
		{
			fightStart = now;
			if (sessionStart == NONE)
			{
				sessionStart = now;
			}
		}
	}

	/** The player left or died. */
	void abandon()
	{
		fightStart = NONE;
	}

	/** The line to show for this kill, or null if the start wasn't seen. */
	String killed(long now)
	{
		if (fightStart == NONE)
		{
			return null;
		}
		long time = now - fightStart;
		fightStart = NONE;
		kills++;
		total += time;
		boolean record = best == 0 || time < best;
		String line = "Zulrah kill " + kills + ": " + clock(time)
			+ (record ? " (new best)" : " (best " + clock(best) + ")")
			+ ", average " + clock(total / kills);
		if (kills > 1)
		{
			line += ", " + Math.round(kills * 3_600_000.0 / (now - sessionStart)) + " kills an hour";
		}
		if (record)
		{
			best = time;
		}
		return line;
	}

	static String clock(long ms)
	{
		long s = ms / 1000;
		return String.format(java.util.Locale.ROOT, "%d:%02d", s / 60, s % 60);
	}
}
