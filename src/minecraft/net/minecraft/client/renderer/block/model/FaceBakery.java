package net.minecraft.client.renderer.block.model;

import net.minecraft.client.renderer.EnumFaceDirection;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.ModelRotation;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3i;
import org.lwjgl.util.vector.Matrix4f;
import org.lwjgl.util.vector.Vector3f;
import org.lwjgl.util.vector.Vector4f;

public class FaceBakery
{
	private static final float SCALE_ROTATION_22_5 = 1.0F / (float)Math.cos(0.39269909262657166D) - 1.0F;
	private static final Vector3f HALF = new Vector3f(0.5F, 0.5F, 0.5F);
	private static final Vector3f ONE = new Vector3f(1.0F, 1.0F, 1.0F);
	private static final int[] SHADE_COLORS = new int[6];

	static
	{
		for (EnumFacing f : EnumFacing.values())
		{
			int i = MathHelper.clamp_int((int)(getFaceBrightness(f) * 255.0F), 0, 255);
			SHADE_COLORS[f.ordinal()] = -16777216 | i << 16 | i << 8 | i;
		}
	}

	private static final float SCALE_ROTATION_GENERAL = 1.0F / (float)Math.cos((Math.PI / 4D)) - 1.0F;

	public BakedQuad makeBakedQuad(Vector3f posFrom, Vector3f posTo, BlockPartFace face, TextureAtlasSprite sprite, EnumFacing facing, ModelRotation modelRotationIn, BlockPartRotation partRotation, boolean uvLocked, boolean shade)
	{
		int[] aint = this.makeQuadVertexData(face, sprite, facing, this.getPositionsDiv16(posFrom, posTo), modelRotationIn, partRotation, uvLocked, shade);
		EnumFacing enumfacing = getFacingFromVertexData(aint);

		if (uvLocked)
		{
			this.lockUv(aint, enumfacing, face.blockFaceUV, sprite);
		}

		if (partRotation == null)
		{
			this.applyFacing(aint, enumfacing);
		}

		return new BakedQuad(aint, face.tintIndex, enumfacing);
	}

	private int[] makeQuadVertexData(BlockPartFace partFace, TextureAtlasSprite sprite, EnumFacing facing, float[] p_178405_4_, ModelRotation modelRotationIn, BlockPartRotation partRotation, boolean uvLocked, boolean shade)
	{
		int[] aint = new int[28];

		for (int i = 0; i < 4; ++i)
		{
			this.fillVertexData(aint, i, facing, partFace, p_178405_4_, sprite, modelRotationIn, partRotation, uvLocked, shade);
		}

		return aint;
	}

	private int getFaceShadeColor(EnumFacing facing)
	{
		return SHADE_COLORS[facing.ordinal()];
	}

	private static float getFaceBrightness(EnumFacing facing)
	{
		switch (facing)
		{
			case DOWN:
				return 0.5F;

			case UP:
				return 1.0F;

			case NORTH:
			case SOUTH:
				return 0.8F;

			case WEST:
			case EAST:
				return 0.6F;

			default:
				return 1.0F;
		}
	}

	private float[] getPositionsDiv16(Vector3f pos1, Vector3f pos2)
	{
		float[] afloat = new float[EnumFacing.values().length];
		afloat[EnumFaceDirection.Constants.WEST_INDEX] = pos1.x / 16.0F;
		afloat[EnumFaceDirection.Constants.DOWN_INDEX] = pos1.y / 16.0F;
		afloat[EnumFaceDirection.Constants.NORTH_INDEX] = pos1.z / 16.0F;
		afloat[EnumFaceDirection.Constants.EAST_INDEX] = pos2.x / 16.0F;
		afloat[EnumFaceDirection.Constants.UP_INDEX] = pos2.y / 16.0F;
		afloat[EnumFaceDirection.Constants.SOUTH_INDEX] = pos2.z / 16.0F;
		return afloat;
	}

