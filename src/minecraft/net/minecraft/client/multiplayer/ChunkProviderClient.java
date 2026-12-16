package net.minecraft.client.multiplayer;

import com.google.common.collect.Lists;
import java.util.LinkedHashSet;
import java.util.List;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.util.BlockPos;
import net.minecraft.util.IProgressUpdate;
import net.minecraft.util.LongHashMap;
import net.minecraft.world.ChunkCoordIntPair;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.EmptyChunk;
import net.minecraft.world.chunk.IChunkProvider;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class ChunkProviderClient implements IChunkProvider
{
	private static final Logger logger = LogManager.getLogger();

	/**
	 * The completely empty chunk used by ChunkProviderClient when chunkMapping doesn't contain the requested
	 * coordinates.
	 */
	private Chunk blankChunk;
	private LongHashMap<Chunk> chunkMapping = new LongHashMap();
	/**
	 * ktqsis: sustituye al ArrayList. Mantiene el orden de insercion pero permite quitar un chunk en O(1)
	 * (vanilla hacia remove() O(n) con equals(): O(n^2) al descargar decenas de chunks por tick con render
	 * distance alta). Solo se accede desde el hilo principal; Chunk no sobrescribe equals/hashCode.
	 */
	private final LinkedHashSet<Chunk> chunkListing = new LinkedHashSet<Chunk>();

	/** Reference to the World object. */
	private World worldObj;

	public ChunkProviderClient(World worldIn)
	{
		this.blankChunk = new EmptyChunk(worldIn, 0, 0);
		this.worldObj = worldIn;
	}

	/**
	 * Checks to see if a chunk exists at x, z
	 */
	public boolean chunkExists(int x, int z)
	{
		return true;
	}

	/**
	 * Unload chunk from ChunkProviderClient's hashmap. Called in response to a Packet50PreChunk with its mode field set
	 * to false
	 */
	public void unloadChunk(int x, int z)
	{
		Chunk chunk = this.provideChunk(x, z);

		if (!chunk.isEmpty())
		{
			chunk.onChunkUnload();
		}

		this.chunkMapping.remove(ChunkCoordIntPair.chunkXZ2Int(x, z));
		this.chunkListing.remove(chunk);
	}

	/**
	 * loads or generates the chunk at the chunk location specified
	 *  
	 * @param chunkX x coord of the chunk to load (block coord >> 4)
	 * @param chunkZ z coord of the chunk to load (block coord >> 4)
	 */
	public Chunk loadChunk(int chunkX, int chunkZ)
	{
		Chunk chunk = new Chunk(this.worldObj, chunkX, chunkZ);
		long key = ChunkCoordIntPair.chunkXZ2Int(chunkX, chunkZ);
		Chunk old = (Chunk)this.chunkMapping.getValueByKey(key);

		// ktqsis: si ya existia un chunk en esas coordenadas se saca de la lista
		// (vanilla lo dejaba referenciado para siempre: fuga de memoria y tick doble).
		if (old != null)
		{
			this.chunkListing.remove(old);
		}

		this.chunkMapping.add(key, chunk);
		this.chunkListing.add(chunk);
		chunk.setChunkLoaded(true);
		return chunk;
	}

	/**
	 * Will return back a chunk, if it doesn't exist and its not a MP client it will generates all the blocks for the
	 * specified chunk from the map seed and chunk seed
	 */
	public Chunk provideChunk(int x, int z)
	{
		Chunk chunk = (Chunk)this.chunkMapping.getValueByKey(ChunkCoordIntPair.chunkXZ2Int(x, z));
		return chunk == null ? this.blankChunk : chunk;
	}

	/**
	 * Two modes of operation: if passed true, save all Chunks in one go.  If passed false, save up to two chunks.
	 * Return true if all chunks have been saved.
	 */
	public boolean saveChunks(boolean saveAllChunks, IProgressUpdate progressCallback)
	{
		return true;
	}

	/**
	 * Save extra data not associated with any Chunk.  Not saved during autosave, only during world unload.  Currently
	 * unimplemented.
	 */
	public void saveExtraData()
	{
	}

	/**
	 * Unloads chunks that are marked to be unloaded. This is not guaranteed to unload every such chunk.
	 */
	public boolean unloadQueuedChunks()
	{
		// ktqsis: vanilla llama a System.currentTimeMillis() dos veces por chunk. Aqui el presupuesto
		// de 5 ms se comprueba solo hasta que se agota; despues el flag queda fijo (como en vanilla,
		// donde una vez superado siempre es true).
		final long start = System.currentTimeMillis();
		boolean over = false;

		for (Chunk chunk : this.chunkListing)
		{
			if (!over && System.currentTimeMillis() - start > 5L)
			{
				over = true;
			}

			chunk.func_150804_b(over);
		}

		final long elapsed = System.currentTimeMillis() - start;

		if (elapsed > 100L)
		{
			logger.info("Warning: Clientside chunk ticking took {} ms", new Object[] {Long.valueOf(elapsed)});
		}

		return false;
	}

	/**
	 * Returns if the IChunkProvider supports saving.
	 */
	public boolean canSave()
	{
		return false;
	}

	/**
	 * Populates chunk with ores etc etc
	 */
	public void populate(IChunkProvider chunkProvider, int x, int z)
	{
	}

	public boolean populateChunk(IChunkProvider chunkProvider, Chunk chunkIn, int x, int z)
	{
		return false;
	}

	/**
	 * Converts the instance data to a readable string.
	 */
	public String makeString()
	{
		return "MultiplayerChunkCache: " + this.chunkMapping.getNumHashElements() + ", " + this.chunkListing.size();
	}

	public List<BiomeGenBase.SpawnListEntry> getPossibleCreatures(EnumCreatureType creatureType, BlockPos pos)
	{
		return null;
	}

	public BlockPos getStrongholdGen(World worldIn, String structureName, BlockPos position)
	{
		return null;
	}

	public int getLoadedChunkCount()
	{
		return this.chunkListing.size();
	}

	public void recreateStructures(Chunk chunkIn, int x, int z)
	{
	}

	public Chunk provideChunk(BlockPos blockPosIn)
	{
		return this.provideChunk(blockPosIn.getX() >> 4, blockPosIn.getZ() >> 4);
	}
}
