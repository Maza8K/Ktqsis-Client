package net.minecraft.client.renderer;

import net.minecraft.block.BlockLiquid;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.MathHelper;
import net.minecraft.world.IBlockAccess;

public class BlockFluidRenderer
{
	private static final float NO_FLOW = -999.0F;
	/** Evita z-fighting entre caras del fluido y bloques vecinos. */
	private static final float EPS = 0.001F;
	private static final float SHADE_BOTTOM = 0.5F;
	private static final float SHADE_NS = 0.8F;
	private static final float SHADE_EW = 0.6F;

	private TextureAtlasSprite[] atlasSpritesLava = new TextureAtlasSprite[2];
	private TextureAtlasSprite[] atlasSpritesWater = new TextureAtlasSprite[2];

	public BlockFluidRenderer()
	{
		this.initAtlasSprites();
	}

	protected void initAtlasSprites()
	{
		TextureMap texturemap = Minecraft.getMinecraft().getTextureMapBlocks();
		this.atlasSpritesLava[0] = texturemap.getAtlasSprite("minecraft:blocks/lava_still");
		this.atlasSpritesLava[1] = texturemap.getAtlasSprite("minecraft:blocks/lava_flow");
		this.atlasSpritesWater[0] = texturemap.getAtlasSprite("minecraft:blocks/water_still");
		this.atlasSpritesWater[1] = texturemap.getAtlasSprite("minecraft:blocks/water_flow");
	}