	private void fillVertexData(int[] faceData, int vertexIndex, EnumFacing facing, BlockPartFace partFace, float[] p_178402_5_, TextureAtlasSprite sprite, ModelRotation modelRotationIn, BlockPartRotation partRotation, boolean uvLocked, boolean shade)
	{
		EnumFacing enumfacing = modelRotationIn.rotateFace(facing);
		int i = shade ? this.getFaceShadeColor(enumfacing) : -1;
		EnumFaceDirection.VertexInformation enumfacedirection$vertexinformation = EnumFaceDirection.getFacing(facing).getVertexInformation(vertexIndex);
		Vector3f vector3f = new Vector3f(p_178402_5_[enumfacedirection$vertexinformation.xIndex], p_178402_5_[enumfacedirection$vertexinformation.yIndex], p_178402_5_[enumfacedirection$vertexinformation.zIndex]);
		this.rotatePart(vector3f, partRotation);
		int j = this.rotateVertex(vector3f, facing, vertexIndex, modelRotationIn, uvLocked);
		this.storeVertexData(faceData, j, vertexIndex, vector3f, i, sprite, partFace.blockFaceUV);
	}

	private void storeVertexData(int[] faceData, int storeIndex, int vertexIndex, Vector3f position, int shadeColor, TextureAtlasSprite sprite, BlockFaceUV faceUV)
	{
		int i = storeIndex * 7;
		faceData[i] = Float.floatToRawIntBits(position.x);
		faceData[i + 1] = Float.floatToRawIntBits(position.y);
		faceData[i + 2] = Float.floatToRawIntBits(position.z);
		faceData[i + 3] = shadeColor;
		faceData[i + 4] = Float.floatToRawIntBits(sprite.getInterpolatedU((double)faceUV.func_178348_a(vertexIndex)));
		faceData[i + 4 + 1] = Float.floatToRawIntBits(sprite.getInterpolatedV((double)faceUV.func_178346_b(vertexIndex)));
	}

	private void rotatePart(Vector3f p_178407_1_, BlockPartRotation partRotation)
	{
		if (partRotation != null)
		{
			Matrix4f matrix4f = this.getMatrixIdentity();
			Vector3f vector3f = new Vector3f(0.0F, 0.0F, 0.0F);

			switch (partRotation.axis)
			{
				case X:
					Matrix4f.rotate(partRotation.angle * 0.017453292F, new Vector3f(1.0F, 0.0F, 0.0F), matrix4f, matrix4f);
					vector3f.set(0.0F, 1.0F, 1.0F);
					break;

				case Y:
					Matrix4f.rotate(partRotation.angle * 0.017453292F, new Vector3f(0.0F, 1.0F, 0.0F), matrix4f, matrix4f);
					vector3f.set(1.0F, 0.0F, 1.0F);
					break;

				case Z:
					Matrix4f.rotate(partRotation.angle * 0.017453292F, new Vector3f(0.0F, 0.0F, 1.0F), matrix4f, matrix4f);
					vector3f.set(1.0F, 1.0F, 0.0F);
			}

			if (partRotation.rescale)
			{
				if (Math.abs(partRotation.angle) == 22.5F)
				{
					vector3f.scale(SCALE_ROTATION_22_5);
				}
				else
				{
					vector3f.scale(SCALE_ROTATION_GENERAL);
				}

				Vector3f.add(vector3f, new Vector3f(1.0F, 1.0F, 1.0F), vector3f);
			}
			else
			{
				vector3f.set(1.0F, 1.0F, 1.0F);
			}

			this.rotateScale(p_178407_1_, new Vector3f(partRotation.origin), matrix4f, vector3f);
		}
	}

	public int rotateVertex(Vector3f position, EnumFacing facing, int vertexIndex, ModelRotation modelRotationIn, boolean uvLocked)
	{
		if (modelRotationIn == ModelRotation.X0_Y0)
		{
			return vertexIndex;
		}
		else
		{
			this.rotateScale(position, HALF, modelRotationIn.getMatrix4d(), ONE);
			return modelRotationIn.rotateVertex(facing, vertexIndex);
		}
	}

