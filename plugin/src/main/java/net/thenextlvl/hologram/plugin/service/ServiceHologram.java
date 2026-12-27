package net.thenextlvl.hologram.plugin.service;

import java.util.Map;
import org.bukkit.plugin.Plugin;
import net.thenextlvl.service.hologram.action.HologramClick;
import net.thenextlvl.service.hologram.action.ClickType;
import net.thenextlvl.service.hologram.action.ClickAction;
import net.thenextlvl.service.hologram.feature.ClickActions;
import net.thenextlvl.service.hologram.feature.Clickable;
import net.thenextlvl.effect.Effect;
import net.thenextlvl.effect.paper.PaperEffects;
import net.thenextlvl.hologram.plugin.models.PaperHologram;
import net.thenextlvl.service.hologram.Hologram;
import net.thenextlvl.service.hologram.HologramStyle;
import net.thenextlvl.service.hologram.feature.Pages;
import net.thenextlvl.service.hologram.feature.Persistence;
import net.thenextlvl.service.hologram.feature.Styling;
import net.thenextlvl.service.hologram.feature.ViewPermission;
import net.thenextlvl.service.hologram.feature.Viewers;
import net.thenextlvl.service.hologram.line.HologramLine;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;

@NullMarked
record ServiceHologram(net.thenextlvl.hologram.Hologram hologram) implements Hologram, Pages, Persistence, Viewers, ViewPermission, Styling, Clickable, ClickActions {
    @Override
    public String getName() {
        return hologram.getName();
    }

    @Override
    public Location getLocation() {
        return hologram.getLocation();
    }

    @Override
    public Effect<Boolean> teleport(final Location location) {
        final var target = location.clone();
        return changeAsync(() -> hologram.teleportAsync(target.clone()));
    }

    @Override
    public List<HologramLine> getLines() {
        return ServiceLines.read(hologram, getStyle());
    }

    @Override
    public Effect<Boolean> editLines(final Consumer<? super List<HologramLine>> change) {
        return change(() -> {
            final var before = getLines();
            final var lines = new ArrayList<>(before);
            change.accept(lines);
            if (lines.equals(before)) return false;
            ServiceLines.requireDisplayable(lines);
            final var style = getStyle();
            ServiceStyles.remember(hologram, style);
            ServiceLines.write(hologram, lines, style);
            updateVisibility();
            return true;
        });
    }

    @Override
    public List<List<HologramLine>> getPages() {
        final var style = getStyle();
        return hologram.getPages().stream().map(page -> ServiceLines.read(page, style)).toList();
    }

    @Override
    public Effect<Boolean> setPages(final List<? extends List<? extends HologramLine>> pages) {
        final var target = pages.isEmpty() ? List.of(List.<HologramLine>of())
                : pages.stream().map(page -> List.<HologramLine>copyOf(page)).toList();
        return change(() -> {
            if (getPages().equals(target)) return false;
            target.forEach(ServiceLines::requireDisplayable);
            final var style = getStyle();
            ServiceStyles.remember(hologram, style);
            while (hologram.getPageCount() > target.size()) hologram.removePage(hologram.getPageCount() - 1);
            while (hologram.getPageCount() < target.size()) hologram.addPage();
            for (var index = 0; index < target.size(); index++)
                ServiceLines.write(hologram.getPages().get(index), target.get(index), style);
            updateVisibility();
            return true;
        });
    }

    @Override
    public int getPage(final Player player) {
        return hologram.getCurrentPage(player).getIndex();
    }

    @Override
    public Effect<Boolean> setPage(final Player player, final int page) {
        return changeAsync(() -> hologram.setPage(player, page));
    }

    @Override
    public boolean canSee(final Player player) {
        return (hologram.isVisibleByDefault() || hologram.isViewer(player.getUniqueId()))
                && getViewPermission().map(player::hasPermission).orElse(true);
    }

    @Override
    public boolean isPersistent() {
        return hologram.isPersistent();
    }

