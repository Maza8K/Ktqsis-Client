package net.minecraft.client.renderer;

import java.util.Arrays;
import net.minecraft.client.renderer.chunk.IRenderChunkFactory;
import net.minecraft.client.renderer.chunk.RenderChunk;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

public class ViewFrustum
{
	protected final RenderGlobal renderGlobal;
	protected final World world;
	protected int countChunksY;
	protected int countChunksX;
	protected int countChunksZ;
	public RenderChunk[] renderChunks;

	/** Ultimo origen aplicado por columna X / Z, y columnas cambiadas en la llamada actual. */
	private int[] colX;
	private int[] colZ;
	private boolean[] chgX;
	private boolean[] chgZ;

	public ViewFrustum(World worldIn, int renderDistanceChunks, RenderGlobal p_i46246_3_, IRenderChunkFactory renderChunkFactory)
	{
		this.renderGlobal = p_i46246_3_;
		this.world = worldIn;
		this.setCountChunksXYZ(renderDistanceChunks);
		this.createRenderChunks(renderChunkFactory);
	}

	protected void createRenderChunks(IRenderChunkFactory renderChunkFactory)
	{
		int i = this.countChunksX * this.countChunksY * this.countChunksZ;
		this.renderChunks = new RenderChunk[i];
		int j = 0;

		for (int k = 0; k < this.countChunksX; ++k)
		{
			for (int l = 0; l < this.countChunksY; ++l)
			{
				for (int i1 = 0; i1 < this.countChunksZ; ++i1)
				{
					int j1 = (i1 * this.countChunksY + l) * this.countChunksX + k;
					BlockPos blockpos = new BlockPos(k * 16, l * 16, i1 * 16);
					this.renderChunks[j1] = renderChunkFactory.makeRenderChunk(this.world, this.renderGlobal, blockpos, j++);
				}
			}
		}
	}

	public void deleteGlResources()
	{
		for (RenderChunk renderchunk : this.renderChunks)
		{
			renderchunk.deleteGlResources();
		}
	}

	protected void setCountChunksXYZ(int renderDistanceChunks)
	{
		int i = renderDistanceChunks * 2 + 1;
		this.countChunksX = i;
		this.countChunksY = 16;
		this.countChunksZ = i;
	}

	private static int axis(int origin, int span, int index)
	{
		int i = index * 16;
		int j = i - origin + span / 2;

		if (j < 0)
		{
			j -= span - 1;
		}

		return i - j / span * span;
	}

	/**
	 * X/Z se calculan una vez por columna (O(X+Z)), se comparan con la llamada anterior y solo se visitan
	 * las celdas de las columnas que cambiaron.
	 */
	public void updateChunkPositions(double viewEntityX, double viewEntityZ)
	{
		int cx = this.countChunksX;
		int cy = this.countChunksY;
		int cz = this.countChunksZ;
		int originX = MathHelper.floor_double(viewEntityX) - 8;
		int originZ = MathHelper.floor_double(viewEntityZ) - 8;
		int spanX = cx * 16;
		int spanZ = cz * 16;

		if (this.colX == null || this.colX.length != cx)
		{
			this.colX = new int[cx];
			this.chgX = new boolean[cx];
			Arrays.fill(this.colX, Integer.MIN_VALUE);
		}

		if (this.colZ == null || this.colZ.length != cz)
		{
			this.colZ = new int[cz];
			this.chgZ = new boolean[cz];
			Arrays.fill(this.colZ, Integer.MIN_VALUE);
		}

		int[] cX = this.colX;
		int[] cZ = this.colZ;
		boolean[] gX = this.chgX;
		boolean[] gZ = this.chgZ;
		boolean any = false;

		for (int l = 0; l < cx; ++l)
		{
			int v = axis(originX, spanX, l);
			gX[l] = v != cX[l];
			cX[l] = v;
			any |= gX[l];
		}

		for (int j = 0; j < cz; ++j)
		{
			int v = axis(originZ, spanZ, j);
			gZ[j] = v != cZ[j];
			cZ[j] = v;
			any |= gZ[j];
		}

		if (!any)
		{
			return;
		}

		RenderChunk[] chunks = this.renderChunks;

		for (int l = 0; l < cx; ++l)
		{
			boolean xChanged = gX[l];
			int px = cX[l];

			for (int j = 0; j < cz; ++j)
			{
				if (!xChanged && !gZ[j])
				{
					continue;
				}

				int pz = cZ[j];

				for (int l1 = 0; l1 < cy; ++l1)
				{
					int py = l1 * 16;
					RenderChunk rc = chunks[(j * cy + l1) * cx + l];
					BlockPos cur = rc.getPosition();

					if (cur == null || cur.getX() != px || cur.getY() != py || cur.getZ() != pz)
					{
						rc.setPosition(new BlockPos(px, py, pz));
					}
				}
			}
		}
	}

	/** Limita cada rango a "count" posiciones por eje (las vueltas extra por el modulo marcaban lo mismo). */
	public void markBlocksForUpdate(int fromX, int fromY, int fromZ, int toX, int toY, int toZ)
	{
		int cx = this.countChunksX;
		int cy = this.countChunksY;
		int cz = this.countChunksZ;
		int x0 = fromX >> 4;
		int y0 = fromY >> 4;
		int z0 = fromZ >> 4;
		int x1 = Math.min(toX >> 4, x0 + cx - 1);
		int y1 = Math.min(toY >> 4, y0 + cy - 1);
		int z1 = Math.min(toZ >> 4, z0 + cz - 1);
		RenderChunk[] chunks = this.renderChunks;

		for (int x = x0; x <= x1; ++x)
		{
			int ix = x % cx;

			if (ix < 0)
			{
				ix += cx;
			}

			for (int y = y0; y <= y1; ++y)
			{
				int iy = y % cy;

				if (iy < 0)
				{
					iy += cy;
				}

				for (int z = z0; z <= z1; ++z)
				{
					int iz = z % cz;

					if (iz < 0)
					{
						iz += cz;
					}

					chunks[(iz * cy + iy) * cx + ix].setNeedsUpdate(true);
				}
			}
		}
	}

	public RenderChunk getRenderChunk(BlockPos pos)
	{
		int j = pos.getY() >> 4;

		if (j < 0 || j >= this.countChunksY)
		{
			return null;
		}

		int i = (pos.getX() >> 4) % this.countChunksX;
		int k = (pos.getZ() >> 4) % this.countChunksZ;

		if (i < 0)
		{
			i += this.countChunksX;
		}

		if (k < 0)
		{
			k += this.countChunksZ;
		}

		return this.renderChunks[(k * this.countChunksY + j) * this.countChunksX + i];
	}
}