package net.minecraft.item;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.entity.EntityList;

/**
 * Maps each spawn egg's entity (by its EntityList name) to its own item model, so every egg
 * has its own texture instead of two tinted layers.
 *
 * For a mob listed here the model is assets/minecraft/models/item/&lt;modelName&gt;.json and it should use
 * a single layer: "layer0": "items/&lt;modelName&gt;".
 */
public class SpawnEggModels
{
	/** Model used for any egg whose mob has no own model (keeps the old tinted two-layer look). */
	public static final String FALLBACK_MODEL = "spawn_egg";

	/** EntityList name -> item model name. */
	private static final Map<String, String> MODELS = new LinkedHashMap<String, String>();

	private static void add(String entityName, String modelName)
	{
		MODELS.put(entityName, modelName);
	}

	static
	{
		add("Creeper", "creeper_spawn_egg");
		add("Skeleton", "skeleton_spawn_egg");
		add("Spider", "spider_spawn_egg");
		add("Zombie", "zombie_spawn_egg");
		add("Slime", "slime_spawn_egg");
		add("Ghast", "ghast_spawn_egg");
		add("PigZombie", "zombified_piglin_spawn_egg");
		add("Enderman", "enderman_spawn_egg");
		add("CaveSpider", "cave_spider_spawn_egg");
		add("Silverfish", "silverfish_spawn_egg");
		add("Blaze", "blaze_spawn_egg");
		add("LavaSlime", "magma_cube_spawn_egg");
		add("Bat", "bat_spawn_egg");
		add("Witch", "witch_spawn_egg");
		add("Endermite", "endermite_spawn_egg");
		add("Guardian", "guardian_spawn_egg");
		add("Pig", "pig_spawn_egg");
		add("Sheep", "sheep_spawn_egg");
		add("Cow", "cow_spawn_egg");
		add("Chicken", "chicken_spawn_egg");
		add("Squid", "squid_spawn_egg");
		add("Wolf", "wolf_spawn_egg");
		add("MushroomCow", "mooshroom_spawn_egg");
		add("Ozelot", "ocelot_spawn_egg");
		add("EntityHorse", "horse_spawn_egg");
		add("Rabbit", "rabbit_spawn_egg");
		add("Villager", "villager_spawn_egg");
	}

	/**
	 * True when this entity has its own model (so no color tint must be applied to it).
	 */
	public static boolean hasOwnModel(int entityID)
	{
		String entityName = EntityList.getStringFromID(entityID);
		return entityName != null && MODELS.containsKey(entityName);
	}

	/**
	 * Item model name for the egg of the given entity id, or FALLBACK_MODEL if it has none.
	 */
	public static String getModelName(int entityID)
	{
		String entityName = EntityList.getStringFromID(entityID);
		String modelName = entityName == null ? null : MODELS.get(entityName);
		return modelName != null ? modelName : FALLBACK_MODEL;
	}

	/**
	 * Every model name the spawn egg item can use, fallback first. Used by ModelBakery to load them.
	 */
	public static List<String> getAllModelNames()
	{
		List<String> names = new ArrayList<String>();
		names.add(FALLBACK_MODEL);
		names.addAll(MODELS.values());
		return Collections.unmodifiableList(names);
	}
}