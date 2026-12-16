package net.minecraft.client.renderer;

import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.BlockPos;
import net.minecraft.world.ChunkCache;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;

public class RegionRenderCache extends ChunkCache
{
	private static final IBlockState DEFAULT_STATE = Blocks.air.getDefaultState();

	/** The cached region is 20 x 20 x 20 blocks (a 16 block chunk section plus a 2 block border). */
	private static final int REGION_BLOCKS = 8000;

	private final int originX;
	private final int originY;
	private final int originZ;

	/** Combined light + 1 for each block, 0 meaning "not computed yet" (so no Arrays.fill is needed). */
	private final int[] combinedLights = new int[REGION_BLOCKS];
	private final IBlockState[] blockStates = new IBlockState[REGION_BLOCKS];

	public RegionRenderCache(World worldIn, BlockPos posFromIn, BlockPos posToIn, int subIn)
	{
		super(worldIn, posFromIn, posToIn, subIn);
		this.originX = posFromIn.getX() - subIn;
		this.originY = posFromIn.getY() - subIn;
		this.originZ = posFromIn.getZ() - subIn;
	}

	public TileEntity getTileEntity(BlockPos pos)
	{
		int i = (pos.getX() >> 4) - this.chunkX;
		int j = (pos.getZ() >> 4) - this.chunkZ;
		return this.chunkArray[i][j].getTileEntity(pos, Chunk.EnumCreateEntityType.QUEUED);
	}

	public int getCombinedLight(BlockPos pos, int lightValue)
	{
		int index = this.getPositionIndex(pos);
		int cached = this.combinedLights[index];

		if (cached == 0)
		{
			cached = super.getCombinedLight(pos, lightValue) + 1;
			this.combinedLights[index] = cached;
		}

		return cached - 1;
	}

	public IBlockState getBlockState(BlockPos pos)
	{
		int index = this.getPositionIndex(pos);
		IBlockState iblockstate = this.blockStates[index];

		if (iblockstate == null)
		{
			iblockstate = this.getBlockStateRaw(pos);
			this.blockStates[index] = iblockstate;
		}

		return iblockstate;
	}

	private IBlockState getBlockStateRaw(BlockPos pos)
	{
		int y = pos.getY();

		if (y >= 0 && y < 256)
		{
			int i = (pos.getX() >> 4) - this.chunkX;
			int j = (pos.getZ() >> 4) - this.chunkZ;
			return this.chunkArray[i][j].getBlockState(pos);
		}
		else
		{
			return DEFAULT_STATE;
		}
	}

	private int getPositionIndex(BlockPos pos)
	{
		int i = pos.getX() - this.originX;
		int j = pos.getY() - this.originY;
		int k = pos.getZ() - this.originZ;
		return i * 400 + k * 20 + j;
	}
}
