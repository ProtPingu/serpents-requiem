package com.serpentsrequiem;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A flip-book of Zulrah's four rotations that the player pages through by hand.
 * It must never be fed anything from the game: Jagex bans
 * automatic phase prediction and stand-here markers, and allows manual helpers and
 * tiles the player marked themselves (see {@link ZulrahTiles}).
 *
 * Directions match the usual guides, with the camera facing south: left is east.
 * Rotations are from the OSRS Wiki; standing spots follow the Plugin Hub's Zulrah Helper.
 */
class ZulrahGuide
{
	enum Form
	{
		GREEN("Green"), RED("Red"), BLUE("Blue");

		final String label;

		Form(String label)
		{
			this.label = label;
		}
	}

	/** Where Zulrah surfaces, on an 80 x 60 map. */
	enum Spawn
	{
		MIDDLE("middle", 40, 34), SOUTH("top", 40, -8), EAST("left", -5, 32), WEST("right", 85, 32);

		final String label;
		final int x;
		final int y;

		Spawn(String label, int x, int y)
		{
			this.label = label;
			this.x = x;
			this.y = y;
		}
	}

	enum Stand
	{
		LEFT_TIP("Left tip", 17, 51),
		LEFT_PILLAR("Left pillar, lower side", 18, 25),
		TOP("Top, between pillars", 40, 9),
		RIGHT_PILLAR("Right pillar, lower side", 62, 25),
		RIGHT_PILLAR_OUTER("Right pillar, outer side", 66, 17),
		/** Where to step when the tail comes down on the spot of the same name. */
		LEFT_TIP_DODGE("Tail dodge, left tip", 11, 45),
		LEFT_PILLAR_DODGE("Tail dodge, left pillar", 21, 14),
		RIGHT_PILLAR_DODGE("Tail dodge, right pillar", 59, 14);

		final String label;
		final int x;
		final int y;

		Stand(String label, int x, int y)
		{
			this.label = label;
			this.x = x;
			this.y = y;
		}
	}

	static class Phase
	{
		final Form form;
		final Spawn spawn;
		final Stand stand;
		final String pray;
		final String note;
		final int attacks;
		final int venom;
		final int snakelings;

		Phase(Form form, Spawn spawn, Stand stand, String pray, String note, int attacks, int venom, int snakelings)
		{
			this.attacks = attacks;
			this.venom = venom;
			this.snakelings = snakelings;
			this.form = form;
			this.spawn = spawn;
			this.stand = stand;
			this.pray = pray;
			this.note = note;
		}

		Phase with(int attacks, int venom, int snakelings)
		{
			return new Phase(form, spawn, stand, pray, note, attacks, venom, snakelings);
		}

		boolean looksLike(Phase o)
		{
			return form == o.form && spawn == o.spawn;
		}

		/** Range and mage alternate on every attack. */
		boolean isJad()
		{
			return pray != null && pray.contains("swap");
		}

		boolean startsWithRange()
		{
			return pray != null && pray.startsWith("Range");
		}

		/** What hurts her in this form, from the wiki's defence stats. */
		String weakness()
		{
			return form == Form.BLUE ? "Ranged" : "Magic";
		}

		/** Where to step when the tail winds up, or null when she isn't in her melee form. */
		Stand dodge()
		{
			if (form != Form.RED)
			{
				return null;
			}
			switch (stand)
			{
				case LEFT_TIP:
					return Stand.LEFT_TIP_DODGE;
				case LEFT_PILLAR:
					return Stand.LEFT_PILLAR_DODGE;
				case RIGHT_PILLAR:
					return Stand.RIGHT_PILLAR_DODGE;
				default:
					return null;
			}
		}

		String prayer()
		{
			return pray == null ? "No prayer needed" : "Pray " + pray;
		}

		String title()
		{
			return form.label + ", " + spawn.label;
		}
	}

	private static final List<Form> KEY_ORDER = List.of(Form.GREEN, Form.BLUE, Form.RED);

	private static final String RANGE = "Range";
	private static final String MAGE = "Mage";
	private static final String JAD_RANGE = "Range first, then swap every hit";
	private static final String JAD_MAGE = "Mage first, then swap every hit";
	private static final String CLOUDS = "Venom clouds";
	private static final String SNAKES = "Snakelings";
	private static final String BOTH = "Clouds + snakelings";
	private static final String MELEE = "Step away when it winds up";

	private static final Phase OPENING = green(Spawn.MIDDLE, Stand.LEFT_TIP, null, "No attacks yet, clouds only").with(0, 4, 0);
	/** The same phase on later laps, when it does attack. */
	private static final Phase REOPENING = green(Spawn.MIDDLE, Stand.LEFT_TIP, RANGE, CLOUDS).with(5, 4, 0);

