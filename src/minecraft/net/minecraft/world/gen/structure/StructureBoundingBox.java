package net.minecraft.world.gen.structure;

import com.google.common.base.Objects;
import net.minecraft.nbt.NBTTagIntArray;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.Vec3i;

public class StructureBoundingBox
{
	/** The first x coordinate of a bounding box. */
	public int minX;

	/** The first y coordinate of a bounding box. */
	public int minY;

	/** The first z coordinate of a bounding box. */
	public int minZ;

	/** The second x coordinate of a bounding box. */
	public int maxX;

	/** The second y coordinate of a bounding box. */
	public int maxY;

	/** The second z coordinate of a bounding box. */
	public int maxZ;

	public StructureBoundingBox()
	{
	}

	public StructureBoundingBox(int[] coords)
	{
		if (coords.length == 6)
		{
			this.minX = coords[0];
			this.minY = coords[1];
			this.minZ = coords[2];
			this.maxX = coords[3];
			this.maxY = coords[4];
			this.maxZ = coords[5];
		}
	}

	/**
	 * returns a new StructureBoundingBox with MAX values
	 */
	public static StructureBoundingBox getNewBoundingBox()
	{
		return new StructureBoundingBox(Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE);
	}

	/**
	 * Create a bounding box with the specified dimensions and rotate it. Used to project a possible new component
	 * Bounding Box - to check if it would cut anything already spawned
	 *
	 * @param x,y,z the component's origin
	 * @param offsetX,offsetY,offsetZ offset of the box from the origin, before rotation
	 * @param width,height,depth size of the box along x, y and z before rotation
	 * @param facing the direction the component faces
	 */
	public static StructureBoundingBox getComponentToAddBoundingBox(int x, int y, int z, int offsetX, int offsetY, int offsetZ, int width, int height, int depth, EnumFacing facing)
	{
		switch (facing)
		{
			case NORTH:
				return new StructureBoundingBox(x + offsetX, y + offsetY, z - depth + 1 + offsetZ, x + width - 1 + offsetX, y + height - 1 + offsetY, z + offsetZ);

			case SOUTH:
				return new StructureBoundingBox(x + offsetX, y + offsetY, z + offsetZ, x + width - 1 + offsetX, y + height - 1 + offsetY, z + depth - 1 + offsetZ);

			case WEST:
				return new StructureBoundingBox(x - depth + 1 + offsetZ, y + offsetY, z + offsetX, x + offsetZ, y + height - 1 + offsetY, z + width - 1 + offsetX);

			case EAST:
				return new StructureBoundingBox(x + offsetZ, y + offsetY, z + offsetX, x + depth - 1 + offsetZ, y + height - 1 + offsetY, z + width - 1 + offsetX);

			default:
				return new StructureBoundingBox(x + offsetX, y + offsetY, z + offsetZ, x + width - 1 + offsetX, y + height - 1 + offsetY, z + depth - 1 + offsetZ);
		}
	}

	/**
	 * Creates a box from two opposite corners, in any order.
	 */
	public static StructureBoundingBox fromCorners(int x1, int y1, int z1, int x2, int y2, int z2)
	{
		return new StructureBoundingBox(Math.min(x1, x2), Math.min(y1, y2), Math.min(z1, z2), Math.max(x1, x2), Math.max(y1, y2), Math.max(z1, z2));
	}

	/** @deprecated use {@link #fromCorners}; kept because other classes still call the old name. */
	@Deprecated
	public static StructureBoundingBox func_175899_a(int x1, int y1, int z1, int x2, int y2, int z2)
	{
		return fromCorners(x1, y1, z1, x2, y2, z2);
	}

	public StructureBoundingBox(StructureBoundingBox structurebb)
	{
		this.minX = structurebb.minX;
		this.minY = structurebb.minY;
		this.minZ = structurebb.minZ;
		this.maxX = structurebb.maxX;
		this.maxY = structurebb.maxY;
		this.maxZ = structurebb.maxZ;
	}

	public StructureBoundingBox(int xMin, int yMin, int zMin, int xMax, int yMax, int zMax)
	{
		this.minX = xMin;
		this.minY = yMin;
		this.minZ = zMin;
		this.maxX = xMax;
		this.maxY = yMax;
		this.maxZ = zMax;
	}

	public StructureBoundingBox(Vec3i vec1, Vec3i vec2)
	{
		this.minX = Math.min(vec1.getX(), vec2.getX());
		this.minY = Math.min(vec1.getY(), vec2.getY());
		this.minZ = Math.min(vec1.getZ(), vec2.getZ());
		this.maxX = Math.max(vec1.getX(), vec2.getX());
		this.maxY = Math.max(vec1.getY(), vec2.getY());
		this.maxZ = Math.max(vec1.getZ(), vec2.getZ());
	}

