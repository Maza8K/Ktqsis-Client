package net.minecraft.client.renderer.chunk;

import com.google.common.collect.Lists;
import com.google.common.collect.Queues;
import com.google.common.util.concurrent.Futures;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.common.util.concurrent.ListenableFutureTask;
import com.google.common.util.concurrent.ThreadFactoryBuilder;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ThreadFactory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RegionRenderCacheBuilder;
import net.minecraft.client.renderer.VertexBufferUploader;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.WorldVertexBufferUploader;
import net.minecraft.client.renderer.vertex.VertexBuffer;
import net.minecraft.util.EnumWorldBlockLayer;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.lwjgl.opengl.GL11;

public class ChunkRenderDispatcher
{
	private static final long MIN_UPLOAD_NANOS = 2500000L;
	private static final int MAX_UPLOADS = 64;
	private static final Logger logger = LogManager.getLogger();
	private static final ThreadFactory threadFactory = (new ThreadFactoryBuilder()).setNameFormat("Chunk Batcher %d").setDaemon(true).build();
	private final List<ChunkRenderWorker> listThreadedWorkers = Lists.<ChunkRenderWorker>newArrayList();
	private final BlockingQueue<ChunkCompileTaskGenerator> queueChunkUpdates = Queues.<ChunkCompileTaskGenerator>newArrayBlockingQueue(100);
	private final BlockingQueue<RegionRenderCacheBuilder> queueFreeRenderBuilders = Queues.<RegionRenderCacheBuilder>newArrayBlockingQueue(5);
	private final WorldVertexBufferUploader worldVertexUploader = new WorldVertexBufferUploader();
	private final VertexBufferUploader vertexUploader = new VertexBufferUploader();
	private final Queue < ListenableFutureTask<? >> queueChunkUploads = Queues. < ListenableFutureTask<? >> newArrayDeque();
	private final ChunkRenderWorker renderWorker;

	public ChunkRenderDispatcher()
	{
		// Chunk meshing is CPU bound: use a third worker when there are at least 4 cores (the main thread keeps one).
		int workerCount = Runtime.getRuntime().availableProcessors() >= 4 ? 3 : 2;

		for (int i = 0; i < workerCount; ++i)
		{
			ChunkRenderWorker chunkrenderworker = new ChunkRenderWorker(this);
			Thread thread = threadFactory.newThread(chunkrenderworker);
			thread.start();
			this.listThreadedWorkers.add(chunkrenderworker);
		}

		for (int j = 0; j < 5; ++j)
		{
			this.queueFreeRenderBuilders.add(new RegionRenderCacheBuilder());
		}

		this.renderWorker = new ChunkRenderWorker(this, new RegionRenderCacheBuilder());
	}

	public String getDebugInfo()
	{
		return String.format("pC: %03d, pU: %1d, aB: %1d", new Object[] {Integer.valueOf(this.queueChunkUpdates.size()), Integer.valueOf(this.queueChunkUploads.size()), Integer.valueOf(this.queueFreeRenderBuilders.size())});
	}

	/**
	 * Sube chunks a la GPU fuera del monitor (no bloquea a los hilos que encolan) y con un presupuesto minimo
	 * de tiempo: vanilla procesaba UNA tarea por frame cuando el limite ya habia vencido, y la carga de chunks
	 * se arrastraba a pocos FPS. Subir el minimo = carga mas rapida, frames algo mas largos mientras carga.
	 */
	public boolean runChunkUploads(long finishTimeNano)
	{
		long floor = System.nanoTime() + MIN_UPLOAD_NANOS;
		long deadline = finishTimeNano != 0L && finishTimeNano - floor > 0L ? finishTimeNano : floor;
		boolean ran = false;

		for (int i = 0; i < MAX_UPLOADS; ++i)
		{
			ListenableFutureTask<?> task;

			synchronized (this.queueChunkUploads)
			{
				task = this.queueChunkUploads.poll();
			}

			if (task == null)
			{
				break;
			}

			task.run();
			ran = true;

			if (deadline - System.nanoTime() < 0L)
			{
				break;
			}
		}

		return ran;
	}

	public boolean updateChunkLater(RenderChunk chunkRenderer)
	{
		chunkRenderer.getLockCompileTask().lock();
		boolean flag1;

		try
		{
			final ChunkCompileTaskGenerator chunkcompiletaskgenerator = chunkRenderer.makeCompileTaskChunk();
			chunkcompiletaskgenerator.addFinishRunnable(new Runnable()
			{
				public void run()
				{
					ChunkRenderDispatcher.this.queueChunkUpdates.remove(chunkcompiletaskgenerator);
				}
			});
			boolean flag = this.queueChunkUpdates.offer(chunkcompiletaskgenerator);

			if (!flag)
			{
				chunkcompiletaskgenerator.finish();
			}

			flag1 = flag;
		}
		finally
		{
			chunkRenderer.getLockCompileTask().unlock();
		}

		return flag1;
	}