	private static final List<List<Phase>> ROTATIONS = List.of(
		List.of(
			OPENING,
			red(Stand.LEFT_TIP, MELEE).with(2, 0, 0),
			blue(Spawn.MIDDLE, Stand.LEFT_TIP, MAGE, null).with(4, 0, 0),
			green(Spawn.SOUTH, Stand.RIGHT_PILLAR, RANGE, BOTH).with(5, 2, 4),
			red(Stand.RIGHT_PILLAR, MELEE).with(2, 0, 0),
			blue(Spawn.WEST, Stand.TOP, MAGE, null).with(5, 0, 0),
			green(Spawn.SOUTH, Stand.LEFT_PILLAR, null, BOTH).with(0, 3, 4),
			blue(Spawn.SOUTH, Stand.LEFT_PILLAR, MAGE, BOTH).with(5, 2, 3),
			green(Spawn.WEST, Stand.RIGHT_PILLAR, JAD_RANGE, CLOUDS).with(10, 4, 0),
			red(Stand.LEFT_TIP, MELEE).with(2, 0, 0)),
		List.of(
			OPENING,
			red(Stand.LEFT_TIP, MELEE).with(2, 0, 0),
			blue(Spawn.MIDDLE, Stand.LEFT_TIP, MAGE, null).with(4, 0, 0),
			green(Spawn.WEST, Stand.RIGHT_PILLAR, null, BOTH).with(0, 3, 4),
			blue(Spawn.SOUTH, Stand.RIGHT_PILLAR, MAGE, BOTH).with(5, 2, 4),
			red(Stand.RIGHT_PILLAR, MELEE).with(2, 0, 0),
			green(Spawn.EAST, Stand.TOP, RANGE, null).with(5, 0, 0),
			blue(Spawn.SOUTH, Stand.RIGHT_PILLAR, MAGE, BOTH).with(5, 2, 3),
			green(Spawn.WEST, Stand.RIGHT_PILLAR, JAD_RANGE, CLOUDS).with(10, 4, 0),
			red(Stand.LEFT_TIP, MELEE).with(2, 0, 0)),
		List.of(
			OPENING,
			green(Spawn.EAST, Stand.LEFT_TIP, RANGE, SNAKES).with(5, 0, 3),
			red(Stand.LEFT_PILLAR, "Clouds + snakelings, then melee").with(2, 3, 3),
			blue(Spawn.WEST, Stand.TOP, MAGE, null).with(5, 0, 0),
			green(Spawn.SOUTH, Stand.TOP, RANGE, null).with(5, 0, 0),
			blue(Spawn.EAST, Stand.TOP, MAGE, null).with(5, 0, 0),
			green(Spawn.MIDDLE, Stand.RIGHT_PILLAR, null, BOTH).with(0, 3, 3),
			green(Spawn.WEST, Stand.RIGHT_PILLAR, RANGE, null).with(5, 0, 0),
			blue(Spawn.MIDDLE, Stand.LEFT_PILLAR, MAGE, BOTH).with(5, 2, 3),
			green(Spawn.EAST, Stand.LEFT_PILLAR, JAD_MAGE, null).with(10, 0, 0),
			blue(Spawn.MIDDLE, Stand.LEFT_TIP, null, SNAKES).with(0, 0, 4)),
		List.of(
			OPENING,
			blue(Spawn.EAST, Stand.LEFT_TIP, MAGE, SNAKES).with(6, 0, 4),
			green(Spawn.SOUTH, Stand.RIGHT_PILLAR, RANGE, CLOUDS).with(4, 2, 0),
			blue(Spawn.WEST, Stand.RIGHT_PILLAR, MAGE, SNAKES).with(4, 0, 4),
			red(Stand.LEFT_PILLAR, MELEE).with(2, 2, 0),
			green(Spawn.EAST, Stand.LEFT_PILLAR, RANGE, null).with(4, 0, 0),
			green(Spawn.SOUTH, Stand.LEFT_PILLAR, null, BOTH).with(0, 3, 6),
			blue(Spawn.WEST, Stand.RIGHT_PILLAR_OUTER, MAGE, SNAKES).with(5, 0, 4),
			green(Spawn.MIDDLE, Stand.LEFT_PILLAR, RANGE, null).with(5, 0, 0),
			blue(Spawn.MIDDLE, Stand.LEFT_PILLAR, MAGE, CLOUDS).with(4, 3, 0),
			green(Spawn.EAST, Stand.LEFT_PILLAR, JAD_MAGE, null).with(8, 0, 0),
			blue(Spawn.MIDDLE, Stand.LEFT_TIP, null, SNAKES).with(0, 0, 4)));

