package net.minecraft.util;

import net.minecraft.client.Minecraft;

public class Timer
{
	/** Never run more than this many game ticks in a single frame (avoids the "spiral of death"). */
	private static final int MAX_CATCH_UP_TICKS = 10;

	/** How often (in ms of system clock) the high resolution clock is re-synchronised. */
	private static final long CLOCK_SYNC_INTERVAL_MS = 1000L;

	/** How quickly the sync ratio follows the measured drift (0..1). */
	private static final double CLOCK_SYNC_SMOOTHING = 0.2D;

	/** The number of timer ticks per second of real time */
	float ticksPerSecond;

	/** High-resolution clock reading at the last updateTimer() call, in seconds. */
	private double lastHRTime;

	/** How many full ticks have turned over since the last call to updateTimer(), capped at 10. */
	public int elapsedTicks;

	/** Partial tick (0.0 - 1.0) for rendering. Frozen while the display is paused to avoid jitter. */
	public float renderPartialTicks;

	/** Multiplier to make the game go faster or slower. 0.5 = half speed. */
	public float timerSpeed = 1.0F;

	/** How much time has elapsed since the last tick, in ticks (0.0 - 1.0). */
	public float elapsedPartialTicks;

	/** System clock reading at the last sync, in milliseconds. */
	private long lastSyncSysClock;

	/** High-resolution clock reading at the last sync, in milliseconds. */
	private long lastSyncHRClock;

	/** Milliseconds of system clock accumulated since the last sync. */
	private long counter;

	/** Ratio used to keep the high-resolution clock aligned with the system clock. */
	private double timeSyncAdjustment = 1.0D;

	public Timer(float tps)
	{
		this.ticksPerSecond = tps;
		this.lastSyncSysClock = Minecraft.getSystemTime();
		this.lastSyncHRClock = nanoTimeMillis();
		// Start from "now" so the very first frame does not see a huge time jump.
		this.lastHRTime = (double)this.lastSyncHRClock / 1000.0D;
	}

	public float getTicksPerSecond()
	{
		return this.ticksPerSecond;
	}

	private static long nanoTimeMillis()
	{
		return System.nanoTime() / 1000000L;
	}

	/**
	 * Updates all fields of the Timer using the current time
	 */
	public void updateTimer()
	{
		long sysNow = Minecraft.getSystemTime();
		long sysDelta = sysNow - this.lastSyncSysClock;
		long hrNowMs = nanoTimeMillis();
		double hrNow = (double)hrNowMs / 1000.0D;

		if (sysDelta <= 1000L && sysDelta >= 0L)
		{
			this.counter += sysDelta;

			if (this.counter > CLOCK_SYNC_INTERVAL_MS)
			{
				long hrDelta = hrNowMs - this.lastSyncHRClock;
				double measuredRatio = (double)this.counter / (double)hrDelta;
				this.timeSyncAdjustment += (measuredRatio - this.timeSyncAdjustment) * CLOCK_SYNC_SMOOTHING;
				this.lastSyncHRClock = hrNowMs;
				this.counter = 0L;
			}

			if (this.counter < 0L)
			{
				this.lastSyncHRClock = hrNowMs;
			}
		}
		else
		{
			// The system clock jumped (suspend, clock change...): resynchronise.
			this.lastHRTime = hrNow;
		}

		this.lastSyncSysClock = sysNow;
		double elapsedSeconds = (hrNow - this.lastHRTime) * this.timeSyncAdjustment;
		this.lastHRTime = hrNow;
		elapsedSeconds = MathHelper.clamp_double(elapsedSeconds, 0.0D, 1.0D);
		this.elapsedPartialTicks = (float)((double)this.elapsedPartialTicks + elapsedSeconds * (double)this.timerSpeed * (double)this.ticksPerSecond);
		this.elapsedTicks = (int)this.elapsedPartialTicks;
		this.elapsedPartialTicks -= (float)this.elapsedTicks;

		if (this.elapsedTicks > MAX_CATCH_UP_TICKS)
		{
			this.elapsedTicks = MAX_CATCH_UP_TICKS;
		}

		this.renderPartialTicks = this.elapsedPartialTicks;
	}
}