package net.minecraft.client.renderer.culling;

public class ClippingHelper
{
	public float[][] frustum = new float[6][4];
	public float[] projectionMatrix = new float[16];
	public float[] modelviewMatrix = new float[16];
	public float[] clippingMatrix = new float[16];

	/**
	 * Returns true if the box is inside all 6 clipping planes, otherwise returns false.
	 * Only the corner of the box that lies furthest along each plane's normal is tested: if even that corner is behind
	 * the plane, all 8 corners are, so the result is the same as testing every corner with a quarter of the maths.
	 */
	public boolean isBoxInFrustum(double minX, double minY, double minZ, double maxX, double maxY, double maxZ)
	{
		for (int i = 0; i < 6; ++i)
		{
			float[] plane = this.frustum[i];
			double x = plane[0] > 0.0F ? maxX : minX;
			double y = plane[1] > 0.0F ? maxY : minY;
			double z = plane[2] > 0.0F ? maxZ : minZ;

			if ((double)plane[0] * x + (double)plane[1] * y + (double)plane[2] * z + (double)plane[3] <= 0.0D)
			{
				return false;
			}
		}

		return true;
	}
}
