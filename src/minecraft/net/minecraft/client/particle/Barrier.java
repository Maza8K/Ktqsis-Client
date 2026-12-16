package net.minecraft.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.world.World;

public class Barrier extends EntityFX
{
	private static final int MAX_AGE_TICKS = 80;
	private static final float HALF_SIZE = 0.5F;

	protected Barrier(World worldIn, double x, double y, double z, Item icon)
	{
		super(worldIn, x, y, z, 0.0D, 0.0D, 0.0D);
		this.setParticleIcon(Minecraft.getMinecraft().getRenderItem().getItemModelMesher().getParticleIcon(icon));
		this.particleRed = this.particleGreen = this.particleBlue = 1.0F;
		this.motionX = this.motionY = this.motionZ = 0.0D;
		this.particleGravity = 0.0F;
		this.particleMaxAge = MAX_AGE_TICKS;
	}

	public int getFXLayer()
	{
		return 1;
	}

	/**
	 * Renders the particle
	 */
	public void renderParticle(WorldRenderer worldRendererIn, Entity entityIn, float partialTicks, float rotationX, float rotationZ, float rotationYZ, float rotationXY, float rotationXZ)
	{
		float minU = this.particleIcon.getMinU();
		float maxU = this.particleIcon.getMaxU();
		float minV = this.particleIcon.getMinV();
		float maxV = this.particleIcon.getMaxV();
		float px = (float)(this.prevPosX + (this.posX - this.prevPosX) * (double)partialTicks - interpPosX);
		float py = (float)(this.prevPosY + (this.posY - this.prevPosY) * (double)partialTicks - interpPosY);
		float pz = (float)(this.prevPosZ + (this.posZ - this.prevPosZ) * (double)partialTicks - interpPosZ);
		int brightness = this.getBrightnessForRender(partialTicks);
		int lightU = brightness >> 16 & 65535;
		int lightV = brightness & 65535;

		float ax = rotationX * HALF_SIZE;
		float ay = rotationZ * HALF_SIZE;
		float az = rotationYZ * HALF_SIZE;
		float bx = rotationXY * HALF_SIZE;
		float bz = rotationXZ * HALF_SIZE;

		this.addVertex(worldRendererIn, px - ax - bx, py - ay, pz - az - bz, maxU, maxV, lightU, lightV);
		this.addVertex(worldRendererIn, px - ax + bx, py + ay, pz - az + bz, maxU, minV, lightU, lightV);
		this.addVertex(worldRendererIn, px + ax + bx, py + ay, pz + az + bz, minU, minV, lightU, lightV);
		this.addVertex(worldRendererIn, px + ax - bx, py - ay, pz + az - bz, minU, maxV, lightU, lightV);
	}

	private void addVertex(WorldRenderer renderer, float x, float y, float z, float u, float v, int lightU, int lightV)
	{
		renderer.pos((double)x, (double)y, (double)z).tex((double)u, (double)v).color(this.particleRed, this.particleGreen, this.particleBlue, 1.0F).lightmap(lightU, lightV).endVertex();
	}

	public static class Factory implements IParticleFactory
	{
		/** Looked up once instead of for every particle spawned. */
		private static Item barrierItem;

		public EntityFX getEntityFX(int particleID, World worldIn, double xCoordIn, double yCoordIn, double zCoordIn, double xSpeedIn, double ySpeedIn, double zSpeedIn, int... parameters)
		{
			if (barrierItem == null)
			{
				barrierItem = Item.getItemFromBlock(Blocks.barrier);
			}

			return new Barrier(worldIn, xCoordIn, yCoordIn, zCoordIn, barrierItem);
		}
	}
}