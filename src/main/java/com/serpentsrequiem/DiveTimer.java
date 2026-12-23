package com.serpentsrequiem;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

/**
 * Counts down to the next dive using phase lengths learned from the player's own key
 * presses. Phases last the same time every kill, so one pass through is enough. No
 * RuneLite types: nothing from the game may be fed in here.
 */
class DiveTimer
{
	private static final int KEEP = 5;
	/** Anything outside this is a missed or stray press, not a phase. */
	private static final long MIN_MS = 5_000;
	private final long minMs;
	private static final long MAX_MS = 40_000;

	private final Map<String, List<Long>> lengths = new HashMap<>();
	private final BiConsumer<String, String> save;

	private String key;
	private long startedAt;
	private long diveAt;
	private int nextCount = -1;

	DiveTimer(BiConsumer<String, String> save)
	{
		this(save, MIN_MS);
	}

	DiveTimer(BiConsumer<String, String> save, long minMs)
	{
		this.save = save;
		this.minMs = minMs;
	}

	/** Forget everything, before loading another profile. */
	synchronized void clear()
	{
		cancel();
		lengths.clear();
	}

	synchronized void load(String phase, String saved)
	{
		if (saved != null && saved.matches("\\d{3,5}(,\\d{3,5})*"))
		{
			List<Long> values = new ArrayList<>();
			for (String v : saved.split(","))
			{
				values.add(Long.parseLong(v));
			}
			lengths.put(phase, values);
		}
	}

	/** A phase began: the previous dive was pressed at {@code at}. */
	synchronized void start(String phase, long at, long now)
	{
		key = phase;
		startedAt = at;
		Long length = length(phase);
		nextCount = -1;
		if (length != null && at + length > now)
		{
			diveAt = at + length;
			nextCount = (int) Math.min(3, (diveAt - now) / 1000);
		}
	}

	/** She dived: learn how long the phase lasted. */
	synchronized void finish(long now)
	{
		if (key != null && now - startedAt >= minMs && now - startedAt <= MAX_MS)
		{
			List<Long> values = lengths.computeIfAbsent(key, k -> new ArrayList<>());
			values.add(now - startedAt);
			if (values.size() > KEEP)
			{
				values.remove(0);
			}
			StringBuilder out = new StringBuilder();
			for (long v : values)
			{
				out.append(out.length() == 0 ? "" : ",").append(v);
			}
			save.accept(key, out.toString());
		}
		cancel();
	}

	/** Stop without learning, when the start or end of the phase isn't known. */
	synchronized void cancel()
	{
		key = null;
		nextCount = -1;
	}

	/** The word to say now, or null. Call often. */
	synchronized String poll(long now)
	{
		if (nextCount < 0 || now < diveAt - nextCount * 1000L)
		{
			return null;
		}
		String word = nextCount == 0 ? "dive" : String.valueOf(nextCount);
		nextCount--;
		return word;
	}

	/** Milliseconds to the dive, or -1 when this phase hasn't been learned. */
	synchronized long msLeft(long now)
	{
		return key == null || length(key) == null ? -1 : Math.max(0, startedAt + length(key) - now);
	}

	synchronized boolean isLearning()
	{
		return key != null && length(key) == null;
	}

	/** Median, so one sloppy press doesn't throw the countdown off. */
	private Long length(String phase)
	{
		List<Long> values = lengths.get(phase);
		if (values == null)
		{
			return null;
		}
		List<Long> sorted = new ArrayList<>(values);
		Collections.sort(sorted);
		return sorted.get((sorted.size() - 1) / 2);
	}
}
