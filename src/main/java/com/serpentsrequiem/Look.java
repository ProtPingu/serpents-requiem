package com.serpentsrequiem;

import java.awt.Color;

/** The player's display choices for the guide box. */
class Look
{
	final Color mage;
	final Color range;
	final Color melee;
	final boolean prayerIcons;
	final boolean attackIcons;
	final boolean venomIcons;
	final boolean snakelingIcons;
	final boolean weakness;
	final boolean prayers;

	Look(Color mage, Color range, Color melee, boolean prayerIcons, boolean attackIcons, boolean venomIcons, boolean snakelingIcons, boolean weakness, boolean prayers)
	{
		this.mage = mage;
		this.range = range;
		this.melee = melee;
		this.prayerIcons = prayerIcons;
		this.attackIcons = attackIcons;
		this.venomIcons = venomIcons;
		this.snakelingIcons = snakelingIcons;
		this.weakness = weakness;
		this.prayers = prayers;
	}

	static Look of(SerpentsRequiemConfig c)
	{
		return new Look(c.mageColor(), c.rangeColor(), c.meleeColor(),
			c.prayerIcons() && c.prayers(), c.attackIcons(), c.venomIcons(), c.snakelingIcons(), c.weakness(), c.prayers());
	}

	Color color(ZulrahGuide.Form form)
	{
		switch (form)
		{
			case GREEN:
				return range;
			case RED:
				return melee;
			default:
				return mage;
		}
	}

	/** The form color, lightened if it would be hard to read as text on the dark box. */
	Color text(ZulrahGuide.Form form)
	{
		Color c = color(form);
		while (0.299 * c.getRed() + 0.587 * c.getGreen() + 0.114 * c.getBlue() < 120)
		{
			c = new Color(Math.min(255, c.getRed() + (255 - c.getRed()) / 8 + 1),
				Math.min(255, c.getGreen() + (255 - c.getGreen()) / 8 + 1),
				Math.min(255, c.getBlue() + (255 - c.getBlue()) / 8 + 1));
		}
		return c;
	}

	boolean anyIcons()
	{
		return prayerIcons || attackIcons || venomIcons || snakelingIcons;
	}
}
