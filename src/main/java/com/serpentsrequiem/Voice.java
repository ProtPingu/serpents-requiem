package com.serpentsrequiem;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.client.audio.AudioPlayer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Singleton
class Voice
{
	private static final Logger log = LoggerFactory.getLogger(Voice.class);

	private final SerpentsRequiemConfig config;
	private final AudioPlayer audioPlayer;
	private final TickClock clock;
	/** The clips say their word in the first third of a second and then trail off in silence. */
	private static final int WORD_MS = 500;
	/** Timed words start this early: the clips open with 0.1 s of silence, and sound takes a moment to start. */
	private static final int LEAD_MS = 150;

	private final List<Future<?>> queued = new ArrayList<>();
	private ScheduledExecutorService executor;

	@Inject
	Voice(SerpentsRequiemConfig config, AudioPlayer audioPlayer, TickClock clock)
	{
		this.config = config;
		this.audioPlayer = audioPlayer;
		this.clock = clock;
	}

	void startUp(DiveTimer timer, JadTimer jad)
	{
		executor = Executors.newSingleThreadScheduledExecutor();
		executor.scheduleAtFixedRate(() ->
		{
			long now = clock.now() + LEAD_MS;
			String prayer = jad.poll(now);
			if (prayer != null)
			{
				play(prayer);
			}
			String word = timer.poll(now);
			// Prayer swaps matter more than the countdown numbers.
			if (word != null && config.sayDive() && (jad.current() == null || word.equals("dive")))
			{
				play(word);
			}
		}, 0, 50, TimeUnit.MILLISECONDS);
	}

	void shutDown()
	{
		executor.shutdownNow();
	}

	/** Say these one after another, dropping whatever was still waiting from the last press. */
	synchronized void say(List<String> words, long delayMs)
	{
		silence();
		for (String word : words)
		{
			if (wanted(word))
			{
				queued.add(executor.schedule(() -> play(word), delayMs, TimeUnit.MILLISECONDS));
				delayMs += WORD_MS;
			}
		}
	}

	/** Say this now, without dropping what's still waiting. */
	void cue(String word)
	{
		executor.execute(() -> play(word));
	}

	synchronized void silence()
	{
		queued.forEach(f -> f.cancel(false));
		queued.clear();
	}

	private boolean wanted(String word)
	{
		switch (word)
		{
			case "move":
				return config.sayMove();
			case "jad":
			case "praymage":
			case "prayrange":
				return config.sayPrayer() && config.prayers();
			default:
				return config.sayColors();
		}
	}

	private void play(String clip)
	{
		if (config.volume() == 0)
		{
			return;
		}
		log.debug("Saying {}", clip);
		try
		{
			audioPlayer.play(Voice.class, clip + ".wav", (float) (20 * Math.log10(config.volume() / 100.0)));
		}
		catch (Exception e)
		{
			// A thrown exception would silently cancel the scheduled task.
			log.warn("Couldn't play {}", clip, e);
		}
	}
}
