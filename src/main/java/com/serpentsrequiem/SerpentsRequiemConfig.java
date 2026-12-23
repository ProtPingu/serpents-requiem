package com.serpentsrequiem;

import java.awt.Color;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;
import net.runelite.client.config.Keybind;
import net.runelite.client.config.Range;

@ConfigGroup(SerpentsRequiemConfig.GROUP)
public interface SerpentsRequiemConfig extends Config
{
	String GROUP = "serpentsrequiem";

	@ConfigSection(name = "Keys", description = "Hotkeys", position = 0)
	String keys = "keys";

	@ConfigSection(name = "Tiles", description = "Your marked tiles", position = 1)
	String tiles = "tiles";

	@ConfigSection(name = "Voice", description = "Spoken cues", position = 2)
	String voice = "voice";

	@ConfigSection(name = "Form colors", description = "Colors for each of her forms", position = 3)
	String colors = "colors";

	@ConfigSection(name = "Phase overlays", description = "Icons in the guide box", position = 4)
	String icons = "icons";

	@ConfigSection(name = "At the shrine", description = "Things that work without a key press", position = 5)
	String shrine = "shrine";

	@ConfigItem(keyName = "next", name = "Open / next phase", description = "Press each time Zulrah dives, even when you still have to pick her color", section = keys, position = 0)
	default Keybind next()
	{
		return new Keybind(KeyEvent.VK_Z, InputEvent.CTRL_DOWN_MASK);
	}

	@ConfigItem(keyName = "back", name = "Back", description = "Undo the last press", section = keys, position = 1)
	default Keybind back()
	{
		return new Keybind(KeyEvent.VK_X, InputEvent.CTRL_DOWN_MASK);
	}

	/** Was Ctrl+Backspace as "close", which RuneLite's Chat Commands plugin takes for itself. */
	@ConfigItem(keyName = "closeGuide", name = "Close", description = "Close the guide after the kill", section = keys, position = 2)
	default Keybind close()
	{
		return new Keybind(KeyEvent.VK_Q, InputEvent.CTRL_DOWN_MASK);
	}

	@ConfigItem(keyName = "pick1", name = "She turned green", description = "When the guide asks what Zulrah turned into. If she can only be green, this is the first one listed", section = keys, position = 3)
	default Keybind pick1()
	{
		return new Keybind(KeyEvent.VK_1, InputEvent.CTRL_DOWN_MASK);
	}

	@ConfigItem(keyName = "pick2", name = "She turned blue", description = "When the guide asks what Zulrah turned into. If she can only be green, this is the second one listed", section = keys, position = 4)
	default Keybind pick2()
	{
		return new Keybind(KeyEvent.VK_2, InputEvent.CTRL_DOWN_MASK);
	}

	@ConfigItem(keyName = "pick3", name = "She turned red", description = "When the guide asks what Zulrah turned into", section = keys, position = 5)
	default Keybind pick3()
	{
		return new Keybind(KeyEvent.VK_3, InputEvent.CTRL_DOWN_MASK);
	}

	@ConfigItem(keyName = "mark", name = "Mark tile", description = "With the guide closed, walks you through marking all the spots. With it open, re-marks the current spot, or the tail dodge in the red phase. Uses the tile under your mouse", section = keys, position = 6)
	default Keybind mark()
	{
		return new Keybind(KeyEvent.VK_M, InputEvent.CTRL_DOWN_MASK);
	}

	@ConfigItem(keyName = "jad", name = "Start Jad timer", description = "Press on her first attack of the phase where you swap prayers every hit. Press again to restart from the first attack", section = keys, position = 7)
	default Keybind jad()
	{
		return new Keybind(KeyEvent.VK_C, InputEvent.CTRL_DOWN_MASK);
	}

	@ConfigItem(keyName = "keyPrompts", name = "Key prompts", description = "Show which key to press next, and count you in once a phase has been learned from your presses", section = keys, position = 10)
	default boolean keyPrompts()
	{
		return true;
	}

	@ConfigItem(keyName = "prayers", name = "Prayer help", description = "One switch for all prayer help: text, icons, tiles, voice and the Jad timer. Jagex's rules ban showing which prayer to use", position = -1)
	default boolean prayers()
	{
		return true;
	}

	@ConfigItem(keyName = "copyTiles", name = "Copy tiles", description = "Copy your marked tiles as a code, to back up or give to a friend", section = keys, position = 8)
	default Keybind copyTiles()
	{
		return new Keybind(KeyEvent.VK_C, InputEvent.CTRL_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK);
	}

	@ConfigItem(keyName = "pasteTiles", name = "Paste tiles", description = "Load a tile code from your clipboard. Replaces the spots it contains", section = keys, position = 9)
	default Keybind pasteTiles()
	{
		return new Keybind(KeyEvent.VK_V, InputEvent.CTRL_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK);
	}