	public StructureBoundingBox(int xMin, int zMin, int xMax, int zMax)
	{
		this.minX = xMin;
		this.minZ = zMin;
		this.maxX = xMax;
		this.maxZ = zMax;
		this.minY = 1;
		this.maxY = 512;
	}

	/**
	 * Returns an independent copy of this box.
	 */
	public StructureBoundingBox copy()
	{
		return new StructureBoundingBox(this);
	}

	/**
	 * Discover if bounding box can fit within the current bounding box object.
	 */
	public boolean intersectsWith(StructureBoundingBox structurebb)
	{
		return this.maxX >= structurebb.minX && this.minX <= structurebb.maxX && this.maxZ >= structurebb.minZ && this.minZ <= structurebb.maxZ && this.maxY >= structurebb.minY && this.minY <= structurebb.maxY;
	}

	/**
	 * Discover if the given x/z rectangle overlaps this box (height is ignored).
	 */
	public boolean intersectsWith(int minXIn, int minZIn, int maxXIn, int maxZIn)
	{
		return this.maxX >= minXIn && this.minX <= maxXIn && this.maxZ >= minZIn && this.minZ <= maxZIn;
	}

	/**
	 * Expands a bounding box's dimensions to include the supplied bounding box.
	 */
	public void expandTo(StructureBoundingBox sbb)
	{
		this.minX = Math.min(this.minX, sbb.minX);
		this.minY = Math.min(this.minY, sbb.minY);
		this.minZ = Math.min(this.minZ, sbb.minZ);
		this.maxX = Math.max(this.maxX, sbb.maxX);
		this.maxY = Math.max(this.maxY, sbb.maxY);
		this.maxZ = Math.max(this.maxZ, sbb.maxZ);
	}

	/**
	 * Offsets the current bounding box by the specified coordinates. Args: x, y, z
	 */
	public void offset(int x, int y, int z)
	{
		this.minX += x;
		this.minY += y;
		this.minZ += z;
		this.maxX += x;
		this.maxY += y;
		this.maxZ += z;
	}

	/**
	 * Checks if the given block coordinates are inside the box (borders included).
	 */
	public boolean contains(int x, int y, int z)
	{
		return x >= this.minX && x <= this.maxX && z >= this.minZ && z <= this.maxZ && y >= this.minY && y <= this.maxY;
	}

	/**
	 * Checks if given Vec3i is inside of StructureBoundingBox
	 */
	public boolean isVecInside(Vec3i vec)
	{
		return this.contains(vec.getX(), vec.getY(), vec.getZ());
	}

	/**
	 * The difference between max and min on each axis (the size minus one on each axis).
	 */
	public Vec3i getDimensions()
	{
		return new Vec3i(this.maxX - this.minX, this.maxY - this.minY, this.maxZ - this.minZ);
	}

	/** @deprecated use {@link #getDimensions()}; kept because other classes still call the old name. */
	@Deprecated
	public Vec3i func_175896_b()
	{
		return this.getDimensions();
	}

	/**
	 * Get dimension of the bounding box in the x direction.
	 */
	public int getXSize()
	{
		return this.maxX - this.minX + 1;
	}

	/**
	 * Get dimension of the bounding box in the y direction.
	 */
	public int getYSize()
	{
		return this.maxY - this.minY + 1;
	}

	/**
	 * Get dimension of the bounding box in the z direction.
	 */
	public int getZSize()
	{
		return this.maxZ - this.minZ + 1;
	}

	/**
	 * Number of blocks inside the box.
	 */
	public long getVolume()
	{
		return (long)this.getXSize() * (long)this.getYSize() * (long)this.getZSize();
	}

	public Vec3i getCenter()
	{
		return new BlockPos(this.minX + this.getXSize() / 2, this.minY + this.getYSize() / 2, this.minZ + this.getZSize() / 2);
	}

	public String toString()
	{
		return Objects.toStringHelper(this).add("x0", this.minX).add("y0", this.minY).add("z0", this.minZ).add("x1", this.maxX).add("y1", this.maxY).add("z1", this.maxZ).toString();
	}

	public NBTTagIntArray toNBTTagIntArray()
	{
		return new NBTTagIntArray(new int[] {this.minX, this.minY, this.minZ, this.maxX, this.maxY, this.maxZ});
	}
}
