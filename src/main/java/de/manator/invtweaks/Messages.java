package de.manator.invtweaks;

import java.util.Locale;
import java.util.ResourceBundle;
import java.util.ResourceBundle.Control;

import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/** Sends messages in the language of the player's client, or in English if there is no translation. */
public final class Messages {

	private static final String BUNDLE = "de.manator.invtweaks.messages";
	private static final Control NO_FALLBACK = Control.getNoFallbackControl(Control.FORMAT_PROPERTIES);

	private Messages() {
	}

	public static void send(CommandSender receiver, String key, Object... args) {
		sendText(receiver, get(receiver, key).formatted(args));
	}

	public static String get(CommandSender reader, String key) {
		return bundle(reader).getString(key);
	}

	/** Tells the receiver that the feature with the given key was turned on or off. */
	public static void sendState(CommandSender receiver, String feature, boolean enabled) {
		ResourceBundle bundle = bundle(receiver);
		sendText(receiver, (enabled ? ChatColor.GREEN : ChatColor.RED)
				+ bundle.getString(enabled ? "enabled" : "disabled").formatted(bundle.getString(feature)));
	}

	private static void sendText(CommandSender receiver, String text) {
		receiver.sendMessage("[InvTweaks] " + text);
	}

	private static ResourceBundle bundle(CommandSender receiver) {
		Locale locale = receiver instanceof Player player
				? Locale.forLanguageTag(player.getLocale().replace('_', '-'))
				: Locale.ENGLISH;
		return ResourceBundle.getBundle(BUNDLE, locale, Messages.class.getClassLoader(), NO_FALLBACK);
	}

}
