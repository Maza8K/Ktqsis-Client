package net.minecraft.util;

import java.util.Arrays;

public class LongHashMap<V>
{
	private static final int INITIAL_TABLE_SIZE = 4096;
	private static final int MAX_TABLE_SIZE = 1073741824;
	private static final float LOAD_FACTOR = 0.75F;

	private transient LongHashMap.Entry<V>[] hashArray = new LongHashMap.Entry[INITIAL_TABLE_SIZE];

	/** the number of elements in the hash array */
	private transient int numHashElements;
	private int mask;

	/**
	 * the maximum amount of elements before the table grows (3/4 of the table size)
	 */
	private int capacity = (int)((float)INITIAL_TABLE_SIZE * LOAD_FACTOR);

	public LongHashMap()
	{
		this.mask = this.hashArray.length - 1;
	}

	/**
	 * Hash de Fibonacci sobre los 64 bits. Vanilla plegaba la clave a (x ^ z), y todos los chunks de una
	 * misma diagonal colisionaban (cadena media ~9 con 33x33 chunks); asi baja a ~1,1.
	 */
	private static int getHashedKey(long originalKey)
	{
		long h = originalKey * 0x9E3779B97F4A7C15L;
		return (int)(h ^ h >>> 32);
	}

	public int getNumHashElements()
	{
		return this.numHashElements;
	}

	public boolean isEmpty()
	{
		return this.numHashElements == 0;
	}

	/**
	 * get the value from the map given the key
	 */
	public V getValueByKey(long key)
	{
		LongHashMap.Entry<V> entry = this.getEntry(key);
		return entry == null ? null : entry.value;
	}

	public boolean containsItem(long key)
	{
		return this.getEntry(key) != null;
	}

	final LongHashMap.Entry<V> getEntry(long key)
	{
		for (LongHashMap.Entry<V> entry = this.hashArray[getHashedKey(key) & this.mask]; entry != null; entry = entry.nextEntry)
		{
			if (entry.key == key)
			{
				return entry;
			}
		}

		return null;
	}

	/**
	 * Add a key-value pair.
	 */
	public void add(long key, V value)
	{
		int hashed = getHashedKey(key);
		int index = hashed & this.mask;

		for (LongHashMap.Entry<V> entry = this.hashArray[index]; entry != null; entry = entry.nextEntry)
		{
			if (entry.key == key)
			{
				entry.value = value;
				return;
			}
		}

		this.createKey(hashed, key, value, index);
	}

	/**
	 * Removes every entry from the map.
	 */
	public void clear()
	{
		Arrays.fill(this.hashArray, null);
		this.numHashElements = 0;
	}

	/**
	 * resizes the table
	 */
	private void resizeTable(int newSize)
	{
		if (this.hashArray.length == MAX_TABLE_SIZE)
		{
			this.capacity = Integer.MAX_VALUE;
		}
		else
		{
			LongHashMap.Entry<V>[] newTable = new LongHashMap.Entry[newSize];
			this.copyHashTableTo(newTable);
			this.hashArray = newTable;
			this.mask = newTable.length - 1;
			this.capacity = (int)((float)newSize * LOAD_FACTOR);
		}
	}

	/**
	 * copies the hash table to the specified array
	 */
	private void copyHashTableTo(LongHashMap.Entry<V>[] newTable)
	{
		LongHashMap.Entry<V>[] oldTable = this.hashArray;
		int newMask = newTable.length - 1;

		for (int i = 0; i < oldTable.length; ++i)
		{
			LongHashMap.Entry<V> entry = oldTable[i];

			if (entry != null)
			{
				oldTable[i] = null;

				while (entry != null)
				{
					LongHashMap.Entry<V> next = entry.nextEntry;
					int newIndex = entry.hash & newMask;
					entry.nextEntry = newTable[newIndex];
					newTable[newIndex] = entry;
					entry = next;
				}
			}
		}
	}

	/**
	 * calls the removeKey method and returns removed object
	 */
	public V remove(long key)
	{
		LongHashMap.Entry<V> entry = this.removeKey(key);
		return entry == null ? null : entry.value;
	}

	final LongHashMap.Entry<V> removeKey(long key)
	{
		int index = getHashedKey(key) & this.mask;
		LongHashMap.Entry<V> previous = null;

		for (LongHashMap.Entry<V> entry = this.hashArray[index]; entry != null; entry = entry.nextEntry)
		{
			if (entry.key == key)
			{
				--this.numHashElements;

				if (previous == null)
				{
					this.hashArray[index] = entry.nextEntry;
				}
				else
				{
					previous.nextEntry = entry.nextEntry;
				}

				return entry;
			}

			previous = entry;
		}

		return null;
	}

	/**
	 * creates the key in the hash table
	 */
	private void createKey(int hashed, long key, V value, int index)
	{
		LongHashMap.Entry<V> head = this.hashArray[index];
		this.hashArray[index] = new LongHashMap.Entry(hashed, key, value, head);

		if (this.numHashElements++ >= this.capacity)
		{
			this.resizeTable(2 * this.hashArray.length);
		}
	}

	static class Entry<V>
	{
		final long key;
		V value;
		LongHashMap.Entry<V> nextEntry;
		final int hash;

		Entry(int hash, long key, V value, LongHashMap.Entry<V> nextEntry)
		{
			this.value = value;
			this.nextEntry = nextEntry;
			this.key = key;
			this.hash = hash;
		}

		public final long getKey()
		{
			return this.key;
		}

		public final V getValue()
		{
			return this.value;
		}

		public final boolean equals(Object other)
		{
			if (!(other instanceof LongHashMap.Entry))
			{
				return false;
			}

			LongHashMap.Entry<?> otherEntry = (LongHashMap.Entry<?>)other;

			if (this.key != otherEntry.key)
			{
				return false;
			}

			Object otherValue = otherEntry.value;
			return this.value == otherValue || (this.value != null && this.value.equals(otherValue));
		}

		public final int hashCode()
		{
			return this.hash;
		}

		public final String toString()
		{
			return this.getKey() + "=" + this.getValue();
		}
	}
}