	/** Rotations that still fit what the player has picked; empty when closed. */
	private List<Integer> possible = new ArrayList<>();
	private int index;
	private boolean firstLap;
	/** Earlier pages, newest first. */
	private final Deque<Page> history = new ArrayDeque<>();

	private static class Page
	{
		final List<Integer> possible;
		final int index;
		final boolean firstLap;

		Page(List<Integer> possible, int index, boolean firstLap)
		{
			this.possible = possible;
			this.index = index;
			this.firstLap = firstLap;
		}
	}

	private static Phase green(Spawn spawn, Stand stand, String pray, String note)
	{
		return new Phase(Form.GREEN, spawn, stand, pray, note, 0, 0, 0);
	}

	private static Phase blue(Spawn spawn, Stand stand, String pray, String note)
	{
		return new Phase(Form.BLUE, spawn, stand, pray, note, 0, 0, 0);
	}

	private static Phase red(Stand stand, String note)
	{
		return new Phase(Form.RED, Spawn.MIDDLE, stand, null, note, 0, 0, 0);
	}

	static List<Phase> rotation(int number)
	{
		return ROTATIONS.get(number - 1);
	}

	synchronized boolean isOpen()
	{
		return !possible.isEmpty();
	}

	synchronized void close()
	{
		possible = new ArrayList<>();
		history.clear();
	}

	private void open(boolean first)
	{
		possible = new ArrayList<>(List.of(1, 2, 3, 4));
		index = 0;
		firstLap = first;
	}

	/** Open the guide or go to the next phase. Does nothing while a choice is needed. */
	synchronized void next()
	{
		if (!isOpen())
		{
			open(true);
			return;
		}
		if (choices().size() > 1)
		{
			return;
		}
		remember();
		if (index + 1 >= rotation(possible.get(0)).size())
		{
			open(false);
			return;
		}
		index++;
	}

	/** Pick what Zulrah turned into, 1-based, when the next phase has several options. */
	synchronized void choose(int number)
	{
		List<Phase> options = choices();
		if (options.size() < 2 || number < 1 || number > options.size())
		{
			return;
		}
		remember();
		Phase picked = options.get(number - 1);
		possible.removeIf(r -> !rotation(r).get(index + 1).looksLike(picked));
		index++;
	}

	/** Undo the last page turn, whatever it was. False when there is nothing to undo. */
	synchronized boolean back()
	{
		if (history.isEmpty())
		{
			return false;
		}
		Page p = history.pop();
		possible = p.possible;
		index = p.index;
		firstLap = p.firstLap;
		return true;
	}

	private void remember()
	{
		history.push(new Page(new ArrayList<>(possible), index, firstLap));
	}

	/**
	 * The distinct phases that could come next: one when it's certain. In key order, so that
	 * pick 1 is always green, 2 blue and 3 red. Only two greens can need telling apart.
	 */
	synchronized List<Phase> choices()
	{
		if (!isOpen())
		{
			return List.of();
		}
		Map<String, Phase> out = new LinkedHashMap<>();
		for (int r : possible)
		{
			List<Phase> phases = rotation(r);
			Phase p = index + 1 < phases.size() ? phases.get(index + 1) : REOPENING;
			out.putIfAbsent(p.title(), p);
		}
		List<Phase> sorted = new ArrayList<>(out.values());
		sorted.sort(Comparator.comparing(p -> KEY_ORDER.indexOf(p.form)));
		return sorted;
	}

	synchronized Phase current()
	{
		return index == 0 && !firstLap ? REOPENING : rotation(possible.get(0)).get(index);
	}

	/**
	 * Names this phase for timing. Rotations that still fit are identical up to here, so
	 * the lowest one stands for all of them. The opening differs from later laps.
	 */
	synchronized String timingKey()
	{
		return possible.get(0) + "_" + (index + 1) + (index == 0 && firstLap ? "_opening" : "");
	}

	static List<String> timingKeys()
	{
		List<String> out = new ArrayList<>();
		for (int r = 1; r <= ROTATIONS.size(); r++)
		{
			for (int i = 1; i <= rotation(r).size(); i++)
			{
				out.add(r + "_" + i);
			}
		}
		return out;
	}

	synchronized String progress()
	{
		return possible.size() == 1
			? "Rotation " + possible.get(0) + ", phase " + (index + 1) + "/" + rotation(possible.get(0)).size()
			: "Zulrah, phase " + (index + 1);
	}
}
