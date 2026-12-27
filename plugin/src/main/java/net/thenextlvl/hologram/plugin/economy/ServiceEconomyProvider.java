package net.thenextlvl.hologram.plugin.economy;

import net.kyori.adventure.text.Component;
import net.thenextlvl.service.Services;
import net.thenextlvl.service.economy.EconomyController;
import net.thenextlvl.service.economy.TransactionResult;
import net.thenextlvl.service.economy.currency.Currency;
import org.bukkit.entity.Player;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

@NullMarked
public final class ServiceEconomyProvider implements EconomyProvider {
    private Optional<EconomyController> getController() {
        return Services.find(EconomyController.class);
    }

    private Currency getCurrency(final EconomyController controller, @Nullable final String name) {
        return Optional.ofNullable(name).flatMap(controller::getCurrency).orElseGet(controller::getDefaultCurrency);
    }

    @Override
    public Component format(final Locale locale, @Nullable final String currency, final double amount) {
        return getController().map(controller -> getCurrency(controller, currency).format(BigDecimal.valueOf(amount), locale))
                .orElseGet(() -> Component.text(String.format(locale, "%.2f", amount)));
    }

    @Override
    public CompletableFuture<Boolean> withdraw(final Player player, @Nullable final String currency, final double amount) {
        return getController().map(controller -> {
            final var resolved = getCurrency(controller, currency);
            return controller.getAccount(player).withdraw(resolved.round(BigDecimal.valueOf(amount)), resolved)
                    .map(TransactionResult::successful).toFuture();
        }).orElseGet(() -> CompletableFuture.completedFuture(false));
    }

    @Override
    public boolean currencyExists(final String currency) {
        return getController().flatMap(controller -> controller.getCurrency(currency)).isPresent();
    }

    @Override
    public Stream<String> getCurrencies() {
        return getController().stream().flatMap(controller -> controller.getCurrencies().stream()).map(Currency::getName);
    }
}
