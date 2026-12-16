package net.minecraft.client.resources;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.IllegalFormatException;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import net.minecraft.util.ResourceLocation;
import org.apache.commons.io.IOUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Translation store. Loads {@code lang/<code>.lang} and {@code lang/<code>.json}
 * for every language in the fallback chain and every resource domain, merging
 * everything into one map so that a lookup is a single {@code HashMap.get}.
 *
 * <p>Priority, lowest to highest (last write wins): for each language in the
 * list, for each domain ({@code minecraft} first, then alphabetical), for each
 * resource pack: the {@code .lang} file, then the {@code .json} file.
 *
 * <p>Accepted JSON shapes (colour codes such as the section-sign codes are kept as is):
 * <pre>
 * Flat:      { "item.diamond.name": "Diamante" }
 * Extended:  { "meta": { ... }, "translations": { "item.diamond.name": "Diamante" } }
 * Nested:    { "item": { "diamond": { "name": "Diamante" } } }   (becomes item.diamond.name)
 * </pre>
 * Non-string values (arrays, nulls) are ignored.
 */
public class Locale
{
	private static final Logger LOGGER = LogManager.getLogger();
	/** Matches %d, %3$d, %.2f ... so they can be rewritten to %s and never make String.format throw. */
	private static final Pattern NUMERIC_FORMAT = Pattern.compile("%(\\d+\\$)?[\\d.]*[df]");
	private static final String DEFAULT_DOMAIN = "minecraft";
	private static final char BOM = (char)0xFEFF;
	/** "minecraft" first so other domains can override it, the rest alphabetical, so the order is deterministic. */
	private static final Comparator<String> DOMAIN_ORDER = (a, b) ->
	{
		boolean aDefault = DEFAULT_DOMAIN.equals(a);
		boolean bDefault = DEFAULT_DOMAIN.equals(b);
		return aDefault != bDefault ? (aDefault ? -1 : 1) : a.compareTo(b);
	};

	/** Replaced as a whole on every reload, never mutated afterwards. */
	volatile Map<String, String> properties = new HashMap<String, String>();
	private volatile boolean unicode;

	/**
	 * For each language $L (index 0 = lowest priority) and domain $D, loads $D:lang/$L.lang and $D:lang/$L.json
	 */
	public synchronized void loadLocaleDataFiles(IResourceManager resourceManager, List<String> languageList)
	{
		long start = System.nanoTime();
		List<String> domains = new ArrayList<String>(resourceManager.getResourceDomains());
		Collections.sort(domains, DOMAIN_ORDER);
		Map<String, String> merged = new HashMap<String, String>(8192);
		int files = 0;

		for (String language : languageList)
		{
			for (String domain : domains)
			{
				files += this.loadFiles(resourceManager, domain, "lang/" + language + ".lang", false, merged);
				files += this.loadFiles(resourceManager, domain, "lang/" + language + ".json", true, merged);
			}
		}

		this.unicode = isMostlyUnicode(merged);
		this.properties = merged;
		LOGGER.debug("Loaded {} translations from {} files in {} ms", merged.size(), files, (System.nanoTime() - start) / 1000000L);
	}

	public boolean isUnicode()
	{
		return this.unicode;
	}

	/**
	 * Unicode font is used when more than 10% of the characters are outside Latin-1.
	 */
	private static boolean isMostlyUnicode(Map<String, String> translations)
	{
		long total = 0L;
		long nonLatin = 0L;

		for (String s : translations.values())
		{
			int length = s.length();
			total += length;

			for (int i = 0; i < length; ++i)
			{
				if (s.charAt(i) >= 256)
				{
					++nonLatin;
				}
			}
		}

		return total > 0L && nonLatin * 10L > total;
	}

	/**
	 * Reads every pack's copy of one file. A broken file is logged and skipped, it never blocks the others.
	 *
	 * @return how many files were read successfully
	 */
	private int loadFiles(IResourceManager resourceManager, String domain, String path, boolean json, Map<String, String> target)
	{
		ResourceLocation location = new ResourceLocation(domain, path);
		List<IResource> resources;

		try
		{
			resources = resourceManager.getAllResources(location);
		}
		catch (IOException e)
		{
			return 0;
		}

		int read = 0;

		for (IResource resource : resources)
		{
			try (InputStream stream = resource.getInputStream())
			{
				if (json)
				{
					this.parseJson(stream, target);
				}
				else
				{
					this.parseLang(stream, target);
				}

				++read;
			}
			catch (Exception e)
			{
				LOGGER.warn("Skipping {} from {}: {}", location, resource.getResourcePackName(), e.toString());
			}
		}

		return read;
	}

	private void parseLang(InputStream stream, Map<String, String> target) throws IOException
	{
		boolean first = true;

		for (String line : IOUtils.readLines(stream, StandardCharsets.UTF_8))
		{
			if (first)
			{
				first = false;

				if (!line.isEmpty() && line.charAt(0) == BOM)
				{
					line = line.substring(1);
				}
			}

			if (line.isEmpty() || line.charAt(0) == '#')
			{
				continue;
			}

			int equals = line.indexOf('=');

			if (equals > 0)
			{
				target.put(line.substring(0, equals), fixFormat(line.substring(equals + 1)));
			}
		}
	}

	private void parseJson(InputStream stream, Map<String, String> target) throws IOException
	{
		String text = IOUtils.toString(stream, StandardCharsets.UTF_8);

		if (!text.isEmpty() && text.charAt(0) == BOM)
		{
			text = text.substring(1);
		}

		JsonElement element = new JsonParser().parse(text);

		if (!element.isJsonObject())
		{
			throw new JsonParseException("Root is not an object");
		}

		JsonObject root = element.getAsJsonObject();
		JsonElement translations = root.get("translations");

		if (translations != null && translations.isJsonObject())
		{
			flatten("", translations.getAsJsonObject(), target, false);
		}
		else
		{
			flatten("", root, target, true);
		}
	}

	private static void flatten(String prefix, JsonObject object, Map<String, String> target, boolean skipMeta)
	{
		for (Map.Entry<String, JsonElement> entry : object.entrySet())
		{
			JsonElement value = entry.getValue();

			if (skipMeta && value.isJsonObject() && "meta".equals(entry.getKey()))
			{
				continue;
			}

			String key = prefix.isEmpty() ? entry.getKey() : prefix + '.' + entry.getKey();

			if (value.isJsonPrimitive())
			{
				target.put(key, fixFormat(value.getAsString()));
			}
			else if (value.isJsonObject())
			{
				flatten(key, value.getAsJsonObject(), target, false);
			}
		}
	}

	private static String fixFormat(String value)
	{
		return value.indexOf('%') < 0 ? value : NUMERIC_FORMAT.matcher(value).replaceAll("%$1s");
	}

	/**
	 * Returns the translation, or the key itself if the key could not be translated.
	 */
	private String translateKeyPrivate(String translateKey)
	{
		String s = this.properties.get(translateKey);
		return s == null ? translateKey : s;
	}

	/**
	 * Calls String.format(translateKey(key), params)
	 */
	public String formatMessage(String translateKey, Object[] parameters)
	{
		String s = this.translateKeyPrivate(translateKey);

		try
		{
			return String.format(s, parameters);
		}
		catch (IllegalFormatException e)
		{
			return "Format error: " + s;
		}
	}
}