	public boolean renderFluid(IBlockAccess world, IBlockState state, BlockPos pos, WorldRenderer wr)
	{
		BlockLiquid liquid = (BlockLiquid) state.getBlock();
		liquid.setBlockBoundsBasedOnState(world, pos);

		Material mat = liquid.getMaterial();
		TextureAtlasSprite[] sprites = mat == Material.lava ? this.atlasSpritesLava : this.atlasSpritesWater;

		int col = liquid.colorMultiplier(world, pos);
		float cr = (col >> 16 & 255) / 255.0F;
		float cg = (col >> 8 & 255) / 255.0F;
		float cb = (col & 255) / 255.0F;

		int ix = pos.getX();
		int iy = pos.getY();
		int iz = pos.getZ();
		// Una sola asignacion por bloque (hilos de chunk distintos: no compartir).
		BlockPos.MutableBlockPos mp = new BlockPos.MutableBlockPos();

		boolean top = liquid.shouldSideBeRendered(world, mp.set(ix, iy + 1, iz), EnumFacing.UP);
		boolean bottom = liquid.shouldSideBeRendered(world, mp.set(ix, iy - 1, iz), EnumFacing.DOWN);
		boolean sN = liquid.shouldSideBeRendered(world, mp.set(ix, iy, iz - 1), EnumFacing.NORTH);
		boolean sS = liquid.shouldSideBeRendered(world, mp.set(ix, iy, iz + 1), EnumFacing.SOUTH);
		boolean sW = liquid.shouldSideBeRendered(world, mp.set(ix - 1, iy, iz), EnumFacing.WEST);
		boolean sE = liquid.shouldSideBeRendered(world, mp.set(ix + 1, iy, iz), EnumFacing.EAST);

		if (!top && !bottom && !sN && !sS && !sW && !sE)
		{
			return false;
		}

		// Las alturas solo se calculan si alguna cara las usa (todas menos el fondo).
		float hNW = 0.0F, hSW = 0.0F, hSE = 0.0F, hNE = 0.0F;

		if (top || sN || sS || sW || sE)
		{
			hNW = fluidHeight(world, ix, iy, iz, mat, mp);
			hSW = fluidHeight(world, ix, iy, iz + 1, mat, mp);
			hSE = fluidHeight(world, ix + 1, iy, iz + 1, mat, mp);
			hNE = fluidHeight(world, ix + 1, iy, iz, mat, mp);
		}

		double bx = ix;
		double by = iy;
		double bz = iz;
		boolean rendered = false;

		if (top)
		{
			rendered = true;
			float flow = (float) BlockLiquid.getFlowDirection(world, pos, mat);
			boolean flowing = flow > NO_FLOW;
			TextureAtlasSprite spr = sprites[flowing ? 1 : 0];

			double ynw = by + hNW - EPS;
			double ysw = by + hSW - EPS;
			double yse = by + hSE - EPS;
			double yne = by + hNE - EPS;

			float u0, u1, u2, u3, v0, v1, v2, v3;

			if (!flowing)
			{
				u0 = spr.getInterpolatedU(0.0D);
				v0 = spr.getInterpolatedV(0.0D);
				u1 = u0;
				v1 = spr.getInterpolatedV(16.0D);
				u2 = spr.getInterpolatedU(16.0D);
				v2 = v1;
				u3 = u2;
				v3 = v0;
			}
			else
			{
				float s = MathHelper.sin(flow) * 0.25F;
				float c = MathHelper.cos(flow) * 0.25F;
				u0 = spr.getInterpolatedU(8.0F + (-c - s) * 16.0F);
				v0 = spr.getInterpolatedV(8.0F + (-c + s) * 16.0F);
				u1 = spr.getInterpolatedU(8.0F + (-c + s) * 16.0F);
				v1 = spr.getInterpolatedV(8.0F + (c + s) * 16.0F);
				u2 = spr.getInterpolatedU(8.0F + (c + s) * 16.0F);
				v2 = spr.getInterpolatedV(8.0F + (c - s) * 16.0F);
				u3 = spr.getInterpolatedU(8.0F + (c - s) * 16.0F);
				v3 = spr.getInterpolatedV(8.0F + (-c - s) * 16.0F);
			}

			int br = liquid.getMixedBrightnessForBlock(world, pos);
			int sky = br >> 16 & 65535;
			int blk = br & 65535;

			wr.pos(bx, ynw, bz).color(cr, cg, cb, 1.0F).tex(u0, v0).lightmap(sky, blk).endVertex();
			wr.pos(bx, ysw, bz + 1.0D).color(cr, cg, cb, 1.0F).tex(u1, v1).lightmap(sky, blk).endVertex();
			wr.pos(bx + 1.0D, yse, bz + 1.0D).color(cr, cg, cb, 1.0F).tex(u2, v2).lightmap(sky, blk).endVertex();
			wr.pos(bx + 1.0D, yne, bz).color(cr, cg, cb, 1.0F).tex(u3, v3).lightmap(sky, blk).endVertex();

			if (liquid.shouldRenderSides(world, mp.set(ix, iy + 1, iz)))
			{
				wr.pos(bx, ynw, bz).color(cr, cg, cb, 1.0F).tex(u0, v0).lightmap(sky, blk).endVertex();
				wr.pos(bx + 1.0D, yne, bz).color(cr, cg, cb, 1.0F).tex(u3, v3).lightmap(sky, blk).endVertex();
				wr.pos(bx + 1.0D, yse, bz + 1.0D).color(cr, cg, cb, 1.0F).tex(u2, v2).lightmap(sky, blk).endVertex();
				wr.pos(bx, ysw, bz + 1.0D).color(cr, cg, cb, 1.0F).tex(u1, v1).lightmap(sky, blk).endVertex();
			}
		}

		if (bottom)
		{
			rendered = true;
			TextureAtlasSprite still = sprites[0];
			float minU = still.getMinU();
			float maxU = still.getMaxU();
			float minV = still.getMinV();
			float maxV = still.getMaxV();

			int br = liquid.getMixedBrightnessForBlock(world, mp.set(ix, iy - 1, iz));
			int sky = br >> 16 & 65535;
			int blk = br & 65535;
			// Fix vanilla: la cara inferior ignoraba el tinte del bioma.
			float r = SHADE_BOTTOM * cr;
			float g = SHADE_BOTTOM * cg;
			float b = SHADE_BOTTOM * cb;

			wr.pos(bx, by, bz + 1.0D).color(r, g, b, 1.0F).tex(minU, maxV).lightmap(sky, blk).endVertex();
			wr.pos(bx, by, bz).color(r, g, b, 1.0F).tex(minU, minV).lightmap(sky, blk).endVertex();
			wr.pos(bx + 1.0D, by, bz).color(r, g, b, 1.0F).tex(maxU, minV).lightmap(sky, blk).endVertex();
			wr.pos(bx + 1.0D, by, bz + 1.0D).color(r, g, b, 1.0F).tex(maxU, maxV).lightmap(sky, blk).endVertex();
		}

		if (sN || sS || sW || sE)
		{
			TextureAtlasSprite flowSpr = sprites[1];
			float uL = flowSpr.getInterpolatedU(0.0D);
			float uR = flowSpr.getInterpolatedU(8.0D);
			float vB = flowSpr.getInterpolatedV(8.0D);

			for (int side = 0; side < 4; ++side)
			{
				if (!(side == 0 ? sN : side == 1 ? sS : side == 2 ? sW : sE))
				{
					continue;
				}

				rendered = true;
				float hA, hB;
				double x0, z0, x1, z1;
				int nx, nz;

				switch (side)
				{
					case 0:
						hA = hNW; hB = hNE;
						x0 = bx; x1 = bx + 1.0D;
						z0 = z1 = bz + EPS;
						nx = 0; nz = -1;
						break;
					case 1:
						hA = hSE; hB = hSW;
						x0 = bx + 1.0D; x1 = bx;
						z0 = z1 = bz + 1.0D - EPS;
						nx = 0; nz = 1;
						break;
					case 2:
						hA = hSW; hB = hNW;
						x0 = x1 = bx + EPS;
						z0 = bz + 1.0D; z1 = bz;
						nx = -1; nz = 0;
						break;
					default:
						hA = hNE; hB = hSE;
						x0 = x1 = bx + 1.0D - EPS;
						z0 = bz; z1 = bz + 1.0D;
						nx = 1; nz = 0;
						break;
				}

				float vA = flowSpr.getInterpolatedV((1.0F - hA) * 8.0F);
				float vT = flowSpr.getInterpolatedV((1.0F - hB) * 8.0F);

				int br = liquid.getMixedBrightnessForBlock(world, mp.set(ix + nx, iy, iz + nz));
				int sky = br >> 16 & 65535;
				int blk = br & 65535;

				float shade = side < 2 ? SHADE_NS : SHADE_EW;
				float r = shade * cr;
				float g = shade * cg;
				float b = shade * cb;

				double yA = by + hA;
				double yB = by + hB;

				wr.pos(x0, yA, z0).color(r, g, b, 1.0F).tex(uL, vA).lightmap(sky, blk).endVertex();
				wr.pos(x1, yB, z1).color(r, g, b, 1.0F).tex(uR, vT).lightmap(sky, blk).endVertex();
				wr.pos(x1, by, z1).color(r, g, b, 1.0F).tex(uR, vB).lightmap(sky, blk).endVertex();
				wr.pos(x0, by, z0).color(r, g, b, 1.0F).tex(uL, vB).lightmap(sky, blk).endVertex();
				wr.pos(x0, by, z0).color(r, g, b, 1.0F).tex(uL, vB).lightmap(sky, blk).endVertex();
				wr.pos(x1, by, z1).color(r, g, b, 1.0F).tex(uR, vB).lightmap(sky, blk).endVertex();
				wr.pos(x1, yB, z1).color(r, g, b, 1.0F).tex(uR, vT).lightmap(sky, blk).endVertex();
				wr.pos(x0, yA, z0).color(r, g, b, 1.0F).tex(uL, vA).lightmap(sky, blk).endVertex();
			}
		}

		return rendered;
	}

