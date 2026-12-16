package net.minecraft.nbt;

import com.google.common.collect.Lists;
import java.io.DataInput;
import java.io.DataOutput;
import java.io.IOException;
import java.util.List;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class NBTTagList extends NBTBase
{
	private static final Logger LOGGER = LogManager.getLogger();

	/** NBT type ids used by the typed getters. */
	private static final int TYPE_END = 0;
	private static final int TYPE_INT = 3;
	private static final int TYPE_FLOAT = 5;
	private static final int TYPE_DOUBLE = 6;
	private static final int TYPE_STRING = 8;
	private static final int TYPE_COMPOUND = 10;
	private static final int TYPE_INT_ARRAY = 11;

	private static final int MAX_DEPTH = 512;

	private List<NBTBase> tagList = Lists.<NBTBase>newArrayList();

	/**
	 * The type byte for the tags in the list - they must all be of the same type.
	 */
	private byte tagType = 0;

	/**
	 * Write the actual data contents of the tag, implemented in NBT extension classes
	 */
	void write(DataOutput output) throws IOException
	{
		this.tagType = this.tagList.isEmpty() ? (byte)TYPE_END : this.tagList.get(0).getId();
		output.writeByte(this.tagType);
		output.writeInt(this.tagList.size());

		for (NBTBase tag : this.tagList)
		{
			tag.write(output);
		}
	}

	void read(DataInput input, int depth, NBTSizeTracker sizeTracker) throws IOException
	{
		sizeTracker.read(296L);

		if (depth > MAX_DEPTH)
		{
			throw new RuntimeException("Tried to read NBT tag with too high complexity, depth > 512");
		}

		this.tagType = input.readByte();
		int count = input.readInt();

		if (count < 0)
		{
			throw new RuntimeException("Invalid size on ListTag: " + count);
		}

		if (this.tagType == TYPE_END && count > 0)
		{
			throw new RuntimeException("Missing type on ListTag");
		}

		sizeTracker.read(32L * (long)count);
		this.tagList = Lists.<NBTBase>newArrayListWithCapacity(count);

		for (int i = 0; i < count; ++i)
		{
			NBTBase tag = NBTBase.createNewByType(this.tagType);
			tag.read(input, depth + 1, sizeTracker);
			this.tagList.add(tag);
		}
	}

	/**
	 * Gets the type byte for the tag.
	 */
	public byte getId()
	{
		return (byte)9;
	}

	public String toString()
	{
		StringBuilder builder = new StringBuilder("[");

		for (int i = 0; i < this.tagList.size(); ++i)
		{
			if (i != 0)
			{
				builder.append(',');
			}

			builder.append(i).append(':').append(this.tagList.get(i));
		}

		return builder.append(']').toString();
	}

	/**
	 * Returns the tag at the index, or null if the index is out of range.
	 */
	private NBTBase tagAt(int index)
	{
		return index >= 0 && index < this.tagList.size() ? this.tagList.get(index) : null;
	}

	/**
	 * Checks that a tag may be stored in this list and fixes the list type if it is still unset.
	 */
	private boolean acceptsType(NBTBase nbt)
	{
		if (nbt.getId() == TYPE_END)
		{
			LOGGER.warn("Invalid TagEnd added to ListTag");
			return false;
		}

		if (this.tagType == TYPE_END)
		{
			this.tagType = nbt.getId();
		}
		else if (this.tagType != nbt.getId())
		{
			LOGGER.warn("Adding mismatching tag types to tag list");
			return false;
		}

		return true;
	}

	/**
	 * Adds the provided tag to the end of the list. Tags of a different type than the list are rejected.
	 */
	public void appendTag(NBTBase nbt)
	{
		if (this.acceptsType(nbt))
		{
			this.tagList.add(nbt);
		}
	}

	/**
	 * Set the given index to the given tag
	 */
	public void set(int idx, NBTBase nbt)
	{
		if (idx < 0 || idx >= this.tagList.size())
		{
			LOGGER.warn("index out of bounds to set tag in tag list");
		}
		else if (this.acceptsType(nbt))
		{
			this.tagList.set(idx, nbt);
		}
	}

	/**
	 * Removes a tag at the given index.
	 */
	public NBTBase removeTag(int i)
	{
		return this.tagList.remove(i);
	}

	/**
	 * Return whether this compound has no tags.
	 */
	public boolean hasNoTags()
	{
		return this.tagList.isEmpty();
	}

	/**
	 * Retrieves the NBTTagCompound at the specified index in the list
	 */
	public NBTTagCompound getCompoundTagAt(int i)
	{
		NBTBase tag = this.tagAt(i);
		return tag != null && tag.getId() == TYPE_COMPOUND ? (NBTTagCompound)tag : new NBTTagCompound();
	}

	public int[] getIntArrayAt(int i)
	{
		NBTBase tag = this.tagAt(i);
		return tag != null && tag.getId() == TYPE_INT_ARRAY ? ((NBTTagIntArray)tag).getIntArray() : new int[0];
	}

	public int getIntAt(int i)
	{
		NBTBase tag = this.tagAt(i);
		return tag != null && tag.getId() == TYPE_INT ? ((NBTTagInt)tag).getInt() : 0;
	}

	public double getDoubleAt(int i)
	{
		NBTBase tag = this.tagAt(i);
		return tag != null && tag.getId() == TYPE_DOUBLE ? ((NBTTagDouble)tag).getDouble() : 0.0D;
	}

	public float getFloatAt(int i)
	{
		NBTBase tag = this.tagAt(i);
		return tag != null && tag.getId() == TYPE_FLOAT ? ((NBTTagFloat)tag).getFloat() : 0.0F;
	}

	/**
	 * Retrieves the tag String value at the specified index in the list
	 */
	public String getStringTagAt(int i)
	{
		NBTBase tag = this.tagAt(i);

		if (tag == null)
		{
			return "";
		}

		return tag.getId() == TYPE_STRING ? tag.getString() : tag.toString();
	}

	/**
	 * Get the tag at the given position
	 */
	public NBTBase get(int idx)
	{
		NBTBase tag = this.tagAt(idx);
		return tag != null ? tag : new NBTTagEnd();
	}

	/**
	 * Returns the number of tags in the list.
	 */
	public int tagCount()
	{
		return this.tagList.size();
	}

	/**
	 * Creates a clone of the tag.
	 */
	public NBTBase copy()
	{
		NBTTagList copy = new NBTTagList();
		copy.tagType = this.tagType;

		for (NBTBase tag : this.tagList)
		{
			copy.tagList.add(tag.copy());
		}

		return copy;
	}

	public boolean equals(Object other)
	{
		if (super.equals(other))
		{
			NBTTagList otherList = (NBTTagList)other;

			if (this.tagType == otherList.tagType)
			{
				return this.tagList.equals(otherList.tagList);
			}
		}

		return false;
	}

	public int hashCode()
	{
		return super.hashCode() ^ this.tagList.hashCode();
	}

	public int getTagType()
	{
		return this.tagType;
	}
}
