package ktqsis.utils;

import java.util.BitSet;
import java.util.EnumSet;
import java.util.Set;

import net.minecraft.client.renderer.chunk.SetVisibility;
import net.minecraft.util.EnumFacing;

public final class VisFlood
{
	private static final int B_DOWN = 1 << EnumFacing.DOWN.getIndex();
	private static final int B_UP = 1 << EnumFacing.UP.getIndex();
	private static final int B_NORTH = 1 << EnumFacing.NORTH.getIndex();
	private static final int B_SOUTH = 1 << EnumFacing.SOUTH.getIndex();
	private static final int B_WEST = 1 << EnumFacing.WEST.getIndex();
	private static final int B_EAST = 1 << EnumFacing.EAST.getIndex();
	private static final int ALL = 63;

	private static final int[] BOUNDARY = new int[1352];
	@SuppressWarnings("unchecked")
	private static final Set<EnumFacing>[] SETS = new Set[64];

	private static final ThreadLocal<int[]> STACK = new ThreadLocal<int[]>()
	{
		@Override
		protected int[] initialValue()
		{
			return new int[4096];
		}
	};

	static
	{
		int n = 0;

		for (int x = 0; x < 16; ++x)
			for (int y = 0; y < 16; ++y)
				for (int z = 0; z < 16; ++z)
					if (x == 0 || x == 15 || y == 0 || y == 15 || z == 0 || z == 15)
						BOUNDARY[n++] = x | y << 8 | z << 4;

		final EnumFacing[] faces = EnumFacing.values();

		for (int m = 0; m < 64; ++m)
		{
			final Set<EnumFacing> set = EnumSet.noneOf(EnumFacing.class);

			for (final EnumFacing f : faces)
				if ((m >> f.getIndex() & 1) != 0)
					set.add(f);

			SETS[m] = set;
		}
	}

	private VisFlood() {}

	/** Equivalente a la parte "else" de VisGraph.computeVisibility, con salida anticipada al tocar las 6 caras. */
	public static void fill(final BitSet opaque, final SetVisibility out)
	{
		final long[] vis = new long[64];
		final long[] src = opaque.toLongArray();
		System.arraycopy(src, 0, vis, 0, Math.min(src.length, 64));
		final int[] stack = STACK.get();

		for (int bi = 0; bi < BOUNDARY.length; ++bi)
		{
			final int s = BOUNDARY[bi];

			if ((vis[s >> 6] >>> (s & 63) & 1L) != 0L)
				continue;

			final int mask = flood(vis, stack, s);
			out.setManyVisible(SETS[mask]);

			if (mask == ALL)
				return;
		}
	}

	private static int flood(final long[] vis, final int[] stack, final int start)
	{
		int sp = 0;
		int mask = 0;
		stack[sp++] = start;
		vis[start >> 6] |= 1L << (start & 63);

		while (sp > 0)
		{
			final int i = stack[--sp];
			final int x = i & 15;
			final int z = i >> 4 & 15;
			final int y = i >> 8 & 15;

			if (x == 0) mask |= B_WEST; else if (x == 15) mask |= B_EAST;
			if (y == 0) mask |= B_DOWN; else if (y == 15) mask |= B_UP;
			if (z == 0) mask |= B_NORTH; else if (z == 15) mask |= B_SOUTH;

			if (mask == ALL)
				return ALL;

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