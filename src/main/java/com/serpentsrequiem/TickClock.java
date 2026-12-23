package com.serpentsrequiem;

import javax.inject.Singleton;

/**
 * Time measured in game ticks. A tick is meant to take 600 ms but really takes a little
 * longer, and more when the server lags. Counting ticks keeps the callouts in step anyway.
 * It only knows that a tick passed, nothing about what happened in it.
 */
@Singleton
class TickClock
{
	static final long TICK_MS = 600;
	/** Presses this much before a tick are meant for it; later ones are a reaction to the last. */
	private static final long EARLY_MS = 100;

	private long ticks;
	private long tickedAt;

	synchronized void tick(long millis)
	{
		ticks++;
		tickedAt = millis;
	}

	/** Where we are now, in milliseconds of 600 to a tick. Never goes back. */
	synchronized long now(long millis)
	{
		return ticks * TICK_MS + Math.max(0, Math.min(millis - tickedAt, TICK_MS - 1));
	}

	/** The tick a key press was about. Everything she does happens on one. */
	long press(long millis)
	{
		return (now(millis) + EARLY_MS) / TICK_MS * TICK_MS;
	}

	long now()
	{
		return now(System.currentTimeMillis());
	}

	long press()
	{
		return press(System.currentTimeMillis());
	}
}
