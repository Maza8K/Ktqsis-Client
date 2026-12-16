package net.minecraft.util;

public class IntHashMap<V>
{
	private static final int INITIAL_SLOTS = 16;
	private static final int MAX_SLOTS = 1073741824;
	private static final float GROW_FACTOR = 0.75F;

	private transient IntHashMap.Entry<V>[] slots = new IntHashMap.Entry[INITIAL_SLOTS];

	/** The number of items stored in this map */
	private transient int count;

	/** The grow threshold */
	private int threshold = (int)((float)INITIAL_SLOTS * GROW_FACTOR);

	/**
	 * Makes the passed in integer suitable for hashing by a number of shifts
	 */
	private static int computeHash(int integer)
	{
		integer = integer ^ integer >>> 20 ^ integer >>> 12;
		return integer ^ integer >>> 7 ^ integer >>> 4;
	}

	/**
	 * Computes the index of the slot for the hash and slot count passed in.
	 */
	private static int getSlotIndex(int hash, int slotCount)
	{
		return hash & slotCount - 1;
	}

	public int size()
	{
		return this.count;
	}

	public boolean isEmpty()
	{
		return this.count == 0;
	}

	/**
	 * Returns the object associated to a key
	 */
	public V lookup(int key)
	{
		IntHashMap.Entry<V> entry = this.lookupEntry(key);
		return entry == null ? null : entry.valueEntry;
	}

	/**
	 * Returns true if this hash table contains the specified item.
	 */
	public boolean containsItem(int key)
	{
		return this.lookupEntry(key) != null;
	}

	final IntHashMap.Entry<V> lookupEntry(int key)
	{
		int hash = computeHash(key);

		for (IntHashMap.Entry<V> entry = this.slots[getSlotIndex(hash, this.slots.length)]; entry != null; entry = entry.nextEntry)
		{
			if (entry.hashEntry == key)
			{
				return entry;
			}
		}

		return null;
	}

	/**
	 * Adds a key and associated value to this map
	 */
	public void addKey(int key, V value)
	{
		int hash = computeHash(key);
		int index = getSlotIndex(hash, this.slots.length);

		for (IntHashMap.Entry<V> entry = this.slots[index]; entry != null; entry = entry.nextEntry)
		{
			if (entry.hashEntry == key)
			{
				entry.valueEntry = value;
				return;
			}
		}

		this.insert(hash, key, value, index);
	}

	/**
	 * Increases the number of hash slots
	 */
	private void grow(int newSize)
	{
		if (this.slots.length == MAX_SLOTS)
		{
			this.threshold = Integer.MAX_VALUE;
		}
		else
		{
			IntHashMap.Entry<V>[] newSlots = new IntHashMap.Entry[newSize];
			this.copyTo(newSlots);
			this.slots = newSlots;
			this.threshold = (int)((float)newSize * GROW_FACTOR);
		}
	}

	/**
	 * Copies the hash slots to a new array
	 */
	private void copyTo(IntHashMap.Entry<V>[] newSlots)
	{
		IntHashMap.Entry<V>[] oldSlots = this.slots;
		int newCount = newSlots.length;

		for (int i = 0; i < oldSlots.length; ++i)
		{
			IntHashMap.Entry<V> entry = oldSlots[i];

			if (entry != null)
			{
				oldSlots[i] = null;

				while (entry != null)
				{
					IntHashMap.Entry<V> next = entry.nextEntry;
					int newIndex = getSlotIndex(entry.slotHash, newCount);
					entry.nextEntry = newSlots[newIndex];
					newSlots[newIndex] = entry;
					entry = next;
				}
			}
		}
	}

	/**
	 * Removes the specified object from the map and returns it
	 */
	public V removeObject(int key)
	{
		IntHashMap.Entry<V> entry = this.removeEntry(key);
		return entry == null ? null : entry.valueEntry;
	}

	final IntHashMap.Entry<V> removeEntry(int key)
	{
		int index = getSlotIndex(computeHash(key), this.slots.length);
		IntHashMap.Entry<V> previous = null;

		for (IntHashMap.Entry<V> entry = this.slots[index]; entry != null; entry = entry.nextEntry)
		{
			if (entry.hashEntry == key)
			{
				--this.count;

				if (previous == null)
				{
					this.slots[index] = entry.nextEntry;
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
	 * Removes all entries from the map
	 */
	public void clearMap()
	{
		for (int i = 0; i < this.slots.length; ++i)
		{
			this.slots[i] = null;
		}

		this.count = 0;
	}

	/**
	 * Adds an object to a slot
	 */
	private void insert(int hash, int key, V value, int index)
	{
		IntHashMap.Entry<V> head = this.slots[index];
		this.slots[index] = new IntHashMap.Entry(hash, key, value, head);

		if (this.count++ >= this.threshold)
		{
			this.grow(2 * this.slots.length);
		}
	}

	static class Entry<V>
	{
		final int hashEntry;
		V valueEntry;
		IntHashMap.Entry<V> nextEntry;
		final int slotHash;

		Entry(int slotHash, int key, V value, IntHashMap.Entry<V> nextEntry)
		{
			this.valueEntry = value;
			this.nextEntry = nextEntry;
			this.hashEntry = key;
			this.slotHash = slotHash;
		}

		public final int getHash()
		{
			return this.hashEntry;
		}

		public final V getValue()
		{
			return this.valueEntry;
		}

		public final boolean equals(Object other)
		{
			if (!(other instanceof IntHashMap.Entry))
			{
				return false;
			}

			IntHashMap.Entry<?> otherEntry = (IntHashMap.Entry<?>)other;

			if (this.hashEntry != otherEntry.hashEntry)
			{
				return false;
			}

			Object otherValue = otherEntry.valueEntry;
			return this.valueEntry == otherValue || (this.valueEntry != null && this.valueEntry.equals(otherValue));
		}

		public final int hashCode()
		{
			return IntHashMap.computeHash(this.hashEntry);
		}

		public final String toString()
		{
			return this.getHash() + "=" + this.getValue();
		}
	}
}
