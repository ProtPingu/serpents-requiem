package com.serpentsrequiem;

import java.awt.Toolkit;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.StringSelection;
import java.awt.datatransfer.UnsupportedFlavorException;
import java.io.IOException;
import java.util.EnumMap;
import java.util.Map;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.Tile;
import net.runelite.api.coords.WorldPoint;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;

/**
 * The tiles the player has marked for each standing spot. There are deliberately no
 * built-in coordinates: Jagex bans plugins that show where to stand, except on tiles
 * the player marked themselves.
 */
@Singleton
class ZulrahTiles
{
	private static final String KEY = "tile_";
	/** Marks a shared tile code. */
	private static final String CODE = "serpents-requiem:";
	/** Where the Overlord plugin keeps the same tiles. */
	private static final String OVERLORD_GROUP = "overlord";
	private static final String OVERLORD_KEY = "zulrahTile_";
	private static final ZulrahGuide.Stand[] STANDS = ZulrahGuide.Stand.values();

	private final Client client;
	private final ClientThread clientThread;
	private final ConfigManager configManager;
	private final Map<ZulrahGuide.Stand, WorldPoint> tiles = new EnumMap<>(ZulrahGuide.Stand.class);

	/** Which spot the setup is asking for, or -1 when it isn't running. */
	private volatile int setup = -1;
	private volatile String problem;

	@Inject
	ZulrahTiles(Client client, ClientThread clientThread, ConfigManager configManager)
	{
		this.client = client;
		this.clientThread = clientThread;
		this.configManager = configManager;
	}

	void load()
	{
		synchronized (tiles)
		{
			tiles.clear();
			for (ZulrahGuide.Stand s : STANDS)
			{
				WorldPoint p = decode(configManager.getConfiguration(SerpentsRequiemConfig.GROUP, KEY + s.name()));
				if (p == null)
				{
					// First run: bring over tiles already marked in Overlord.
					p = decode(configManager.getConfiguration(OVERLORD_GROUP, OVERLORD_KEY + s.name()));
					if (p != null)
					{
						configManager.setConfiguration(SerpentsRequiemConfig.GROUP, KEY + s.name(), encode(p));
					}
				}
				if (p != null)
				{
					tiles.put(s, p);
				}
			}
		}
	}

	WorldPoint get(ZulrahGuide.Stand stand)
	{
		synchronized (tiles)
		{
			return tiles.get(stand);
		}
	}

	boolean isSettingUp()
	{
		return setup >= 0;
	}

	/** The spot setup wants next, or null. */
	ZulrahGuide.Stand wanted()
	{
		int i = setup;
		return i < 0 ? null : STANDS[i];
	}

	int step()
	{
		return setup + 1;
	}

	/** Starts at the first spot that isn't marked yet, or at the beginning when all are. */
	void startSetup()
	{
		problem = null;
		int first = 0;
		while (first < STANDS.length && get(STANDS[first]) != null)
		{
			first++;
		}
		setup = first % STANDS.length;
	}

	void stopSetup()
	{
		setup = -1;
	}

	void skip()
	{
		setup = after(setup, STANDS.length);
	}

	void previous()
	{
		setup = Math.max(0, setup - 1);
	}

	static int after(int step, int count)
	{
		return step < 0 || step + 1 >= count ? -1 : step + 1;
	}

	/** Save the tile under the mouse as the spot setup is asking for, and move on. */
	void markWanted()
	{
		// Look up the spot when this runs, so two quick presses can't skip one.
		clientThread.invoke(() ->
		{
			ZulrahGuide.Stand stand = wanted();
			if (stand != null && save(stand))
			{
				skip();
			}
		});
	}

	/** Save the tile under the mouse as {@code stand}. */
	void mark(ZulrahGuide.Stand stand)
	{
		clientThread.invoke(() ->
		{
			save(stand);
		});
	}

