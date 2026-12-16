package net.minecraft.inventory;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.IChatComponent;
import net.minecraft.world.ILockableContainer;
import net.minecraft.world.LockCode;

public class InventoryLargeChest implements ILockableContainer
{
	/** Name of the chest. */
	private final String name;

	/** Inventory object corresponding to double chest upper part */
	private final ILockableContainer upperChest;

	/** Inventory object corresponding to double chest lower part */
	private final ILockableContainer lowerChest;

	public InventoryLargeChest(String nameIn, ILockableContainer upperChestIn, ILockableContainer lowerChestIn)
	{
		if (upperChestIn == null && lowerChestIn == null)
		{
			throw new IllegalArgumentException("A large chest needs at least one chest");
		}

		this.name = nameIn;

		if (upperChestIn == null)
		{
			upperChestIn = lowerChestIn;
		}

		if (lowerChestIn == null)
		{
			lowerChestIn = upperChestIn;
		}

		this.upperChest = upperChestIn;
		this.lowerChest = lowerChestIn;

		if (upperChestIn.isLocked())
		{
			lowerChestIn.setLockCode(upperChestIn.getLockCode());
		}
		else if (lowerChestIn.isLocked())
		{
			upperChestIn.setLockCode(lowerChestIn.getLockCode());
		}
	}

	/** Slots at or after this index belong to the lower chest. */
	private int upperSize()
	{
		return this.upperChest.getSizeInventory();
	}

	/**
	 * Returns the number of slots in the inventory.
	 */
	public int getSizeInventory()
	{
		return this.upperSize() + this.lowerChest.getSizeInventory();
	}

	/**
	 * Return whether the given inventory is part of this large chest.
	 */
	public boolean isPartOfLargeChest(IInventory inventoryIn)
	{
		return this.upperChest == inventoryIn || this.lowerChest == inventoryIn;
	}

	/**
	 * Get the name of this object. For players this returns their username
	 */
	public String getName()
	{
		if (this.upperChest.hasCustomName())
		{
			return this.upperChest.getName();
		}

		return this.lowerChest.hasCustomName() ? this.lowerChest.getName() : this.name;
	}

	/**
	 * Returns true if this thing is named
	 */
	public boolean hasCustomName()
	{
		return this.upperChest.hasCustomName() || this.lowerChest.hasCustomName();
	}

	/**
	 * Get the formatted ChatComponent that will be used for the sender's username in chat
	 */
	public IChatComponent getDisplayName()
	{
		if (this.hasCustomName())
		{
			return new ChatComponentText(this.getName());
		}

		return new ChatComponentTranslation(this.getName(), new Object[0]);
	}

	/**
	 * Returns the stack in the given slot.
	 */
	public ItemStack getStackInSlot(int index)
	{
		int upper = this.upperSize();
		return index >= upper ? this.lowerChest.getStackInSlot(index - upper) : this.upperChest.getStackInSlot(index);
	}

	/**
	 * Removes up to a specified number of items from an inventory slot and returns them in a new stack.
	 */
	public ItemStack decrStackSize(int index, int count)
	{
		int upper = this.upperSize();
		return index >= upper ? this.lowerChest.decrStackSize(index - upper, count) : this.upperChest.decrStackSize(index, count);
	}

	/**
	 * Removes a stack from the given slot and returns it.
	 */
	public ItemStack removeStackFromSlot(int index)
	{
		int upper = this.upperSize();
		return index >= upper ? this.lowerChest.removeStackFromSlot(index - upper) : this.upperChest.removeStackFromSlot(index);
	}

	/**
	 * Sets the given item stack to the specified slot in the inventory (can be crafting or armor sections).
	 */
	public void setInventorySlotContents(int index, ItemStack stack)
	{
		int upper = this.upperSize();

		if (index >= upper)
		{
			this.lowerChest.setInventorySlotContents(index - upper, stack);
		}
		else
		{
			this.upperChest.setInventorySlotContents(index, stack);
		}
	}

	/**
	 * Returns the maximum stack size for a inventory slot. Seems to always be 64, possibly will be extended.
	 */
	public int getInventoryStackLimit()
	{
		return this.upperChest.getInventoryStackLimit();
	}

	/**
	 * For tile entities, ensures the chunk containing the tile entity is saved to disk later - the game won't think it
	 * hasn't changed and skip it.
	 */
	public void markDirty()
	{
		this.upperChest.markDirty();
		this.lowerChest.markDirty();
	}

	/**
	 * Do not make give this method the name canInteractWith because it clashes with Container
	 */
	public boolean isUseableByPlayer(EntityPlayer player)
	{
		return this.upperChest.isUseableByPlayer(player) && this.lowerChest.isUseableByPlayer(player);
	}

	public void openInventory(EntityPlayer player)
	{
		this.upperChest.openInventory(player);
		this.lowerChest.openInventory(player);
	}

	public void closeInventory(EntityPlayer player)
	{
		this.upperChest.closeInventory(player);
		this.lowerChest.closeInventory(player);
	}

	/**
	 * Returns true if automation is allowed to insert the given stack (ignoring stack size) into the given slot.
	 */
	public boolean isItemValidForSlot(int index, ItemStack stack)
	{
		int upper = this.upperSize();
		return index >= upper ? this.lowerChest.isItemValidForSlot(index - upper, stack) : this.upperChest.isItemValidForSlot(index, stack);
	}

	public int getField(int id)
	{
		return 0;
	}

	public void setField(int id, int value)
	{
	}

	public int getFieldCount()
	{
		return 0;
	}

	public boolean isLocked()
	{
		return this.upperChest.isLocked() || this.lowerChest.isLocked();
	}

	public void setLockCode(LockCode code)
	{
		this.upperChest.setLockCode(code);
		this.lowerChest.setLockCode(code);
	}

	public LockCode getLockCode()
	{
		return this.upperChest.getLockCode();
	}

	public String getGuiID()
	{
		return this.upperChest.getGuiID();
	}

	public Container createContainer(InventoryPlayer playerInventory, EntityPlayer playerIn)
	{
		return new ContainerChest(playerInventory, this, playerIn);
	}

	public void clear()
	{
		this.upperChest.clear();
		this.lowerChest.clear();
	}
}