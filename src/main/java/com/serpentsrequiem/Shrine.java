package com.serpentsrequiem;

import java.awt.Color;
import java.util.Arrays;
import java.util.Set;
import java.util.function.Function;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.EquipmentInventorySlot;
import net.runelite.api.GameState;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.NPC;
import net.runelite.api.Player;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.NpcID;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.game.npcoverlay.HighlightedNpc;
import net.runelite.client.game.npcoverlay.NpcOverlayService;

/**
 * The only class that looks at the game. It knows whether the player is at the shrine,
 * whether Zulrah exists or has died, which NPCs are snakelings, and whether a ring of
 * recoil is worn or carried. Her form, position,
 * animations and projectiles must never be read: Jagex bans phase and attack prediction.
 */
@Singleton
class Shrine
{
	private static final String BEST = "bestKill";
	private static final Set<Integer> ZULRAH = Set.of(
		NpcID.SNAKEBOSS_BOSS_RANGED, NpcID.SNAKEBOSS_BOSS_MELEE, NpcID.SNAKEBOSS_BOSS_MAGIC);
	private static final Set<Integer> SNAKELINGS = Set.of(NpcID.SNAKEBOSS_MINION_MELEE, NpcID.SNAKEBOSS_MINION_MAGIC);

	private final Client client;
	private final SerpentsRequiemConfig config;
	private final ConfigManager configManager;
	private final NpcOverlayService npcs;
	private final ZulrahKeys keys;
	private final Voice voice;
	private final ClientThread clientThread;
	private final RecoilReminder recoil = new RecoilReminder();
	private final KillLog log = new KillLog();
	private final Function<NPC, HighlightedNpc> highlighter = this::highlight;
	private boolean here;

	@Inject
	Shrine(Client client, SerpentsRequiemConfig config, ConfigManager configManager, NpcOverlayService npcs, ZulrahKeys keys, Voice voice, ClientThread clientThread)
	{
		this.client = client;
		this.config = config;
		this.configManager = configManager;
		this.npcs = npcs;
		this.keys = keys;
		this.voice = voice;
		this.clientThread = clientThread;
	}

	void startUp()
	{
		here = false;
		load();
		npcs.registerHighlighter(highlighter);
	}

	void shutDown()
	{
		npcs.unregisterHighlighter(highlighter);
		recoil.clear();
		log.abandon();
	}

	void load()
	{
		String best = configManager.getConfiguration(SerpentsRequiemConfig.GROUP, BEST);
		log.setBest(best != null && best.matches("\\d{1,9}") ? Long.parseLong(best) : 0);
	}

	void rebuildHighlights()
	{
		npcs.rebuild();
	}

	void tick()
	{
		Player me = client.getLocalPlayer();
		WorldPoint at = me == null ? null : WorldPoint.fromLocalInstance(client, me.getLocalLocation());
		moved(at != null && ZulrahTiles.atShrine(at));
		remind();
	}

	RecoilReminder recoil()
	{
		return recoil;
	}

	private void remind()
	{
		if (!here || !config.recoilReminder())
		{
			recoil.clear();
			return;
		}
		boolean snakelings = client.getTopLevelWorldView().npcs().stream()
			.anyMatch(n -> isSnakeling(n.getId()) && !n.isDead());
		ItemContainer worn = client.getItemContainer(InventoryID.WORN);
		Item ring = worn == null ? null : worn.getItem(EquipmentInventorySlot.RING.getSlotIdx());
		ItemContainer bag = client.getItemContainer(InventoryID.INV);
		int[] carried = bag == null ? new int[0] : Arrays.stream(bag.getItems()).mapToInt(Item::getId).toArray();
		if (recoil.update(snakelings, ring == null ? -1 : ring.getId(), carried) && config.sayRecoil())
		{
			voice.cue("recoil");
		}
	}

	/** Open on arrival, when she always starts green in the middle, and tidy up on leaving. */
	void moved(boolean atShrine)
	{
		if (atShrine == here)
		{
			return;
		}
		here = atShrine;
		if (!atShrine)
		{
			log.abandon();
		}
		if (config.autoOpen())
		{
			if (atShrine)
			{
				keys.openIfClosed();
			}
			else
			{
				keys.close();
			}
		}
	}

	void spawned(int npcId, long now)
	{
		if (ZULRAH.contains(npcId))
		{
			log.fighting(now);
		}
	}

	/** Returns the chat line, or null. */
	String died(int npcId, long now)
	{
		if (!ZULRAH.contains(npcId))
		{
			return null;
		}
		if (config.autoOpen())
		{
			keys.close();
		}
		long before = log.getBest();
		String line = log.killed(now);
		if (log.getBest() != before)
		{
			configManager.setConfiguration(SerpentsRequiemConfig.GROUP, BEST, log.getBest());
		}
		return config.killTimes() ? line : null;
	}

	/** Like {@link #chat}, from any thread. Does nothing on the login screen. */
	void warn(String line)
	{
		if (line != null)
		{
			clientThread.invoke(() ->
			{
				if (client.getGameState() == GameState.LOGGED_IN)
				{
					chat(line);
				}
			});
		}
	}

	void chat(String line)
	{
		if (line != null)
		{
			client.addChatMessage(ChatMessageType.GAMEMESSAGE, "", line, null);
		}
	}

	static boolean isSnakeling(int npcId)
	{
		return SNAKELINGS.contains(npcId);
	}

	private HighlightedNpc highlight(NPC npc)
	{
		if (!config.highlightSnakelings() || !isSnakeling(npc.getId()))
		{
			return null;
		}
		Color c = config.snakelingColor();
		return HighlightedNpc.builder()
			.npc(npc)
			.highlightColor(c)
			.fillColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), 40))
			.outline(true)
			.tile(true)
			.borderWidth(2)
			.build();
	}
}
