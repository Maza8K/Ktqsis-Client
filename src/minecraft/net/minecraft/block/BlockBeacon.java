package net.minecraft.block;

import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.stats.StatList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityBeacon;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumWorldBlockLayer;
import net.minecraft.util.HttpUtil;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;

public class BlockBeacon extends BlockContainer
{
	public BlockBeacon()
	{
		super(Material.glass, MapColor.diamondColor);
		this.setHardness(3.0F);
		this.setCreativeTab(CreativeTabs.tabMisc);
	}

	/**
	 * Returns a new instance of a block's tile entity class. Called on placing the block.
	 */
	public TileEntity createNewTileEntity(World worldIn, int meta)
	{
		return new TileEntityBeacon();
	}

	public boolean onBlockActivated(World worldIn, BlockPos pos, IBlockState state, EntityPlayer playerIn, EnumFacing side, float hitX, float hitY, float hitZ)
	{
		if (!worldIn.isRemote)
		{
			TileEntity tileentity = worldIn.getTileEntity(pos);

			if (tileentity instanceof TileEntityBeacon)
			{
				playerIn.displayGUIChest((TileEntityBeacon)tileentity);
				playerIn.triggerAchievement(StatList.field_181730_N);
			}
		}

		return true;
	}

	/**
	 * Used to determine ambient occlusion and culling when rebuilding chunks for render
	 */
	public boolean isOpaqueCube()
	{
		return false;
	}

	public boolean isFullCube()
	{
		return false;
	}

	/**
	 * The type of render function called. 3 for standard block models, 2 for TESR's, 1 for liquids, -1 is no render
	 */
	public int getRenderType()
	{
		return 3;
	}

	/**
	 * Called by ItemBlocks after a block is set in the world, to allow post-place logic
	 */
	public void onBlockPlacedBy(World worldIn, BlockPos pos, IBlockState state, EntityLivingBase placer, ItemStack stack)
	{
		super.onBlockPlacedBy(worldIn, pos, state, placer, stack);

		if (stack.hasDisplayName())
		{
			TileEntity tileentity = worldIn.getTileEntity(pos);

			if (tileentity instanceof TileEntityBeacon)
			{
				((TileEntityBeacon)tileentity).setName(stack.getDisplayName());
			}
		}
	}

	/**
	 * Called when a neighboring block changes.
	 */
	public void onNeighborBlockChange(World worldIn, BlockPos pos, IBlockState state, Block neighborBlock)
	{
		refreshBeacon(worldIn, pos, this);
	}

	public EnumWorldBlockLayer getBlockLayer()
	{
		return EnumWorldBlockLayer.CUTOUT;
	}

	/**
	 * Recomputes the beacon at the given position (if there is one) and notifies clients.
	 */
	private static void refreshBeacon(World world, BlockPos pos, Block beaconBlock)
	{
		TileEntity tileentity = world.getTileEntity(pos);

		if (tileentity instanceof TileEntityBeacon)
		{
			((TileEntityBeacon)tileentity).updateBeacon();
			world.addBlockEvent(pos, beaconBlock, 1, 0);
		}
	}

	/**
	 * Looks for beacons below a coloured glass block that can see the sky and refreshes them, off the main thread.
	 * Only server worlds have beacons to refresh, so any other world is ignored.
	 */
	public static void updateColorAsync(final World worldIn, final BlockPos glassPos)
	{
		if (!(worldIn instanceof WorldServer))
		{
			return;
		}

		final WorldServer worldServer = (WorldServer)worldIn;

		HttpUtil.field_180193_a.submit(new Runnable()
		{
			public void run()
			{
				scanForBeaconsBelow(worldServer, glassPos);
			}
		});
	}

	private static void scanForBeaconsBelow(final WorldServer world, BlockPos glassPos)
	{
		Chunk chunk = world.getChunkFromBlockCoords(glassPos);

		for (int y = glassPos.getY() - 1; y >= 0; --y)
		{
			final BlockPos candidate = new BlockPos(glassPos.getX(), y, glassPos.getZ());

			if (!chunk.canSeeSky(candidate))
			{
				break;
			}

			if (world.getBlockState(candidate).getBlock() == Blocks.beacon)
			{
				// Tile entity access must happen on the server thread.
				world.addScheduledTask(new Runnable()
				{
					public void run()
					{
						refreshBeacon(world, candidate, Blocks.beacon);
					}
				});
			}
		}
	}
}