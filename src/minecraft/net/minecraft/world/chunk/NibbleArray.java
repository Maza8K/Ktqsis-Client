package net.minecraft.world.chunk;

public class NibbleArray
{
	/**
	 * Byte array of data stored in this holder. Possibly a light map or some chunk data. Data is accessed in 4-bit
	 * pieces.
	 */
	private final byte[] data;

	public NibbleArray()
	{
		this.data = new byte[2048];
	}

	public NibbleArray(byte[] storageArray)
	{
		this.data = storageArray;

		if (storageArray.length != 2048)
		{
			throw new IllegalArgumentException("ChunkNibbleArrays should be 2048 bytes not: " + storageArray.length);
		}
	}

	/**
	 * Returns the nibble of data corresponding to the passed in x, y, z. y is at most 6 bits, z is at most 4.
	 */
	public int get(int x, int y, int z)
	{
		return this.getFromIndex(y << 8 | z << 4 | x);
	}

	/**
	 * Arguments are x, y, z, val. Sets the nibble of data at y << 8 | z << 4 | x to val.
	 */
	public void set(int x, int y, int z, int value)
	{
		this.setIndex(y << 8 | z << 4 | x, value);
	}

	public int getFromIndex(int index)
	{
		int packed = this.data[index >> 1];
		return (index & 1) == 0 ? packed & 15 : packed >> 4 & 15;
	}

	public void setIndex(int index, int value)
	{
		int slot = index >> 1;
		int packed = this.data[slot];

		if ((index & 1) == 0)
		{
			this.data[slot] = (byte)(packed & 240 | value & 15);
		}
		else
		{
			this.data[slot] = (byte)(packed & 15 | (value & 15) << 4);
		}
	}

	public byte[] getData()
	{
		return this.data;
	}
}