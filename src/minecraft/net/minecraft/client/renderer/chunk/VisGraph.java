package net.minecraft.client.renderer.chunk;

import java.util.EnumSet;
import java.util.Set;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;

/**
 * Computes which faces of a 16x16x16 chunk section can "see" each other through non-opaque blocks.
 * Block index layout: x in bits 0-3, z in bits 4-7, y in bits 8-11.
 */
public class VisGraph
{
	private static final int TOTAL_BLOCKS = 4096;

	/** Below this many opaque blocks the section cannot possibly block visibility. */
	private static final int MIN_OPAQUE_BLOCKS_TO_OCCLUDE = 256;

	private static final int B_DOWN = 1 << EnumFacing.DOWN.getIndex();
	private static final int B_UP = 1 << EnumFacing.UP.getIndex();
	private static final int B_NORTH = 1 << EnumFacing.NORTH.getIndex();
	private static final int B_SOUTH = 1 << EnumFacing.SOUTH.getIndex();
	private static final int B_WEST = 1 << EnumFacing.WEST.getIndex();
	private static final int B_EAST = 1 << EnumFacing.EAST.getIndex();
	private static final int ALL = 63;

	/** Indices of every block on the outer shell of the section (16^3 - 14^3 = 1352). */
	private static final int[] EDGE_INDICES = new int[1352];

	/** Cara-mask (0..63) -> conjunto de caras, precalculado. Solo lectura. */
	private static final EnumSet<EnumFacing>[] FACE_SETS = new EnumSet[64];

	private static final ThreadLocal<int[]> STACK = new ThreadLocal<int[]>()
	{
		protected int[] initialValue()
		{
			return new int[TOTAL_BLOCKS];
		}
	};

	static
	{
		int n = 0;

		for (int x = 0; x < 16; ++x)
		{
			for (int y = 0; y < 16; ++y)
			{
				for (int z = 0; z < 16; ++z)
				{
					if (x == 0 || x == 15 || y == 0 || y == 15 || z == 0 || z == 15)
					{
						EDGE_INDICES[n++] = x | y << 8 | z << 4;
					}
				}
			}
		}

		EnumFacing[] faces = EnumFacing.values();

		for (int m = 0; m < 64; ++m)
		{
			EnumSet<EnumFacing> set = EnumSet.<EnumFacing>noneOf(EnumFacing.class);

			for (EnumFacing f : faces)
			{
				if ((m >> f.getIndex() & 1) != 0)
				{
					set.add(f);
				}
			}

			FACE_SETS[m] = set;
		}
	}

	/** Bloques opacos (4096 bits). */
	private final long[] opaque = new long[64];
	private int freeBlocks = TOTAL_BLOCKS;

	/**
	 * Marks the block at the given position as opaque.
	 */
	public void markOpaque(BlockPos pos)
	{
		int index = getIndex(pos);

		if ((this.opaque[index >> 6] & 1L << (index & 63)) == 0L)
		{
			this.opaque[index >> 6] |= 1L << (index & 63);
			--this.freeBlocks;
		}
	}

	/** @deprecated use {@link #markOpaque(BlockPos)}; kept because other classes still call the old name. */
	@Deprecated
	public void func_178606_a(BlockPos pos)
	{
		this.markOpaque(pos);
	}

	private static int getIndex(BlockPos pos)
	{
		return (pos.getX() & 15) | (pos.getY() & 15) << 8 | (pos.getZ() & 15) << 4;
	}

	public SetVisibility computeVisibility()
	{
		SetVisibility visibility = new SetVisibility();

		if (TOTAL_BLOCKS - this.freeBlocks < MIN_OPAQUE_BLOCKS_TO_OCCLUDE)
		{
			visibility.setAllVisible(true);
		}
		else if (this.freeBlocks == 0)
		{
			visibility.setAllVisible(false);
		}
		else
		{
			long[] vis = this.opaque.clone();
			int[] stack = STACK.get();

			for (int s : EDGE_INDICES)
			{
				if ((vis[s >> 6] & 1L << (s & 63)) != 0L)
				{
					continue;
				}

				int mask = flood(vis, stack, s);
				visibility.setManyVisible(FACE_SETS[mask]);

				// Ya se tocan las 6 caras: ninguna otra region puede aportar mas.
				if (mask == ALL)
				{
					break;
				}
			}
		}

		return visibility;
	}

	/**
	 * Returns the section faces reachable from the given position through non-opaque blocks.
	 */
	public Set<EnumFacing> getConnectedFaces(BlockPos pos)
	{
		return EnumSet.copyOf(FACE_SETS[flood(this.opaque.clone(), STACK.get(), getIndex(pos))]);
	}

	/** @deprecated use {@link #getConnectedFaces(BlockPos)}; kept because other classes still call the old name. */
	@Deprecated
	public Set<EnumFacing> func_178609_b(BlockPos pos)
	{
		return this.getConnectedFaces(pos);
	}

	/** Flood fill con pila int[] y bitset long[]; devuelve la mascara de caras tocadas (corta al llegar a las 6). */
	private static int flood(long[] vis, int[] stack, int start)
	{
		int sp = 0;
		int mask = 0;
		stack[sp++] = start;
		vis[start >> 6] |= 1L << (start & 63);

		while (sp > 0)
		{
			int i = stack[--sp];
			int x = i & 15;
			int z = i >> 4 & 15;
			int y = i >> 8 & 15;

			if (x == 0) mask |= B_WEST; else if (x == 15) mask |= B_EAST;
			if (y == 0) mask |= B_DOWN; else if (y == 15) mask |= B_UP;
			if (z == 0) mask |= B_NORTH; else if (z == 15) mask |= B_SOUTH;

			if (mask == ALL)
			{
				return ALL;
			}

			int n;

			if (x > 0)
			{
				n = i - 1;
				if ((vis[n >> 6] & 1L << (n & 63)) == 0L) { vis[n >> 6] |= 1L << (n & 63); stack[sp++] = n; }
			}

			if (x < 15)
			{
				n = i + 1;
				if ((vis[n >> 6] & 1L << (n & 63)) == 0L) { vis[n >> 6] |= 1L << (n & 63); stack[sp++] = n; }
			}

			if (z > 0)
			{
				n = i - 16;
				if ((vis[n >> 6] & 1L << (n & 63)) == 0L) { vis[n >> 6] |= 1L << (n & 63); stack[sp++] = n; }
			}

			if (z < 15)
			{
				n = i + 16;
				if ((vis[n >> 6] & 1L << (n & 63)) == 0L) { vis[n >> 6] |= 1L << (n & 63); stack[sp++] = n; }
			}

			if (y > 0)
			{
				n = i - 256;
				if ((vis[n >> 6] & 1L << (n & 63)) == 0L) { vis[n >> 6] |= 1L << (n & 63); stack[sp++] = n; }
			}

			if (y < 15)
			{
				n = i + 256;
				if ((vis[n >> 6] & 1L << (n & 63)) == 0L) { vis[n >> 6] |= 1L << (n & 63); stack[sp++] = n; }
			}
		}

		return mask;
	}
}