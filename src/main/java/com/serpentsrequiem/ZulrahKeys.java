package com.serpentsrequiem;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.config.Keybind;
import net.runelite.client.input.KeyManager;
import net.runelite.client.util.HotkeyListener;

/** Hotkeys that page through the {@link ZulrahGuide}. */
@Singleton
class ZulrahKeys
{
	/** Lengths in {@link TickClock} time. The older "length_" ones were in real time, so they can't be used. */
	private static final String LENGTH = "phase_";
	private static final String FIRST_ATTACK = "jadstart_";
	/** Leaves room for the word "dive" when it lands on the same moment. */
	private static final int AFTER_DIVE_MS = 400;

	private final KeyManager keyManager;
	private final ConfigManager configManager;
	private final Voice voice;
	private final SerpentsRequiemConfig config;
	private final TickClock clock;
	private final DiveTimer timer;
	private final DiveTimer firstAttack;
	private final JadTimer jad = new JadTimer();
	private final ZulrahSession session;
	private final ZulrahGuide guide;
	private final ZulrahTiles tiles;
	private final HotkeyListener[] hotkeys;

	@Inject
	ZulrahKeys(SerpentsRequiemConfig config, KeyManager keyManager, ZulrahTiles tiles, Voice voice, ConfigManager configManager, TickClock clock)
	{
		this.config = config;
		this.voice = voice;
		this.configManager = configManager;
		this.clock = clock;
		timer = new DiveTimer((phase, lengths) ->
			configManager.setConfiguration(SerpentsRequiemConfig.GROUP, LENGTH + phase, lengths));
		firstAttack = new DiveTimer((phase, lengths) ->
			configManager.setConfiguration(SerpentsRequiemConfig.GROUP, FIRST_ATTACK + phase, lengths), TickClock.TICK_MS);
		session = new ZulrahSession(timer, firstAttack);
		guide = session.getGuide();
		this.keyManager = keyManager;
		this.tiles = tiles;
		hotkeys = new HotkeyListener[]{
			hotkey(config::next, () -> inSetup(tiles::skip, this::next)),
			hotkey(config::back, () -> inSetup(tiles::previous, this::back)),
			hotkey(config::close, () -> inSetup(tiles::stopSetup, this::close)),
			hotkey(config::mark, this::mark),
			hotkey(config::copyTiles, tiles::copyCode),
			hotkey(config::pasteTiles, tiles::pasteCode),
			hotkey(config::jad, this::startJad),
			hotkey(config::pick1, () -> choose(1)),
			hotkey(config::pick2, () -> choose(2)),
			hotkey(config::pick3, () -> choose(3)),
		};
	}

	/** Next, back and close act on the setup while it is running. */
	private void inSetup(Runnable setup, Runnable otherwise)
	{
		(tiles.isSettingUp() ? setup : otherwise).run();
	}

	/**
	 * Closed: start the setup. In setup: save this spot. Guide open: re-mark the current spot,
	 * or in the melee phase the tail dodge, once the spot itself is marked.
	 */
	private void mark()
	{
		if (tiles.isSettingUp())
		{
			tiles.markWanted();
			return;
		}
		synchronized (guide)
		{
			if (guide.isOpen())
			{
				tiles.mark(toMark(guide.current()));
				return;
			}
		}
		tiles.startSetup();
	}

	/** The spot the mark key saves on this page. */
	private ZulrahGuide.Stand toMark(ZulrahGuide.Phase now)
	{
		return now.dodge() != null && tiles.get(now.stand) != null ? now.dodge() : now.stand;
	}

	void startUp()
	{
		load();
		voice.startUp(timer, jad);
		for (HotkeyListener h : hotkeys)
		{
			keyManager.registerKeyListener(h);
		}
	}

	/** Read this profile's tiles and phase lengths. */
	void load()
	{
		tiles.load();
		timer.clear();
		firstAttack.clear();
		for (String phase : ZulrahGuide.timingKeys())
		{
			timer.load(phase, configManager.getConfiguration(SerpentsRequiemConfig.GROUP, LENGTH + phase));
			firstAttack.load(phase, configManager.getConfiguration(SerpentsRequiemConfig.GROUP, FIRST_ATTACK + phase));
		}
	}

	void shutDown()
	{
		for (HotkeyListener h : hotkeys)
		{
			keyManager.unregisterKeyListener(h);
		}
		close();
		tiles.stopSetup();
		voice.shutDown();
	}