	private float getFluidHeight(IBlockAccess world, BlockPos pos, Material mat)
	{
		return fluidHeight(world, pos.getX(), pos.getY(), pos.getZ(), mat, new BlockPos.MutableBlockPos());
	}

	private static float fluidHeight(IBlockAccess world, int px, int py, int pz, Material mat, BlockPos.MutableBlockPos p)
	{
		float sum = 0.0F;
		int w = 0;

		for (int c = 0; c < 4; ++c)
		{
			int x = px - (c & 1);
			int z = pz - (c >> 1 & 1);

			if (world.getBlockState(p.set(x, py + 1, z)).getBlock().getMaterial() == mat)
			{
				return 1.0F;
			}

			IBlockState s = world.getBlockState(p.set(x, py, z));
			Material m = s.getBlock().getMaterial();

			if (m == mat)
			{
				int level = ((Integer) s.getValue(BlockLiquid.LEVEL)).intValue();

				if (level >= 8 || level == 0)
				{
					sum += BlockLiquid.getLiquidHeightPercent(level) * 10.0F;
					w += 10;
				}

				sum += BlockLiquid.getLiquidHeightPercent(level);
				++w;
			}
			else if (!m.isSolid())
			{
				sum += 1.0F;
				++w;
			}
		}

		// Fix vanilla: division por cero (NaN) si no hay muestras.
		return w == 0 ? 1.0F : 1.0F - sum / (float) w;
	}
}