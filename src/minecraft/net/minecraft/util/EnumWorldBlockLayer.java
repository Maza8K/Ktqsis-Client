package net.minecraft.util;

public enum EnumWorldBlockLayer
{
	SOLID("Solid"),
	CUTOUT_MIPPED("Mipped Cutout"),
	CUTOUT("Cutout"),
	TRANSLUCENT("Translucent");

	/** values() clones the array on every call; this copy is shared (read only). */
	private static final EnumWorldBlockLayer[] ALL_LAYERS = values();

	private final String layerName;

	private EnumWorldBlockLayer(String layerNameIn)
	{
		this.layerName = layerNameIn;
	}

	/**
	 * Shared array of all layers in ordinal order. Do not modify it.
	 */
	public static EnumWorldBlockLayer[] cachedValues()
	{
		return ALL_LAYERS;
	}

	public String toString()
	{
		return this.layerName;
	}
}