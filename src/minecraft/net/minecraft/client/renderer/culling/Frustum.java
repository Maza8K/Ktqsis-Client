package net.minecraft.client.renderer.culling;

import net.minecraft.util.AxisAlignedBB;

public class Frustum implements ICamera
{
	private final ClippingHelper clippingHelper;
	private double xPosition;
	private double yPosition;
	private double zPosition;

	public Frustum()
	{
		this(ClippingHelperImpl.getInstance());
	}

	public Frustum(ClippingHelper clippingHelper)
	{
		this.clippingHelper = clippingHelper;
	}

	/**
	 * Sets the camera position; boxes are tested relative to it.
	 */
	public void setPosition(double x, double y, double z)
	{
		this.xPosition = x;
		this.yPosition = y;
		this.zPosition = z;
	}

	/**
	 * Calls the clipping helper. Returns true if the box is inside all 6 clipping planes, otherwise returns false.
	 */
	public boolean isBoxInFrustum(double minX, double minY, double minZ, double maxX, double maxY, double maxZ)
	{
		return this.clippingHelper.isBoxInFrustum(minX - this.xPosition, minY - this.yPosition, minZ - this.zPosition, maxX - this.xPosition, maxY - this.yPosition, maxZ - this.zPosition);
	}

	/**
	 * Returns true if the bounding box is inside all 6 clipping planes, otherwise returns false.
	 */
	public boolean isBoundingBoxInFrustum(AxisAlignedBB box)
	{
		return this.isBoxInFrustum(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ);
	}
}