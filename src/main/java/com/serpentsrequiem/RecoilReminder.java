package com.serpentsrequiem;

import java.util.Set;
import net.runelite.api.gameval.ItemID;

/** Decides when to remind the player to put on a ring of recoil they brought. */
class RecoilReminder
{
	private static final Set<Integer> RECOILS = Set.of(
		ItemID.RING_OF_RECOIL, ItemID.ZENYTE_RING_ENCHANTED_RECOIL, ItemID.NZONE_ZENYTE_RING_ENCHANTED_RECOIL,
		ItemID.SW_ZENYTE_RING_ENCHANTED_RECOIL, ItemID.PVPA_ZENYTE_RING_ENCHANTED_RECOIL);

	/** The ring to put on, or -1. Drawn on another thread. */
	private volatile int ring = -1;

	/**
	 * @param worn the item in the ring slot, or -1
	 * @param bag the items in the inventory
	 * @return true when the reminder has just come up, so it's only spoken once
	 */
	boolean update(boolean snakelings, int worn, int[] bag)
	{
		int before = ring;
		ring = snakelings && !RECOILS.contains(worn) ? find(bag) : -1;
		return before == -1 && ring != -1;
	}

	void clear()
	{
		ring = -1;
	}

	int ring()
	{
		return ring;
	}

	private static int find(int[] bag)
	{
		for (int item : bag)
		{
			if (RECOILS.contains(item))
			{
				return item;
			}
		}
		return -1;
	}
}
