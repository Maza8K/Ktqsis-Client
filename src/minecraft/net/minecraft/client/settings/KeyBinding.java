package net.minecraft.client.settings;

import com.google.common.collect.Lists;
import com.google.common.collect.Sets;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.IntHashMap;

public class KeyBinding implements Comparable<KeyBinding>
{
	private static final List<KeyBinding> keybindArray = Lists.<KeyBinding>newArrayList();
	private static final IntHashMap<KeyBinding> hash = new IntHashMap();
	private static final Set<String> keybindSet = Sets.<String>newHashSet();
	private final String keyDescription;
	private final int keyCodeDefault;
	private final String keyCategory;
	private int keyCode;

	/** Is the key held down? */
	private boolean pressed;
	private int pressTime;

	/**
	 * ktqsis: descripciones de las teclas que funcionan en modo alternar.
	 * Se pueden anadir otras, por ejemplo "key.sneak" para agacharse.
	 */
	private static final Set<String> TOGGLE_KEYS = new HashSet<String>(Arrays.asList("key.sprint"));

	/** Teclas que nunca pueden alternarse, aunque esten en la lista anterior. */
	private static final Set<String> NEVER_TOGGLE = new HashSet<String>(Arrays.asList("key.attack", "key.use"));

	/** Bindings que estan alternados como activos. */
	private static final Set<KeyBinding> toggledOn = new HashSet<KeyBinding>();

	private static boolean isToggleable(String description)
	{
		return TOGGLE_KEYS.contains(description) && !NEVER_TOGGLE.contains(description);
	}

	/**
	 * Cada pulsacion de la tecla (flanco de bajada) invierte el estado alternado.
	 * No se ejecuta mientras hay una pantalla abierta, para no activar cosas al escribir en el chat.
	 */
	private static void toggleOnPress(int keyCode)
	{
		if (keyCode == 0 || Minecraft.getMinecraft().currentScreen != null)
		{
			return;
		}

		KeyBinding keybinding = (KeyBinding)hash.lookup(keyCode);

		if (keybinding == null || !isToggleable(keybinding.keyDescription))
		{
			return;
		}

		if (!toggledOn.remove(keybinding))
		{
			toggledOn.add(keybinding);
		}
	}

	public static void onTick(int keyCode)
	{
		toggleOnPress(keyCode);

		if (keyCode != 0)
		{
			KeyBinding keybinding = (KeyBinding)hash.lookup(keyCode);

			if (keybinding != null)
			{
				++keybinding.pressTime;
			}
		}
	}

	public static void setKeyBindState(int keyCode, boolean pressed)
	{
		if (keyCode != 0)
		{
			KeyBinding keybinding = (KeyBinding)hash.lookup(keyCode);

			if (keybinding != null)
			{
				keybinding.pressed = pressed;
			}
		}
	}

	public static void unPressAllKeys()
	{
		for (KeyBinding keybinding : keybindArray)
		{
			keybinding.unpressKey();
		}
	}

	public static void resetKeyBindingArrayAndHash()
	{
		hash.clearMap();

		for (KeyBinding keybinding : keybindArray)
		{
			hash.addKey(keybinding.keyCode, keybinding);
		}
	}

	public static Set<String> getKeybinds()
	{
		return keybindSet;
	}

	public KeyBinding(String description, int keyCode, String category)
	{
		this.keyDescription = description;
		this.keyCode = keyCode;
		this.keyCodeDefault = keyCode;
		this.keyCategory = category;
		keybindArray.add(this);
		hash.addKey(keyCode, this);
		keybindSet.add(category);
	}

	/**
	 * Returns true if the key is pressed (used for continuous querying). Should be used in tickers.
	 */
	public boolean isKeyDown()
	{
		// ktqsis: para teclas alternables devuelve el estado alternado; el resto, vanilla.
		if (isToggleable(this.keyDescription))
		{
			return toggledOn.contains(this);
		}

		return this.pressed;
	}

	public String getKeyCategory()
	{
		return this.keyCategory;
	}

	/**
	 * Returns true on the initial key press. For continuous querying use {@link isKeyDown()}. Should be used in key
	 * events.
	 */
	public boolean isPressed()
	{
		if (this.pressTime == 0)
		{
			return false;
		}
		else
		{
			--this.pressTime;
			return true;
		}
	}

	private void unpressKey()
	{
		this.pressTime = 0;
		this.pressed = false;
	}

	public String getKeyDescription()
	{
		return this.keyDescription;
	}

	public int getKeyCodeDefault()
	{
		return this.keyCodeDefault;
	}

	public int getKeyCode()
	{
		return this.keyCode;
	}

	public void setKeyCode(int keyCode)
	{
		this.keyCode = keyCode;
	}

	public int compareTo(KeyBinding p_compareTo_1_)
	{
		int i = I18n.format(this.keyCategory, new Object[0]).compareTo(I18n.format(p_compareTo_1_.keyCategory, new Object[0]));

		if (i == 0)
		{
			i = I18n.format(this.keyDescription, new Object[0]).compareTo(I18n.format(p_compareTo_1_.keyDescription, new Object[0]));
		}

		return i;
	}
}
