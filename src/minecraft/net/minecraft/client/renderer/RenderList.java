package net.minecraft.client.renderer;

import java.util.List;
import net.minecraft.client.renderer.chunk.ListedRenderChunk;
import net.minecraft.client.renderer.chunk.RenderChunk;
import net.minecraft.util.EnumWorldBlockLayer;
import org.lwjgl.opengl.GL11;

public class RenderList extends ChunkRenderContainer
{
	public void renderChunkLayer(EnumWorldBlockLayer layer)
	{
		if (this.initialized)
		{
			List<RenderChunk> chunks = this.renderChunks;

			for (int i = 0, size = chunks.size(); i < size; ++i)
			{
				RenderChunk renderchunk = chunks.get(i);
				ListedRenderChunk listedrenderchunk = (ListedRenderChunk)renderchunk;
				GlStateManager.pushMatrix();
				this.preRenderChunk(renderchunk);
				GL11.glCallList(listedrenderchunk.getDisplayList(layer, listedrenderchunk.getCompiledChunk()));
				GlStateManager.popMatrix();
			}

			GlStateManager.resetColor();
			this.renderChunks.clear();
		}
	}
}