	private void rotateScale(Vector3f position, Vector3f rotationOrigin, Matrix4f rotationMatrix, Vector3f scale)
	{
		Vector4f vector4f = new Vector4f(position.x - rotationOrigin.x, position.y - rotationOrigin.y, position.z - rotationOrigin.z, 1.0F);
		Matrix4f.transform(rotationMatrix, vector4f, vector4f);
		vector4f.x *= scale.x;
		vector4f.y *= scale.y;
		vector4f.z *= scale.z;
		position.set(vector4f.x + rotationOrigin.x, vector4f.y + rotationOrigin.y, vector4f.z + rotationOrigin.z);
	}

	private Matrix4f getMatrixIdentity()
	{
		Matrix4f matrix4f = new Matrix4f();
		matrix4f.setIdentity();
		return matrix4f;
	}

	public static EnumFacing getFacingFromVertexData(int[] data)
	{
		int s = data.length / 4;
		int s2 = s * 2;

		float x1 = Float.intBitsToFloat(data[s]);
		float y1 = Float.intBitsToFloat(data[s + 1]);
		float z1 = Float.intBitsToFloat(data[s + 2]);

		float ax = Float.intBitsToFloat(data[0]) - x1;
		float ay = Float.intBitsToFloat(data[1]) - y1;
		float az = Float.intBitsToFloat(data[2]) - z1;
		float bx = Float.intBitsToFloat(data[s2]) - x1;
		float by = Float.intBitsToFloat(data[s2 + 1]) - y1;
		float bz = Float.intBitsToFloat(data[s2 + 2]) - z1;

		float nx = by * az - bz * ay;
		float ny = bz * ax - bx * az;
		float nz = bx * ay - by * ax;
		float len = (float)Math.sqrt((double)(nx * nx + ny * ny + nz * nz));
		nx /= len;
		ny /= len;
		nz /= len;

		// Mismo orden que EnumFacing.values(): en empate gana la primera.
		EnumFacing facing = EnumFacing.UP;
		float best = 0.0F;

		if (-ny > best) { best = -ny; facing = EnumFacing.DOWN; }
		if (ny > best) { best = ny; facing = EnumFacing.UP; }
		if (-nz > best) { best = -nz; facing = EnumFacing.NORTH; }
		if (nz > best) { best = nz; facing = EnumFacing.SOUTH; }
		if (-nx > best) { best = -nx; facing = EnumFacing.WEST; }
		if (nx > best) { facing = EnumFacing.EAST; }

		return facing;
	}

	public void lockUv(int[] p_178409_1_, EnumFacing facing, BlockFaceUV p_178409_3_, TextureAtlasSprite p_178409_4_)
	{
		for (int i = 0; i < 4; ++i)
		{
			this.lockVertexUv(i, p_178409_1_, facing, p_178409_3_, p_178409_4_);
		}
	}