	private void next()
	{
		boolean opening = !guide.isOpen();
		jad.stop();
		voice.say(session.next(clock.press()), opening ? 0 : AFTER_DIVE_MS);
	}

	private void choose(int number)
	{
		List<String> words = session.choose(number, clock.now());
		if (!words.isEmpty())
		{
			jad.stop();
			voice.say(words, 0);
		}
	}

	private void back()
	{
		List<String> words = session.back();
		if (!words.isEmpty())
		{
			jad.stop();
			voice.say(words, 0);
		}
	}

	/** On arrival at the shrine. Leaves an open guide or a running setup alone. */
	void openIfClosed()
	{
		if (!guide.isOpen() && !tiles.isSettingUp())
		{
			next();
		}
	}

	void close()
	{
		jad.stop();
		session.close();
		voice.silence();
	}

	/** Pressed on her first attack of the Jad phase. Ignored in every other phase. */
	private void startJad()
	{
		synchronized (guide)
		{
			if (config.jadTimer() && config.prayers() && guide.isOpen() && guide.current().isJad())
			{
				voice.silence();
				long now = clock.press();
				session.jad(now);
				jad.start(guide.current().startsWithRange(), guide.current().attacks, now);
			}
		}
	}

	/** The prayer the running Jad timer wants on, or null. */
	String jadPrayer()
	{
		return jad.current();
	}

	String status()
	{
		return session.status(clock.now());
	}

	/** What to press next, or null. */
	ZulrahSession.Prompt prompt()
	{
		ZulrahGuide.Stand unmarked = null;
		synchronized (guide)
		{
			if (guide.isOpen() && config.showTiles() && name(config.mark()) != null)
			{
				ZulrahGuide.Stand spot = toMark(guide.current());
				unmarked = tiles.get(spot) == null ? spot : null;
			}
		}
		return ZulrahSession.withMarkHint(sessionPrompt(), unmarked, config.mark().toString());
	}

	/**
	 * Why a key the player just chose won't work, or null. A key does one thing only, and
	 * RuneLite's Chat Commands plugin keeps the ones it uses to itself.
	 */
	String clash()
	{
		Map<String, Keybind> ours = new LinkedHashMap<>();
		ours.put("Open / next phase", config.next());
		ours.put("Back", config.back());
		ours.put("Close", config.close());
		ours.put("She turned green", config.pick1());
		ours.put("She turned blue", config.pick2());
		ours.put("She turned red", config.pick3());
		ours.put("Mark tile", config.mark());
		ours.put("Start Jad timer", config.jad());
		ours.put("Copy tiles", config.copyTiles());
		ours.put("Paste tiles", config.pasteTiles());
		return clash(ours, configManager.getConfiguration("chatcommands", "clearSingleWord", Keybind.class));
	}

	static String clash(Map<String, Keybind> ours, Keybind chat)
	{
		Map<Keybind, String> seen = new HashMap<>();
		for (Map.Entry<String, Keybind> e : ours.entrySet())
		{
			Keybind key = e.getValue();
			if (key == null || key.equals(Keybind.NOT_SET))
			{
				continue;
			}
			if (key.equals(chat))
			{
				return key + " won't work for \"" + e.getKey() + "\": RuneLite's Chat Commands plugin uses it to delete a word. Pick another key.";
			}
			String other = seen.put(key, e.getKey());
			if (other != null)
			{
				return key + " is set for both \"" + other + "\" and \"" + e.getKey() + "\". Give one of them another key.";
			}
		}
		return null;
	}

	private static String name(Keybind key)
	{
		return key.equals(Keybind.NOT_SET) ? null : key.toString();
	}

	private ZulrahSession.Prompt sessionPrompt()
	{
		if (name(config.next()) == null)
		{
			return null;
		}
		return session.prompt(clock.now(), config.next().toString(),
			config.jadTimer() && config.prayers() ? name(config.jad()) : null,
			List.of(config.pick1().toString(), config.pick2().toString(), config.pick3().toString()));
	}

	ZulrahGuide getGuide()
	{
		return guide;
	}

	private static HotkeyListener hotkey(Supplier<Keybind> key, Runnable action)
	{
		return new HotkeyListener(key)
		{
			@Override
			public void hotkeyPressed()
			{
				action.run();
			}
		};
	}
}
