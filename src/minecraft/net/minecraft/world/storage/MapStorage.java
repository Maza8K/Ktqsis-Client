package net.minecraft.world.storage;

import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.List;
import java.util.Map;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagShort;
import net.minecraft.world.WorldSavedData;
import org.apache.commons.io.IOUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class MapStorage
{
	private static final Logger LOGGER = LogManager.getLogger();
	private static final String ID_COUNTS_NAME = "idcounts";
	private static final String DATA_TAG = "data";

	private ISaveHandler saveHandler;
	protected Map<String, WorldSavedData> loadedDataMap = Maps.<String, WorldSavedData>newHashMap();
	private List<WorldSavedData> loadedDataList = Lists.<WorldSavedData>newArrayList();
	private Map<String, Short> idCounts = Maps.<String, Short>newHashMap();

	public MapStorage(ISaveHandler saveHandlerIn)
	{
		this.saveHandler = saveHandlerIn;
		this.loadIdCounts();
	}

	/**
	 * Loads an existing MapDataBase corresponding to the given String id from disk, instantiating the given Class, or
	 * returns null if none such file exists. args: Class to instantiate, String dataid
	 */
	public WorldSavedData loadData(Class <? extends WorldSavedData > clazz, String dataIdentifier)
	{
		WorldSavedData data = this.loadedDataMap.get(dataIdentifier);

		if (data != null)
		{
			return data;
		}

		if (this.saveHandler != null)
		{
			data = this.readFromDisk(clazz, dataIdentifier);
		}

		if (data != null)
		{
			this.loadedDataMap.put(dataIdentifier, data);
			this.loadedDataList.add(data);
		}

		return data;
	}

	/**
	 * Reads one saved data file. Returns null if there is no file; if reading fails the (possibly empty) instance is
	 * still returned, exactly as before, and the error is logged.
	 */
	private WorldSavedData readFromDisk(Class <? extends WorldSavedData > clazz, String dataIdentifier)
	{
		WorldSavedData data = null;

		try
		{
			File file = this.saveHandler.getMapFileFromName(dataIdentifier);

			if (file != null && file.exists())
			{
				data = instantiate(clazz, dataIdentifier);
				FileInputStream input = null;

				try
				{
					input = new FileInputStream(file);
					NBTTagCompound root = CompressedStreamTools.readCompressed(input);
					data.readFromNBT(root.getCompoundTag(DATA_TAG));
				}
				finally
				{
					IOUtils.closeQuietly(input);
				}
			}
		}
		catch (Exception exception)
		{
			LOGGER.error("Failed to load saved data \"" + dataIdentifier + "\"", exception);
		}

		return data;
	}

	private static WorldSavedData instantiate(Class <? extends WorldSavedData > clazz, String dataIdentifier)
	{
		try
		{
			return clazz.getConstructor(new Class[] {String.class}).newInstance(new Object[] {dataIdentifier});
		}
		catch (Exception exception)
		{
			throw new RuntimeException("Failed to instantiate " + clazz.toString(), exception);
		}
	}

	/**
	 * Assigns the given String id to the given MapDataBase, removing any existing ones of the same id.
	 */
	public void setData(String dataIdentifier, WorldSavedData data)
	{
		WorldSavedData previous = this.loadedDataMap.put(dataIdentifier, data);

		if (previous != null)
		{
			this.loadedDataList.remove(previous);
		}

		this.loadedDataList.add(data);
	}

	/**
	 * Saves all dirty loaded MapDataBases to disk.
	 */
	public void saveAllData()
	{
		for (int i = 0; i < this.loadedDataList.size(); ++i)
		{
			WorldSavedData data = this.loadedDataList.get(i);

			if (data.isDirty())
			{
				this.saveData(data);
				data.setDirty(false);
			}
		}
	}

	/**
	 * Saves the given MapDataBase to disk.
	 */
	private void saveData(WorldSavedData data)
	{
		if (this.saveHandler == null)
		{
			return;
		}

		FileOutputStream output = null;

		try
		{
			File file = this.saveHandler.getMapFileFromName(data.mapName);

			if (file != null)
			{
				NBTTagCompound content = new NBTTagCompound();
				data.writeToNBT(content);
				NBTTagCompound root = new NBTTagCompound();
				root.setTag(DATA_TAG, content);
				output = new FileOutputStream(file);
				CompressedStreamTools.writeCompressed(root, output);
			}
		}
		catch (Exception exception)
		{
			LOGGER.error("Failed to save data \"" + data.mapName + "\"", exception);
		}
		finally
		{
			IOUtils.closeQuietly(output);
		}
	}

	/**
	 * Loads the idCounts Map from the 'idcounts' file.
	 */
	private void loadIdCounts()
	{
		DataInputStream input = null;

		try
		{
			this.idCounts.clear();

			if (this.saveHandler == null)
			{
				return;
			}

			File file = this.saveHandler.getMapFileFromName(ID_COUNTS_NAME);

			if (file != null && file.exists())
			{
				input = new DataInputStream(new FileInputStream(file));
				NBTTagCompound root = CompressedStreamTools.read(input);

				for (String key : root.getKeySet())
				{
					NBTBase tag = root.getTag(key);

					if (tag instanceof NBTTagShort)
					{
						this.idCounts.put(key, Short.valueOf(((NBTTagShort)tag).getShort()));
					}
				}
			}
		}
		catch (Exception exception)
		{
			LOGGER.error("Failed to load " + ID_COUNTS_NAME, exception);
		}
		finally
		{
			IOUtils.closeQuietly(input);
		}
	}

	/**
	 * Returns an unique new data id for the given prefix and saves the idCounts map to the 'idcounts' file.
	 */
	public int getUniqueDataId(String key)
	{
		Short previous = this.idCounts.get(key);
		short id = previous == null ? (short)0 : (short)(previous.shortValue() + 1);
		this.idCounts.put(key, Short.valueOf(id));
		this.saveIdCounts();
		return id;
	}

	private void saveIdCounts()
	{
		if (this.saveHandler == null)
		{
			return;
		}

		DataOutputStream output = null;

		try
		{
			File file = this.saveHandler.getMapFileFromName(ID_COUNTS_NAME);

			if (file != null)
			{
				NBTTagCompound root = new NBTTagCompound();

				for (Map.Entry<String, Short> entry : this.idCounts.entrySet())
				{
					root.setShort(entry.getKey(), entry.getValue().shortValue());
				}

				output = new DataOutputStream(new FileOutputStream(file));
				CompressedStreamTools.write(root, output);
			}
		}
		catch (Exception exception)
		{
			LOGGER.error("Failed to save " + ID_COUNTS_NAME, exception);
		}
		finally
		{
			IOUtils.closeQuietly(output);
		}
	}
}
