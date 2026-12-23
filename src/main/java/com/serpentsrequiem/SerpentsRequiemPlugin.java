package com.serpentsrequiem;

import com.google.inject.Provides;
import javax.inject.Inject;
import net.runelite.api.NPC;
import net.runelite.api.events.ActorDeath;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.NpcSpawned;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.events.ProfileChanged;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.overlay.OverlayManager;

/** Pages, prayers and timers move only on the player's key presses. {@link Shrine} lists what is read from the game. */
@PluginDescriptor(
	name = "Serpent's Requiem",
	description = "Rotation guide you page through by hand, with your own marked tiles, prayers and notes",
	tags = {"zulrah", "boss", "pvm", "rotation", "prayer", "tiles"}
)
public class SerpentsRequiemPlugin extends Plugin
{
	@Inject
	private OverlayManager overlayManager;
	@Inject
	private ZulrahOverlay overlay;
	@Inject
	private ZulrahTileOverlay tileOverlay;
	@Inject
	private RecoilOverlay recoilOverlay;
	@Inject
	private KeyPromptOverlay promptOverlay;
	@Inject
	private TickClock clock;
	@Inject
	private ZulrahKeys keys;
	@Inject
	private Shrine shrine;

	@Provides
	SerpentsRequiemConfig provideConfig(ConfigManager manager)
	{
		return manager.getConfig(SerpentsRequiemConfig.class);
	}

	@Override
	protected void startUp()
	{
		keys.startUp();
		shrine.startUp();
		overlayManager.add(overlay);
		overlayManager.add(tileOverlay);
		overlayManager.add(recoilOverlay);
		overlayManager.add(promptOverlay);
	}

	@Subscribe
	public void onProfileChanged(ProfileChanged event)
	{
		keys.load();
		shrine.load();
	}

	@Subscribe
	public void onGameTick(GameTick event)
	{
		clock.tick(System.currentTimeMillis());
		shrine.tick();
	}

	@Subscribe
	public void onNpcSpawned(NpcSpawned event)
	{
		shrine.spawned(event.getNpc().getId(), System.currentTimeMillis());
	}

	@Subscribe
	public void onActorDeath(ActorDeath event)
	{
		if (event.getActor() instanceof NPC)
		{
			shrine.chat(shrine.died(((NPC) event.getActor()).getId(), System.currentTimeMillis()));
		}
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		if (!event.getGroup().equals(SerpentsRequiemConfig.GROUP))
		{
			return;
		}
		if (event.getKey().toLowerCase().contains("snakeling"))
		{
			shrine.rebuildHighlights();
		}
		// Keys are saved as "code:modifiers"; nothing else here is.
		if (event.getNewValue() != null && event.getNewValue().matches("\\d+:\\d+"))
		{
			shrine.warn(keys.clash());
		}
	}

	@Override
	protected void shutDown()
	{
		overlayManager.remove(overlay);
		overlayManager.remove(tileOverlay);
		overlayManager.remove(recoilOverlay);
		overlayManager.remove(promptOverlay);
		shrine.shutDown();
		keys.shutDown();
	}
}