	private boolean save(ZulrahGuide.Stand stand)
	{
		Tile tile = client.getLocalPlayer() == null ? null : client.getTopLevelWorldView().getSelectedSceneTile();
		// The shrine is an instance, so save where the tile is on the real map.
		WorldPoint p = tile == null ? null : WorldPoint.fromLocalInstance(client, tile.getLocalLocation());
		problem = p != null && atShrine(p) ? null : "That isn't a tile at the shrine";
		if (problem != null)
		{
			return false;
		}
		synchronized (tiles)
		{
			tiles.put(stand, p);
		}
		configManager.setConfiguration(SerpentsRequiemConfig.GROUP, KEY + stand.name(), encode(p));
		return true;
	}

	static boolean atShrine(WorldPoint p)
	{
		return p.getRegionID() == 9007 || p.getRegionID() == 9008;
	}

	/** Why the last mark was refused, or null. */
	String problem()
	{
		return problem;
	}

	/** Put all marked tiles on the clipboard, to back up or give to a friend. */
	void copyCode()
	{
		String code;
		boolean none;
		synchronized (tiles)
		{
			code = toCode(tiles);
			none = tiles.isEmpty();
		}
		if (none)
		{
			say("No Zulrah tiles marked yet.");
			return;
		}
		try
		{
			Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(code), null);
			say("Copied your Zulrah tiles. Anyone with Serpent's Requiem can paste them.");
		}
		catch (IllegalStateException e)
		{
			say("The clipboard is busy, try again.");
		}
	}

	/** Load tiles from a code on the clipboard. Spots the code doesn't have are kept. */
	void pasteCode()
	{
		String text;
		try
		{
			text = (String) Toolkit.getDefaultToolkit().getSystemClipboard().getData(DataFlavor.stringFlavor);
		}
		catch (UnsupportedFlavorException | IOException | IllegalStateException e)
		{
			text = "";
		}
		Map<ZulrahGuide.Stand, WorldPoint> in = fromCode(text);
		if (in.isEmpty())
		{
			say("There's no Zulrah tile code on your clipboard.");
			return;
		}
		synchronized (tiles)
		{
			tiles.putAll(in);
		}
		in.forEach((s, p) -> configManager.setConfiguration(SerpentsRequiemConfig.GROUP, KEY + s.name(), encode(p)));
		say("Loaded " + in.size() + " Zulrah tiles.");
	}

	private void say(String line)
	{
		clientThread.invoke(() ->
		{
			client.addChatMessage(ChatMessageType.GAMEMESSAGE, "", line, null);
		});
	}

	static String toCode(Map<ZulrahGuide.Stand, WorldPoint> tiles)
	{
		StringBuilder out = new StringBuilder(CODE);
		tiles.forEach((s, p) -> out.append(s.name()).append('=').append(encode(p)).append(';'));
		return out.toString();
	}

	/** Empty unless every part is a real spot on a shrine tile, so a bad paste changes nothing. */
	static Map<ZulrahGuide.Stand, WorldPoint> fromCode(String code)
	{
		Map<ZulrahGuide.Stand, WorldPoint> out = new EnumMap<>(ZulrahGuide.Stand.class);
		String text = code == null ? "" : code.trim();
		if (!text.startsWith(CODE) || text.length() > 500)
		{
			return Map.of();
		}
		for (String part : text.substring(CODE.length()).split(";"))
		{
			String[] kv = part.split("=", 2);
			WorldPoint p = kv.length == 2 ? decode(kv[1]) : null;
			ZulrahGuide.Stand stand = null;
			for (ZulrahGuide.Stand s : STANDS)
			{
				stand = s.name().equals(kv[0]) ? s : stand;
			}
			if (stand == null || p == null || !atShrine(p))
			{
				return Map.of();
			}
			out.put(stand, p);
		}
		return out;
	}

	static String encode(WorldPoint p)
	{
		return p.getX() + "," + p.getY() + "," + p.getPlane();
	}

	static WorldPoint decode(String s)
	{
		if (s == null || !s.matches("\\d{1,5},\\d{1,5},\\d"))
		{
			return null;
		}
		String[] p = s.split(",");
		return new WorldPoint(Integer.parseInt(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2]));
	}
}
