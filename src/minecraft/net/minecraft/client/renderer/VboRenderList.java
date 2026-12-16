package net.minecraft.client.renderer;

import java.util.List;
import net.minecraft.client.renderer.chunk.RenderChunk;
import net.minecraft.client.renderer.vertex.VertexBuffer;
import net.minecraft.util.EnumWorldBlockLayer;
import org.lwjgl.opengl.GL11;

public class VboRenderList extends ChunkRenderContainer
{
	public void renderChunkLayer(EnumWorldBlockLayer layer)
	{
		if (this.initialized)
		{
			int layerIndex = layer.ordinal();
			List<RenderChunk> chunks = this.renderChunks;
			boolean lightmapUnitActive = false;

			for (int i = 0, size = chunks.size(); i < size; ++i)
			{
				RenderChunk renderchunk = chunks.get(i);
				VertexBuffer vertexbuffer = renderchunk.getVertexBufferByLayer(layerIndex);
				GlStateManager.pushMatrix();
				this.preRenderChunk(renderchunk);
				renderchunk.multModelviewMatrix();
				vertexbuffer.bindBuffer();
				lightmapUnitActive = this.setupArrayPointers(lightmapUnitActive);
				vertexbuffer.drawArrays(7);
				GlStateManager.popMatrix();
			}

			if (lightmapUnitActive)
			{
				OpenGlHelper.setClientActiveTexture(OpenGlHelper.defaultTexUnit);
			}

			OpenGlHelper.glBindBuffer(OpenGlHelper.GL_ARRAY_BUFFER, 0);
			GlStateManager.resetColor();
			this.renderChunks.clear();
		}
	}

	/**
	 * Points the vertex arrays at the currently bound buffer. The client texture unit is switched once per chunk
	 * instead of twice: the order alternates, so the unit left active by one chunk is the first one used by the
	 * next. Takes and returns whether the lightmap unit is the active one; the caller restores the default unit.
	 */
	private boolean setupArrayPointers(boolean lightmapUnitActive)
	{
		if (lightmapUnitActive)
		{
			GL11.glTexCoordPointer(2, GL11.GL_SHORT, 28, 24L);
			OpenGlHelper.setClientActiveTexture(OpenGlHelper.defaultTexUnit);
			this.setupBlockPointers();
			return false;
		}
		else
		{
			this.setupBlockPointers();
			OpenGlHelper.setClientActiveTexture(OpenGlHelper.lightmapTexUnit);
			GL11.glTexCoordPointer(2, GL11.GL_SHORT, 28, 24L);
			return true;
		}
	}

	/** Position, colour and block texture coordinates (default texture unit). */
	private void setupBlockPointers()
	{
		GL11.glVertexPointer(3, GL11.GL_FLOAT, 28, 0L);
		GL11.glColorPointer(4, GL11.GL_UNSIGNED_BYTE, 28, 12L);
		GL11.glTexCoordPointer(2, GL11.GL_FLOAT, 28, 16L);
	}
}