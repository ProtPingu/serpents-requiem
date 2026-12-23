package com.serpentsrequiem;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics2D;
import javax.inject.Inject;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayPosition;

/** Tells the player which key comes next and counts them in, so they aren't late. */
class KeyPromptOverlay extends Overlay
{
	private static final Color WAIT = new Color(150, 150, 150);
	private static final Color READY = new Color(255, 200, 70);
	private static final Color NOW = new Color(90, 255, 120);

	private final ZulrahKeys keys;
	private final SerpentsRequiemConfig config;

	@Inject
	KeyPromptOverlay(SerpentsRequiemPlugin plugin, ZulrahKeys keys, SerpentsRequiemConfig config)
	{
		super(plugin);
		this.keys = keys;
		this.config = config;
		setPosition(OverlayPosition.TOP_CENTER);
	}

	@Override
	public Dimension render(Graphics2D g)
	{
		ZulrahSession.Prompt prompt = config.keyPrompts() ? keys.prompt() : null;
		return prompt == null ? null : paint(g, prompt);
	}

	static Dimension paint(Graphics2D g, ZulrahSession.Prompt prompt)
	{
		Color color = prompt.urgency == ZulrahSession.Urgency.NOW ? NOW
			: prompt.urgency == ZulrahSession.Urgency.READY ? READY : WAIT;
		Font font = prompt.urgency == ZulrahSession.Urgency.WAIT
			? FontManager.getRunescapeFont() : FontManager.getRunescapeBoldFont();
		g.setFont(font);
		int width = g.getFontMetrics().stringWidth(prompt.text) + 20;
		int height = 26;
		g.setColor(new Color(20, 20, 20, 200));
		g.fillRect(0, 0, width, height);
		g.setColor(color);
		g.drawRect(0, 0, width - 1, height - 1);
		if (prompt.urgency == ZulrahSession.Urgency.NOW)
		{
			g.drawRect(1, 1, width - 3, height - 3);
		}
		g.setColor(Color.BLACK);
		g.drawString(prompt.text, 11, 19);
		g.setColor(prompt.urgency == ZulrahSession.Urgency.WAIT ? Color.WHITE : color);
		g.drawString(prompt.text, 10, 18);
		return new Dimension(width, height);
	}
}
