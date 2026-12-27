package net.thenextlvl.hologram.plugin.service;

import java.util.UUID;
import java.util.Collection;
import org.jspecify.annotations.Nullable;
import org.bukkit.entity.Player;
import net.thenextlvl.hologram.plugin.models.PaperHologram;
import net.thenextlvl.service.hologram.feature.PrivateHolograms;
import net.thenextlvl.effect.Effect;
import net.thenextlvl.effect.paper.PaperEffects;
import net.thenextlvl.hologram.HologramProvider;
import net.thenextlvl.hologram.plugin.HologramPlugin;
import net.thenextlvl.service.hologram.Hologram;
import net.thenextlvl.service.hologram.HologramController;
import net.thenextlvl.service.hologram.HologramStyle;
import net.thenextlvl.service.hologram.line.HologramLine;
import org.bukkit.Location;
import org.bukkit.plugin.Plugin;
import org.jspecify.annotations.NullMarked;

import java.util.List;
import java.util.Optional;

@NullMarked
public final class ServiceHologramController implements HologramController, PrivateHolograms {
    private final HologramProvider provider = HologramProvider.instance();
    private final HologramPlugin plugin;

    public ServiceHologramController(final HologramPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public Optional<Hologram> getHologram(final String name) {
        return provider.getHologram(name).map(ServiceHologram::new);
    }

    @Override
    public List<Hologram> getHolograms() {
        return provider.getHolograms().<Hologram>map(ServiceHologram::new).toList();
    }

    @Override
    public boolean canDisplay(final List<? extends HologramLine> lines) {
        return lines.stream().allMatch(ServiceLines::canDisplay);
    }

    @Override
    public Effect<Hologram> createHologram(final String name, final Location location, final List<? extends HologramLine> lines) {
        return create(name, location, lines, null);
    }

    @Override
    public Effect<Hologram> createPrivateHologram(final String name, final Location location, final Collection<? extends Player> viewers, final List<? extends HologramLine> lines) {
        return create(name, location, lines, viewers.stream().map(Player::getUniqueId).toList());
    }

    private Effect<Hologram> create(final String name, final Location location, final List<? extends HologramLine> lines, @Nullable final List<UUID> viewers) {
        final var position = location.clone();
        final var content = List.<HologramLine>copyOf(lines);
        return Effect.on(PaperEffects.region(position), () -> {
            if (name.isBlank() || name.contains("/") || name.contains("\\"))
                throw new IllegalArgumentException("Not a valid name for a hologram: " + name);
            if (provider.hasHologram(name))
                throw new IllegalArgumentException("There already is a hologram with the name " + name);
            ServiceLines.requireDisplayable(content);
            final var hologram = provider.spawnHologram(name, position.clone(), created -> {
                created.setPersistent(false);
                if (viewers != null) {
                    created.setVisibleByDefault(false);
                    created.addViewers(viewers);
                }
                ServiceStyles.remember(created, HologramStyle.DEFAULT);
                ServiceLines.write(created, content, HologramStyle.DEFAULT);
            });
            return new ServiceHologram(hologram);
        });
    }

    @Override
    public Effect<Boolean> deleteHologram(final Hologram hologram) {
        if (!(hologram instanceof ServiceHologram(final var service))) return Effect.succeed(false);
        return Effect.defer(() -> Effect.on(PaperEffects.region(service.getLocation()),
                () -> {
                    if (!provider.hasHologram(service) || !provider.deleteHologram(service)) return false;
                    if (service instanceof final PaperHologram paper) ServiceClickListener.HANDLERS.remove(paper);
                    return true;
                }));
    }

    @Override
    public Plugin getPlugin() {
        return plugin;
    }

    @Override
    public String getName() {
        return "Holograms";
    }

    @Override
    public <T> Optional<T> unwrap(final Class<T> type) {
        return type.isInstance(provider) ? Optional.of(type.cast(provider)) : Optional.empty();
    }
}
