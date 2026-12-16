package net.minecraft.util;

import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.IntBuffer;
import java.text.SimpleDateFormat;
import java.util.Date;
import javax.imageio.ImageIO;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.texture.TextureUtil;
import net.minecraft.client.shader.Framebuffer;
import net.minecraft.event.ClickEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

public class ScreenShotHelper
{
	private static final Logger logger = LogManager.getLogger();
	private static final String FILE_NAME_PATTERN = "yyyy-MM-dd_HH.mm.ss";

	/** A buffer to hold pixel values returned by OpenGL. */
	private static IntBuffer pixelBuffer;

	/**
	 * The built-up array that contains all the pixel values returned by OpenGL.
	 */
	private static int[] pixelValues;

	/**
	 * Saves a screenshot in the game directory with a time-stamped filename.  Args: gameDirectory,
	 * requestedWidthInPixels, requestedHeightInPixels, frameBuffer
	 */
	public static IChatComponent saveScreenshot(File gameDirectory, int width, int height, Framebuffer buffer)
	{
		return saveScreenshot(gameDirectory, (String)null, width, height, buffer);
	}

	/**
	 * Saves a screenshot in the game directory with the given file name (or null to generate a time-stamped name).
	 * Args: gameDirectory, fileName, requestedWidthInPixels, requestedHeightInPixels, frameBuffer
	 */
	public static IChatComponent saveScreenshot(File gameDirectory, String screenshotName, int width, int height, Framebuffer buffer)
	{
		try
		{
			File screenshotDir = new File(gameDirectory, "screenshots");
			screenshotDir.mkdirs();

			boolean useFramebuffer = OpenGlHelper.isFramebufferEnabled();

			if (useFramebuffer)
			{
				width = buffer.framebufferTextureWidth;
				height = buffer.framebufferTextureHeight;
			}

			readPixels(width, height, buffer, useFramebuffer);
			BufferedImage image = toImage(width, height, buffer, useFramebuffer);

			File file = screenshotName == null ? getTimestampedPNGFileForDirectory(screenshotDir) : new File(screenshotDir, screenshotName);
			ImageIO.write(image, "png", file);

			IChatComponent link = new ChatComponentText(file.getName());
			link.getChatStyle().setChatClickEvent(new ClickEvent(ClickEvent.Action.OPEN_FILE, file.getAbsolutePath()));
			link.getChatStyle().setUnderlined(Boolean.valueOf(true));
			return new ChatComponentTranslation("screenshot.success", new Object[] {link});
		}
		catch (Exception exception)
		{
			logger.warn((String)"Couldn\'t save screenshot", (Throwable)exception);
			return new ChatComponentTranslation("screenshot.failure", new Object[] {exception.getMessage()});
		}
	}

	/**
	 * Copies the current frame from OpenGL into pixelValues (reusing the buffers when they are big enough).
	 */
	private static void readPixels(int width, int height, Framebuffer buffer, boolean useFramebuffer)
	{
		int pixelCount = width * height;

		if (pixelBuffer == null || pixelBuffer.capacity() < pixelCount)
		{
			pixelBuffer = BufferUtils.createIntBuffer(pixelCount);
			pixelValues = new int[pixelCount];
		}

		GL11.glPixelStorei(GL11.GL_PACK_ALIGNMENT, 1);
		GL11.glPixelStorei(GL11.GL_UNPACK_ALIGNMENT, 1);
		pixelBuffer.clear();

		if (useFramebuffer)
		{
			GlStateManager.bindTexture(buffer.framebufferTexture);
			GL11.glGetTexImage(GL11.GL_TEXTURE_2D, 0, GL12.GL_BGRA, GL12.GL_UNSIGNED_INT_8_8_8_8_REV, (IntBuffer)pixelBuffer);
		}
		else
		{
			GL11.glReadPixels(0, 0, width, height, GL12.GL_BGRA, GL12.GL_UNSIGNED_INT_8_8_8_8_REV, (IntBuffer)pixelBuffer);
		}

		pixelBuffer.get(pixelValues);
		TextureUtil.processPixelValues(pixelValues, width, height);
	}

	/**
	 * Builds the image from pixelValues. A framebuffer texture can be larger than the visible area, so only the
	 * visible part is copied.
	 */
	private static BufferedImage toImage(int width, int height, Framebuffer buffer, boolean useFramebuffer)
	{
		if (!useFramebuffer)
		{
			BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
			image.setRGB(0, 0, width, height, pixelValues, 0, width);
			return image;
		}

		BufferedImage image = new BufferedImage(buffer.framebufferWidth, buffer.framebufferHeight, BufferedImage.TYPE_INT_RGB);
		int firstRow = buffer.framebufferTextureHeight - buffer.framebufferHeight;

		for (int row = firstRow; row < buffer.framebufferTextureHeight; ++row)
		{
			for (int column = 0; column < buffer.framebufferWidth; ++column)
			{
				image.setRGB(column, row - firstRow, pixelValues[row * buffer.framebufferTextureWidth + column]);
			}
		}

		return image;
	}

	/**
	 * Creates a unique PNG file in the given directory named by a timestamp.  Handles cases where the timestamp alone
	 * is not enough to create a uniquely named file, though it still might suffer from an unlikely race condition where
	 * the filename was unique when this method was called, but another process or thread created a file at the same
	 * path immediately after this method returned.
	 */
	private static File getTimestampedPNGFileForDirectory(File directory)
	{
		// SimpleDateFormat is not thread-safe, so a fresh one is used instead of a shared static instance.
		String timestamp = new SimpleDateFormat(FILE_NAME_PATTERN).format(new Date());
		int attempt = 1;

		while (true)
		{
			File file = new File(directory, timestamp + (attempt == 1 ? "" : "_" + attempt) + ".png");

			if (!file.exists())
			{
				return file;
			}

			++attempt;
		}
	}
}