	private void applyFacing(int[] p_178408_1_, EnumFacing p_178408_2_)
	{
		int[] aint = new int[p_178408_1_.length];
		System.arraycopy(p_178408_1_, 0, aint, 0, p_178408_1_.length);
		float[] afloat = new float[EnumFacing.values().length];
		afloat[EnumFaceDirection.Constants.WEST_INDEX] = 999.0F;
		afloat[EnumFaceDirection.Constants.DOWN_INDEX] = 999.0F;
		afloat[EnumFaceDirection.Constants.NORTH_INDEX] = 999.0F;
		afloat[EnumFaceDirection.Constants.EAST_INDEX] = -999.0F;
		afloat[EnumFaceDirection.Constants.UP_INDEX] = -999.0F;
		afloat[EnumFaceDirection.Constants.SOUTH_INDEX] = -999.0F;

		for (int i = 0; i < 4; ++i)
		{
			int j = 7 * i;
			float f = Float.intBitsToFloat(aint[j]);
			float f1 = Float.intBitsToFloat(aint[j + 1]);
			float f2 = Float.intBitsToFloat(aint[j + 2]);

			if (f < afloat[EnumFaceDirection.Constants.WEST_INDEX])
			{
				afloat[EnumFaceDirection.Constants.WEST_INDEX] = f;
			}

			if (f1 < afloat[EnumFaceDirection.Constants.DOWN_INDEX])
			{
				afloat[EnumFaceDirection.Constants.DOWN_INDEX] = f1;
			}

			if (f2 < afloat[EnumFaceDirection.Constants.NORTH_INDEX])
			{
				afloat[EnumFaceDirection.Constants.NORTH_INDEX] = f2;
			}

			if (f > afloat[EnumFaceDirection.Constants.EAST_INDEX])
			{
				afloat[EnumFaceDirection.Constants.EAST_INDEX] = f;
			}

			if (f1 > afloat[EnumFaceDirection.Constants.UP_INDEX])
			{
				afloat[EnumFaceDirection.Constants.UP_INDEX] = f1;
			}

			if (f2 > afloat[EnumFaceDirection.Constants.SOUTH_INDEX])
			{
				afloat[EnumFaceDirection.Constants.SOUTH_INDEX] = f2;
			}
		}

		EnumFaceDirection enumfacedirection = EnumFaceDirection.getFacing(p_178408_2_);

		for (int i1 = 0; i1 < 4; ++i1)
		{
			int j1 = 7 * i1;
			EnumFaceDirection.VertexInformation enumfacedirection$vertexinformation = enumfacedirection.getVertexInformation(i1);
			float f8 = afloat[enumfacedirection$vertexinformation.xIndex];
			float f3 = afloat[enumfacedirection$vertexinformation.yIndex];
			float f4 = afloat[enumfacedirection$vertexinformation.zIndex];
			p_178408_1_[j1] = Float.floatToRawIntBits(f8);
			p_178408_1_[j1 + 1] = Float.floatToRawIntBits(f3);
			p_178408_1_[j1 + 2] = Float.floatToRawIntBits(f4);

			for (int k = 0; k < 4; ++k)
			{
				int l = 7 * k;
				float f5 = Float.intBitsToFloat(aint[l]);
				float f6 = Float.intBitsToFloat(aint[l + 1]);
				float f7 = Float.intBitsToFloat(aint[l + 2]);

				if (MathHelper.epsilonEquals(f8, f5) && MathHelper.epsilonEquals(f3, f6) && MathHelper.epsilonEquals(f4, f7))
				{
					p_178408_1_[j1 + 4] = aint[l + 4];
					p_178408_1_[j1 + 4 + 1] = aint[l + 4 + 1];
				}
			}
		}
	}

	private void lockVertexUv(int p_178401_1_, int[] p_178401_2_, EnumFacing facing, BlockFaceUV p_178401_4_, TextureAtlasSprite p_178401_5_)
	{
		int i = 7 * p_178401_1_;
		float f = Float.intBitsToFloat(p_178401_2_[i]);
		float f1 = Float.intBitsToFloat(p_178401_2_[i + 1]);
		float f2 = Float.intBitsToFloat(p_178401_2_[i + 2]);

		if (f < -0.1F || f >= 1.1F)
		{
			f -= (float)MathHelper.floor_float(f);
		}

		if (f1 < -0.1F || f1 >= 1.1F)
		{
			f1 -= (float)MathHelper.floor_float(f1);
		}

		if (f2 < -0.1F || f2 >= 1.1F)
		{
			f2 -= (float)MathHelper.floor_float(f2);
		}

		float f3 = 0.0F;
		float f4 = 0.0F;

		switch (facing)
		{
			case DOWN:
				f3 = f * 16.0F;
				f4 = (1.0F - f2) * 16.0F;
				break;

			case UP:
				f3 = f * 16.0F;
				f4 = f2 * 16.0F;
				break;

			case NORTH:
				f3 = (1.0F - f) * 16.0F;
				f4 = (1.0F - f1) * 16.0F;
				break;

			case SOUTH:
				f3 = f * 16.0F;
				f4 = (1.0F - f1) * 16.0F;
				break;

			case WEST:
				f3 = f2 * 16.0F;
				f4 = (1.0F - f1) * 16.0F;
				break;

			case EAST:
				f3 = (1.0F - f2) * 16.0F;
				f4 = (1.0F - f1) * 16.0F;
		}

		int j = p_178401_4_.func_178345_c(p_178401_1_) * 7;
		p_178401_2_[j + 4] = Float.floatToRawIntBits(p_178401_5_.getInterpolatedU((double)f3));
		p_178401_2_[j + 4 + 1] = Float.floatToRawIntBits(p_178401_5_.getInterpolatedV((double)f4));
	}
}