package net.minecraft.util;

public class Vec3
{
	/** Squared length below which a line is treated as parallel to an axis (1.0E-7 as a float, as before). */
	private static final double PARALLEL_EPSILON = 1.0000000116860974E-7D;

	/** Vectors shorter than this are treated as the zero vector when normalizing. */
	private static final double MIN_NORMALIZE_LENGTH = 1.0E-4D;

	/** X coordinate of Vec3D */
	public final double xCoord;

	/** Y coordinate of Vec3D */
	public final double yCoord;

	/** Z coordinate of Vec3D */
	public final double zCoord;

	public Vec3(double x, double y, double z)
	{
		this.xCoord = noNegativeZero(x);
		this.yCoord = noNegativeZero(y);
		this.zCoord = noNegativeZero(z);
	}

	public Vec3(Vec3i vec)
	{
		this((double)vec.getX(), (double)vec.getY(), (double)vec.getZ());
	}

	/** Turns -0.0 into 0.0 so equal vectors always print and compare the same. */
	private static double noNegativeZero(double value)
	{
		return value == 0.0D ? 0.0D : value;
	}

	/**
	 * Returns a new vector with the result of the specified vector minus this.
	 */
	public Vec3 subtractReverse(Vec3 vec)
	{
		return new Vec3(vec.xCoord - this.xCoord, vec.yCoord - this.yCoord, vec.zCoord - this.zCoord);
	}

	/**
	 * Normalizes the vector to a length of 1 (except if it is the zero vector)
	 */
	public Vec3 normalize()
	{
		double length = this.lengthVector();
		return length < MIN_NORMALIZE_LENGTH ? new Vec3(0.0D, 0.0D, 0.0D) : new Vec3(this.xCoord / length, this.yCoord / length, this.zCoord / length);
	}

	public double dotProduct(Vec3 vec)
	{
		return this.xCoord * vec.xCoord + this.yCoord * vec.yCoord + this.zCoord * vec.zCoord;
	}

	/**
	 * Returns a new vector with the result of this vector x the specified vector.
	 */
	public Vec3 crossProduct(Vec3 vec)
	{
		return new Vec3(this.yCoord * vec.zCoord - this.zCoord * vec.yCoord, this.zCoord * vec.xCoord - this.xCoord * vec.zCoord, this.xCoord * vec.yCoord - this.yCoord * vec.xCoord);
	}

	public Vec3 subtract(Vec3 vec)
	{
		return this.subtract(vec.xCoord, vec.yCoord, vec.zCoord);
	}

	public Vec3 subtract(double x, double y, double z)
	{
		return this.addVector(-x, -y, -z);
	}

	public Vec3 add(Vec3 vec)
	{
		return this.addVector(vec.xCoord, vec.yCoord, vec.zCoord);
	}

	/**
	 * Adds the specified x,y,z vector components to this vector and returns the resulting vector. Does not change this
	 * vector.
	 */
	public Vec3 addVector(double x, double y, double z)
	{
		return new Vec3(this.xCoord + x, this.yCoord + y, this.zCoord + z);
	}

	/**
	 * Returns a new vector with every component multiplied by the factor.
	 */
	public Vec3 scale(double factor)
	{
		return new Vec3(this.xCoord * factor, this.yCoord * factor, this.zCoord * factor);
	}

	/**
	 * Returns the opposite vector.
	 */
	public Vec3 negate()
	{
		return new Vec3(-this.xCoord, -this.yCoord, -this.zCoord);
	}

	/**
	 * Linear interpolation: t = 0 gives this vector, t = 1 gives the target.
	 */
	public Vec3 lerp(Vec3 target, double t)
	{
		return new Vec3(this.xCoord + (target.xCoord - this.xCoord) * t, this.yCoord + (target.yCoord - this.yCoord) * t, this.zCoord + (target.zCoord - this.zCoord) * t);
	}

	/**
	 * Euclidean distance between this and the specified vector, returned as double.
	 */
	public double distanceTo(Vec3 vec)
	{
		return (double)MathHelper.sqrt_double(this.squareDistanceTo(vec));
	}

	/**
	 * The square of the Euclidean distance between this and the specified vector.
	 */
	public double squareDistanceTo(Vec3 vec)
	{
		double dx = vec.xCoord - this.xCoord;
		double dy = vec.yCoord - this.yCoord;
		double dz = vec.zCoord - this.zCoord;
		return dx * dx + dy * dy + dz * dz;
	}

	/**
	 * Returns the length of the vector.
	 */
	public double lengthVector()
	{
		return (double)MathHelper.sqrt_double(this.lengthSquared());
	}

	/**
	 * Returns the squared length of the vector (cheaper than lengthVector()).
	 */
	public double lengthSquared()
	{
		return this.xCoord * this.xCoord + this.yCoord * this.yCoord + this.zCoord * this.zCoord;
	}

	/**
	 * Returns a new vector with x value equal to the second parameter, along the line between this vector and the
	 * passed in vector, or null if not possible.
	 */
	public Vec3 getIntermediateWithXValue(Vec3 vec, double x)
	{
		double dx = vec.xCoord - this.xCoord;

		if (dx * dx < PARALLEL_EPSILON)
		{
			return null;
		}

		return this.pointAlongLine(vec, (x - this.xCoord) / dx);
	}

	/**
	 * Returns a new vector with y value equal to the second parameter, along the line between this vector and the
	 * passed in vector, or null if not possible.
	 */
	public Vec3 getIntermediateWithYValue(Vec3 vec, double y)
	{
		double dy = vec.yCoord - this.yCoord;

		if (dy * dy < PARALLEL_EPSILON)
		{
			return null;
		}

		return this.pointAlongLine(vec, (y - this.yCoord) / dy);
	}

	/**
	 * Returns a new vector with z value equal to the second parameter, along the line between this vector and the
	 * passed in vector, or null if not possible.
	 */
	public Vec3 getIntermediateWithZValue(Vec3 vec, double z)
	{
		double dz = vec.zCoord - this.zCoord;

		if (dz * dz < PARALLEL_EPSILON)
		{
			return null;
		}

		return this.pointAlongLine(vec, (z - this.zCoord) / dz);
	}

	/**
	 * The point at fraction t of the way to vec, or null if t is outside the segment (0..1).
	 */
	private Vec3 pointAlongLine(Vec3 vec, double t)
	{
		return t >= 0.0D && t <= 1.0D ? new Vec3(this.xCoord + (vec.xCoord - this.xCoord) * t, this.yCoord + (vec.yCoord - this.yCoord) * t, this.zCoord + (vec.zCoord - this.zCoord) * t) : null;
	}

	public String toString()
	{
		return "(" + this.xCoord + ", " + this.yCoord + ", " + this.zCoord + ")";
	}

	public Vec3 rotatePitch(float pitch)
	{
		float cos = MathHelper.cos(pitch);
		float sin = MathHelper.sin(pitch);
		double x = this.xCoord;
		double y = this.yCoord * (double)cos + this.zCoord * (double)sin;
		double z = this.zCoord * (double)cos - this.yCoord * (double)sin;
		return new Vec3(x, y, z);
	}

	public Vec3 rotateYaw(float yaw)
	{
		float cos = MathHelper.cos(yaw);
		float sin = MathHelper.sin(yaw);
		double x = this.xCoord * (double)cos + this.zCoord * (double)sin;
		double y = this.yCoord;
		double z = this.zCoord * (double)cos - this.xCoord * (double)sin;
		return new Vec3(x, y, z);
	}
}
