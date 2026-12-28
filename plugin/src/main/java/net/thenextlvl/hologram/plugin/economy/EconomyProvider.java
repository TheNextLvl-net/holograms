package net.thenextlvl.hologram.plugin.economy;

import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.identity.Identity;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

@NullMarked
public interface EconomyProvider {
    default Component format(final Audience audience, @Nullable final String currency, final double amount) {
        return format(audience.get(Identity.LOCALE).orElse(Locale.US), currency, amount);
    }

    Component format(final Locale locale, @Nullable final String currency, final double amount);

    CompletableFuture<Boolean> withdraw(Player player, @Nullable final String currency, double amount);

    boolean currencyExists(String currency);

    Stream<String> getCurrencies();
}