	public boolean updateChunkNow(RenderChunk chunkRenderer)
	{
		chunkRenderer.getLockCompileTask().lock();
		boolean flag;

		try
		{
			ChunkCompileTaskGenerator chunkcompiletaskgenerator = chunkRenderer.makeCompileTaskChunk();

			try
			{
				this.renderWorker.processTask(chunkcompiletaskgenerator);
			}
			catch (InterruptedException var7)
			{
				;
			}

			flag = true;
		}
		finally
		{
			chunkRenderer.getLockCompileTask().unlock();
		}

		return flag;
	}

	public void stopChunkUpdates()
	{
		this.clearChunkUpdates();

		while (this.runChunkUploads(0L))
		{
			;
		}

		List<RegionRenderCacheBuilder> list = Lists.<RegionRenderCacheBuilder>newArrayList();

		while (((List)list).size() != 5)
		{
			try
			{
				list.add(this.allocateRenderBuilder());
			}
			catch (InterruptedException var3)
			{
				;
			}
		}

		this.queueFreeRenderBuilders.addAll(list);
	}

	public void freeRenderBuilder(RegionRenderCacheBuilder p_178512_1_)
	{
		this.queueFreeRenderBuilders.add(p_178512_1_);
	}

	public RegionRenderCacheBuilder allocateRenderBuilder() throws InterruptedException
	{
		return (RegionRenderCacheBuilder)this.queueFreeRenderBuilders.take();
	}

	public ChunkCompileTaskGenerator getNextChunkUpdate() throws InterruptedException
	{
		return (ChunkCompileTaskGenerator)this.queueChunkUpdates.take();
	}

	public boolean updateTransparencyLater(RenderChunk chunkRenderer)
	{
		chunkRenderer.getLockCompileTask().lock();
		boolean flag;

		try
		{
			final ChunkCompileTaskGenerator chunkcompiletaskgenerator = chunkRenderer.makeCompileTaskTransparency();

			if (chunkcompiletaskgenerator == null)
			{
				flag = true;
				return flag;
			}

			chunkcompiletaskgenerator.addFinishRunnable(new Runnable()
			{
				public void run()
				{
					ChunkRenderDispatcher.this.queueChunkUpdates.remove(chunkcompiletaskgenerator);
				}
			});
			flag = this.queueChunkUpdates.offer(chunkcompiletaskgenerator);
		}
		finally
		{
			chunkRenderer.getLockCompileTask().unlock();
		}

		return flag;
	}

	public ListenableFuture<Object> uploadChunk(final EnumWorldBlockLayer player, final WorldRenderer p_178503_2_, final RenderChunk chunkRenderer, final CompiledChunk compiledChunkIn)
	{
		if (Minecraft.getMinecraft().isCallingFromMinecraftThread())
		{
			if (OpenGlHelper.useVbo())
			{
				this.uploadVertexBuffer(p_178503_2_, chunkRenderer.getVertexBufferByLayer(player.ordinal()));
			}
			else
			{
				this.uploadDisplayList(p_178503_2_, ((ListedRenderChunk)chunkRenderer).getDisplayList(player, compiledChunkIn), chunkRenderer);
			}

			p_178503_2_.setTranslation(0.0D, 0.0D, 0.0D);
			return Futures.<Object>immediateFuture((Object)null);
		}
		else
		{
			ListenableFutureTask<Object> listenablefuturetask = ListenableFutureTask.<Object>create(new Runnable()
			{
				public void run()
				{
					ChunkRenderDispatcher.this.uploadChunk(player, p_178503_2_, chunkRenderer, compiledChunkIn);
				}
			}, (Object)null);

			synchronized (this.queueChunkUploads)
			{
				this.queueChunkUploads.add(listenablefuturetask);
				return listenablefuturetask;
			}
		}
	}

	private void uploadDisplayList(WorldRenderer p_178510_1_, int p_178510_2_, RenderChunk chunkRenderer)
	{
		GL11.glNewList(p_178510_2_, GL11.GL_COMPILE);
		GlStateManager.pushMatrix();
		chunkRenderer.multModelviewMatrix();
		this.worldVertexUploader.draw(p_178510_1_);
		GlStateManager.popMatrix();
		GL11.glEndList();
	}

	private void uploadVertexBuffer(WorldRenderer p_178506_1_, VertexBuffer vertexBufferIn)
	{
		this.vertexUploader.setVertexBuffer(vertexBufferIn);
		this.vertexUploader.draw(p_178506_1_);
	}

	public void clearChunkUpdates()
	{
		while (!this.queueChunkUpdates.isEmpty())
		{
			ChunkCompileTaskGenerator chunkcompiletaskgenerator = (ChunkCompileTaskGenerator)this.queueChunkUpdates.poll();

			if (chunkcompiletaskgenerator != null)
			{
				chunkcompiletaskgenerator.finish();
			}
		}
	}
}