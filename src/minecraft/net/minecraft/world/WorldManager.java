package net.minecraft.world;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.play.server.S25PacketBlockBreakAnim;
import net.minecraft.network.play.server.S28PacketEffect;
import net.minecraft.network.play.server.S29PacketSoundEffect;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.BlockPos;

public class WorldManager implements IWorldAccess
{
	/** Default distance (in blocks) within which a sound is sent to players. */
	private static final double BASE_SOUND_RANGE = 16.0D;

	/** Distance (in blocks) within which world events (aux SFX) are sent. */
	private static final double AUX_SFX_RANGE = 64.0D;

	/** Squared distance (32 blocks) within which block-break progress is sent to other players. */
	private static final double BREAK_PROGRESS_RANGE_SQ = 1024.0D;

	/** Reference to the MinecraftServer object. */
	private MinecraftServer mcServer;

	/** The WorldServer object. */
	private WorldServer theWorldServer;

	public WorldManager(MinecraftServer mcServerIn, WorldServer worldServerIn)
	{
		this.mcServer = mcServerIn;
		this.theWorldServer = worldServerIn;
	}

	private int dimensionId()
	{
		return this.theWorldServer.provider.getDimensionId();
	}

	/** Loud sounds (volume > 1) carry further than the default range. */
	private static double soundRange(float volume)
	{
		return volume > 1.0F ? (double)(16.0F * volume) : BASE_SOUND_RANGE;
	}

	public void spawnParticle(int particleID, boolean ignoreRange, double xCoord, double yCoord, double zCoord, double xOffset, double yOffset, double zOffset, int... parameters)
	{
	}

	/**
	 * Called on all IWorldAccesses when an entity is created or loaded. On client worlds, starts downloading any
	 * necessary textures. On server worlds, adds the entity to the entity tracker.
	 */
	public void onEntityAdded(Entity entityIn)
	{
		this.theWorldServer.getEntityTracker().trackEntity(entityIn);
	}

	/**
	 * Called on all IWorldAccesses when an entity is unloaded or destroyed. On client worlds, releases any downloaded
	 * textures. On server worlds, removes the entity from the entity tracker.
	 */
	public void onEntityRemoved(Entity entityIn)
	{
		this.theWorldServer.getEntityTracker().untrackEntity(entityIn);
		this.theWorldServer.getScoreboard().func_181140_a(entityIn);
	}

	/**
	 * Plays the specified sound. Arg: soundName, x, y, z, volume, pitch
	 */
	public void playSound(String soundName, double x, double y, double z, float volume, float pitch)
	{
		this.mcServer.getConfigurationManager().sendToAllNear(x, y, z, soundRange(volume), this.dimensionId(), new S29PacketSoundEffect(soundName, x, y, z, volume, pitch));
	}

	/**
	 * Plays sound to all near players except the player reference given
	 */
	public void playSoundToNearExcept(EntityPlayer except, String soundName, double x, double y, double z, float volume, float pitch)
	{
		this.mcServer.getConfigurationManager().sendToAllNearExcept(except, x, y, z, soundRange(volume), this.dimensionId(), new S29PacketSoundEffect(soundName, x, y, z, volume, pitch));
	}

	/**
	 * On the client, re-renders all blocks in this range, inclusive. On the server, does nothing. Args: min x, min y,
	 * min z, max x, max y, max z
	 */
	public void markBlockRangeForRenderUpdate(int x1, int y1, int z1, int x2, int y2, int z2)
	{
	}

	public void markBlockForUpdate(BlockPos pos)
	{
		this.theWorldServer.getPlayerManager().markBlockForUpdate(pos);
	}

	public void notifyLightSet(BlockPos pos)
	{
	}

	public void playRecord(String recordName, BlockPos blockPosIn)
	{
	}

	public void playAuxSFX(EntityPlayer player, int sfxType, BlockPos blockPosIn, int data)
	{
		this.mcServer.getConfigurationManager().sendToAllNearExcept(player, (double)blockPosIn.getX(), (double)blockPosIn.getY(), (double)blockPosIn.getZ(), AUX_SFX_RANGE, this.dimensionId(), new S28PacketEffect(sfxType, blockPosIn, data, false));
	}

	public void broadcastSound(int soundID, BlockPos pos, int data)
	{
		this.mcServer.getConfigurationManager().sendPacketToAllPlayers(new S28PacketEffect(soundID, pos, data, true));
	}

	public void sendBlockBreakProgress(int breakerId, BlockPos pos, int progress)
	{
		S25PacketBlockBreakAnim packet = null;

		for (EntityPlayerMP player : this.mcServer.getConfigurationManager().getPlayerList())
		{
			if (player != null && player.worldObj == this.theWorldServer && player.getEntityId() != breakerId)
			{
				double dx = (double)pos.getX() - player.posX;
				double dy = (double)pos.getY() - player.posY;
				double dz = (double)pos.getZ() - player.posZ;

				if (dx * dx + dy * dy + dz * dz < BREAK_PROGRESS_RANGE_SQ)
				{
					if (packet == null)
					{
						// The packet is identical for every receiver, so it is built once and only if needed.
						packet = new S25PacketBlockBreakAnim(breakerId, pos, progress);
					}

					player.playerNetServerHandler.sendPacket(packet);
				}
			}
		}
	}
}
