package net.minecraft.client.gui;

import java.io.IOException;
import java.util.List;
import net.minecraft.client.resources.I18n;

public class GuiMemoryErrorScreen extends GuiScreen
{
	private static final int BUTTON_TO_TITLE = 0;
	private static final int BUTTON_QUIT = 1;
	private static final int TEXT_WIDTH = 280;
	private static final int PARAGRAPH_GAP = 9;
	private static final int TITLE_COLOR = 0xFFFFFF;
	private static final int TEXT_COLOR = 0xA0A0A0;

	/** Translation key + English fallback, so the screen still works if the lang file has no entry. */
	private static final String[] TITLE = {"memoryError.title", "Out of memory!"};
	private static final String[][] PARAGRAPHS = {
		{"memoryError.summary", "Minecraft has run out of memory."},
		{"memoryError.cause", "This could be caused by a bug in the game or by the Java Virtual Machine not being allocated enough memory."},
		{"memoryError.outcome", "To prevent level corruption, the current game has quit. We've tried to free up enough memory to let you go back to the main menu and back to playing, but this may not have worked. Please restart the game if you see this message again."}
	};

	private static String translate(String[] entry)
	{
		String result = I18n.format(entry[0], new Object[0]);
		return result.equals(entry[0]) ? entry[1] : result;
	}

	/**
	 * Adds the buttons (and other controls) to the screen in question. Called when the GUI is displayed and when the
	 * window resizes, the buttonList is cleared beforehand.
	 */
	public void initGui()
	{
		this.buttonList.clear();
		int buttonY = this.height / 4 + 120 + 12;
		this.buttonList.add(new GuiOptionButton(BUTTON_TO_TITLE, this.width / 2 - 155, buttonY, I18n.format("gui.toTitle", new Object[0])));
		this.buttonList.add(new GuiOptionButton(BUTTON_QUIT, this.width / 2 - 155 + 160, buttonY, I18n.format("menu.quit", new Object[0])));
	}

	/**
	 * Called by the controls from the buttonList when activated. (Mouse pressed for buttons)
	 */
	protected void actionPerformed(GuiButton button) throws IOException
	{
		if (button.id == BUTTON_TO_TITLE)
		{
			this.mc.displayGuiScreen(new GuiMainMenu());
		}
		else if (button.id == BUTTON_QUIT)
		{
			this.mc.shutdown();
		}
	}

	/**
	 * Keys are ignored on purpose: the player must choose one of the buttons (ESC must not close this screen).
	 */
	protected void keyTyped(char typedChar, int keyCode) throws IOException
	{
	}

	/**
	 * Draws the screen and all the components in it. Args : mouseX, mouseY, renderPartialTicks
	 */
	public void drawScreen(int mouseX, int mouseY, float partialTicks)
	{
		this.drawDefaultBackground();
		this.drawCenteredString(this.fontRendererObj, translate(TITLE), this.width / 2, this.height / 4 - 40, TITLE_COLOR);

		int left = this.width / 2 - 140;
		int y = this.height / 4;

		for (String[] paragraph : PARAGRAPHS)
		{
			y = this.drawParagraph(translate(paragraph), left, y);
		}

		super.drawScreen(mouseX, mouseY, partialTicks);
	}

	/**
	 * Draws word-wrapped text and returns the y position where the next paragraph should start.
	 */
	private int drawParagraph(String text, int x, int y)
	{
		List<String> lines = this.fontRendererObj.listFormattedStringToWidth(text, TEXT_WIDTH);

		for (String line : lines)
		{
			this.drawString(this.fontRendererObj, line, x, y, TEXT_COLOR);
			y += this.fontRendererObj.FONT_HEIGHT;
		}

		return y + PARAGRAPH_GAP;
	}
}