    @Override
    public Effect<Boolean> setPersistent(final boolean persistent) {
        return change(() -> {
            if (!hologram.setPersistent(persistent)) return false;
            if (persistent) {
                if (!hologram.persist()) throw new IOException("Failed to save hologram " + getName());
            } else {
                Files.deleteIfExists(hologram.getDataFile());
                Files.deleteIfExists(hologram.getBackupFile());
            }
            return true;
        });
    }

    @Override
    public boolean isVisibleByDefault() {
        return hologram.isVisibleByDefault();
    }

    @Override
    public Effect<Boolean> setVisibleByDefault(final boolean visible) {
        return change(() -> {
            if (!hologram.setVisibleByDefault(visible)) return false;
            updateVisibility();
            return true;
        });
    }

    @Override
    public Set<Player> getViewers() {
        return hologram.getViewers().stream().map(Bukkit::getPlayer).filter(Objects::nonNull).collect(Collectors.toUnmodifiableSet());
    }

    @Override
    public Effect<Boolean> addViewer(final Player player) {
        return change(() -> hologram.addViewer(player.getUniqueId()));
    }

    @Override
    public Effect<Boolean> removeViewer(final Player player) {
        return change(() -> hologram.removeViewer(player.getUniqueId()));
    }

    @Override
    public Optional<String> getViewPermission() {
        return hologram.getViewPermission();
    }

    @Override
    public Effect<Boolean> setViewPermission(@Nullable final String permission) {
        return change(() -> hologram.setViewPermission(permission));
    }

    @Override
    public HologramStyle getStyle() {
        return ServiceStyles.read(hologram);
    }

    @Override
    public Effect<Boolean> editStyle(final UnaryOperator<HologramStyle> change) {
        return change(() -> {
            final var before = getStyle();
            final var style = change.apply(before);
            if (style.equals(before)) return false;
            ServiceStyles.write(hologram, style);
            return !before.equals(getStyle());
        });
    }

    @Override
    public Effect<Boolean> onClick(final Plugin plugin, final Consumer<? super HologramClick> handler) {
        return change(() -> {
            if (!(hologram instanceof final PaperHologram paper)) return false;
            final var changed = ServiceClickListener.HANDLERS.set(paper, plugin, handler);
            paper.setClickable(true);
            return changed;
        });
    }

    @Override
    public Effect<Boolean> removeClickHandler(final Plugin plugin) {
        return change(() -> {
            if (!(hologram instanceof final PaperHologram paper)) return false;
            final var changed = ServiceClickListener.HANDLERS.remove(paper, plugin);
            paper.setClickable(ServiceClickListener.HANDLERS.has(paper));
            return changed;
        });
    }

    @Override
    public Map<ClickType, List<ClickAction>> getClickActions(final int page) {
        return ServiceActions.read(hologram.getPages().get(page));
    }

    /**
     * {@inheritDoc}
     * <p>
     * The lines of the page have the actions, so a page without lines keeps none.
     */
    @Override
    public Effect<Boolean> setClickActions(final int page, final Map<ClickType, ? extends List<? extends ClickAction>> actions) {
        final var copy = ServiceActions.copy(actions);
        return change(() -> {
            final var before = getClickActions(page);
            if (before.equals(copy)) return false;
            ServiceActions.write(hologram.getPages().get(page), copy);
            return !before.equals(getClickActions(page));
        });
    }

    private void updateVisibility() {
        if (hologram instanceof final PaperHologram paper) paper.updateVisibility();
    }

    private Effect<Boolean> changeAsync(final Callable<CompletableFuture<Boolean>> change) {
        return Effect.defer(() -> Effect.on(PaperEffects.region(getLocation()), change)).flatMap(future -> Effect.fromFuture(() -> future));
    }

    private Effect<Boolean> change(final Callable<Boolean> change) {
        return Effect.defer(() -> Effect.on(PaperEffects.region(getLocation()), change));
    }

    @Override
    public <T> Optional<T> unwrap(final Class<T> type) {
        return type.isInstance(hologram) ? Optional.of(type.cast(hologram)) : Optional.empty();
    }
}
