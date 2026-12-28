package net.thenextlvl.hologram.plugin.locale;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.thenextlvl.service.placeholder.Placeholders;
import org.bukkit.entity.Player;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

/**
 * Replaces the placeholders of every placeholder plugin that ServiceIO supports.
 */
@NullMarked
public final class ServicePlaceholders {
    public Component parse(final String text, @Nullable final Player player, final TagResolver tags) {
        return Placeholders.parse(text, player, tags);
    }
}