	@ConfigItem(keyName = "showTiles", name = "Show tiles in game", description = "Light up the tiles you marked for the current and next phase", section = tiles, position = 0)
	default boolean showTiles()
	{
		return true;
	}

	@ConfigItem(keyName = "tileNotes", name = "Prayer and notes on tiles", description = "Write the prayer, the next swap and the phase note above your marked tiles", section = tiles, position = 1)
	default boolean tileNotes()
	{
		return true;
	}

	@ConfigItem(keyName = "sayDive", name = "3, 2, 1, dive", description = "Count down to the dive, once a phase has been learned from your key presses", section = voice, position = 0)
	default boolean sayDive()
	{
		return true;
	}

	@ConfigItem(keyName = "sayColors", name = "Say her color", description = "Say green, blue or red as each phase starts", section = voice, position = 1)
	default boolean sayColors()
	{
		return true;
	}

	@ConfigItem(keyName = "sayMove", name = "Say move", description = "Say move when the next phase needs a different spot", section = voice, position = 2)
	default boolean sayMove()
	{
		return true;
	}

	@ConfigItem(keyName = "sayPrayer", name = "Say the prayer", description = "Say which prayer the new phase needs", section = voice, position = 3)
	default boolean sayPrayer()
	{
		return true;
	}

	@ConfigItem(keyName = "jadTimer", name = "Jad prayer timer", description = "Lets the Jad key call every prayer swap in time with her attacks", section = voice, position = 4)
	default boolean jadTimer()
	{
		return true;
	}

	@ConfigItem(keyName = "sayRecoil", name = "Say recoil ring", description = "Say it when the recoil reminder comes up", section = voice, position = 5)
	default boolean sayRecoil()
	{
		return true;
	}

	@Range(max = 100)
	@ConfigItem(keyName = "volume", name = "Volume", description = "0 to mute", section = voice, position = 6)
	default int volume()
	{
		return 80;
	}

	@ConfigItem(keyName = "mageColor", name = "Mage form color", description = "Used on the map and, lightened if needed, for text", section = colors, position = 0)
	default Color mageColor()
	{
		return new Color(0x0033FF);
	}

	@ConfigItem(keyName = "rangeColor", name = "Range form color", description = "Used on the map and, lightened if needed, for text", section = colors, position = 1)
	default Color rangeColor()
	{
		return new Color(0x19C204);
	}

	@ConfigItem(keyName = "meleeColor", name = "Melee form color", description = "Used on the map and, lightened if needed, for text", section = colors, position = 2)
	default Color meleeColor()
	{
		return new Color(0xFB0007);
	}

	@ConfigItem(keyName = "prayerIcons", name = "Prayer icons", description = "Which protection prayer to use, in order", section = icons, position = 0)
	default boolean prayerIcons()
	{
		return true;
	}

	@ConfigItem(keyName = "attackIcons", name = "Attack icons", description = "How many times she attacks", section = icons, position = 1)
	default boolean attackIcons()
	{
		return true;
	}

	@ConfigItem(keyName = "venomIcons", name = "Venom icons", description = "How many venom cloud volleys she fires", section = icons, position = 2)
	default boolean venomIcons()
	{
		return true;
	}

	@ConfigItem(keyName = "snakelingIcons", name = "Snakeling icons", description = "How many snakeling orbs she throws", section = icons, position = 3)
	default boolean snakelingIcons()
	{
		return true;
	}

	@ConfigItem(keyName = "weakness", name = "Weakness", description = "Whether to hit her with magic or ranged", section = icons, position = 4)
	default boolean weakness()
	{
		return true;
	}

	@ConfigItem(keyName = "autoOpen", name = "Open and close by itself", description = "Open the guide on its first page when you arrive, and close it when you leave or she dies. You still turn the pages", section = shrine, position = 0)
	default boolean autoOpen()
	{
		return true;
	}

	@ConfigItem(keyName = "highlightSnakelings", name = "Highlight snakelings", description = "Outline snakelings so they're easy to spot", section = shrine, position = 1)
	default boolean highlightSnakelings()
	{
		return true;
	}

	@ConfigItem(keyName = "snakelingColor", name = "Snakeling color", description = "Color of the outline", section = shrine, position = 2)
	default Color snakelingColor()
	{
		return new Color(0xFF9600);
	}

	@ConfigItem(keyName = "recoilReminder", name = "Recoil reminder", description = "While snakelings are out, remind you to put on the ring of recoil in your inventory", section = shrine, position = 3)
	default boolean recoilReminder()
	{
		return true;
	}

	@ConfigItem(keyName = "killTimes", name = "Kill times", description = "After each kill, show its time, your best, your average and kills an hour in chat", section = shrine, position = 4)
	default boolean killTimes()
	{
		return true;
	}
}
