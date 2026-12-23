package com.serpentsrequiem;

import net.runelite.client.RuneLite;
import net.runelite.client.externalplugins.ExternalPluginManager;

public class SerpentsRequiemLauncher
{
	@SuppressWarnings("unchecked")
	public static void main(String[] args) throws Exception
	{
		ExternalPluginManager.loadBuiltin(SerpentsRequiemPlugin.class);
		RuneLite.main(args);
	}
}
