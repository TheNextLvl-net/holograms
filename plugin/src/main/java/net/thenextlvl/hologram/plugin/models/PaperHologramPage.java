package net.thenextlvl.hologram.plugin.models;

import net.thenextlvl.hologram.HologramLines;
import net.thenextlvl.hologram.HologramPage;
import net.thenextlvl.hologram.event.HologramLineAddEvent;
import net.thenextlvl.hologram.event.HologramLineRemoveEvent;
import net.thenextlvl.hologram.line.BlockHologramLine;
import net.thenextlvl.hologram.line.EntityHologramLine;
import net.thenextlvl.hologram.line.HologramLine;
import net.thenextlvl.hologram.line.ItemHologramLine;
import net.thenextlvl.hologram.line.PagedHologramLine;
import net.thenextlvl.hologram.line.TextHologramLine;
import net.thenextlvl.hologram.plugin.HologramPlugin;
import net.thenextlvl.hologram.plugin.models.line.PaperBlockHologramLine;
import net.thenextlvl.hologram.plugin.models.line.PaperEntityHologramLine;
import net.thenextlvl.hologram.plugin.models.line.PaperHologramLine;
import net.thenextlvl.hologram.plugin.models.line.PaperItemHologramLine;
import net.thenextlvl.hologram.plugin.models.line.PaperPagedHologramLine;
import net.thenextlvl.hologram.plugin.models.line.PaperTextHologramLine;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.jspecify.annotations.NullMarked;

import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Stream;

@NullMarked
public final class PaperHologramPage implements HologramPage {
    private final List<HologramLine> lines = new CopyOnWriteArrayList<>();
    private final PaperHologram hologram;

    PaperHologramPage(final PaperHologram hologram) {
        this.hologram = hologram;
    }

    @Override
    public PaperHologram getHologram() {
        return hologram;
    }

    @Override
    public int getIndex() {
        return hologram.getPages().indexOf(this);
    }

    @Override
    public Iterator<HologramLine> iterator() {
        return lines.iterator();
    }

    @Override
    public Stream<HologramLine> getLines() {
        return lines.stream();
    }

    @Override
    public int getLineCount() {
        return lines.size();
    }

    @Override
    public Optional<HologramLine> getLine(final int index) {
        if (index < 0 || index >= lines.size()) return Optional.empty();
        return Optional.of(lines.get(index));
    }

    @Override
    public <T extends HologramLine> Optional<T> getLine(final int index, final Class<T> type) {
        return getLine(index).filter(type::isInstance).map(type::cast);
    }

    @Override
    public int getLineIndex(final HologramLine line) {
        return lines.indexOf(line);
    }

    @Override
    public boolean removeLine(final HologramLine line) {
        final var removed = lines.remove(line);
        if (removed) {
            new HologramLineRemoveEvent(hologram, line).callEvent();
            despawnLine(line);
        }
        hologram.updateHologram();
        return removed;
    }

    @Override
    public boolean removeLine(final int index) {
        if (index < 0 || index >= lines.size()) return false;
        final var removed = lines.remove(index);
        new HologramLineRemoveEvent(hologram, removed).callEvent();
        despawnLine(removed);
        hologram.updateHologram();
        return true;
    }

    @Override
    public boolean removeLines(final Collection<HologramLine> lines) {
        final var removed = lines.stream().map(this::removeLine).reduce(false, Boolean::logicalOr);
        if (removed) hologram.updateHologram();
        return removed;
    }

    @Override
    public boolean clearLines() {
        if (lines.isEmpty()) return false;
        final var removed = List.copyOf(lines);
        lines.clear();
        removed.forEach(line -> {
            new HologramLineRemoveEvent(hologram, line).callEvent();
            despawnLine(line);
        });
        hologram.updateHologram();
        return true;
    }

    private CompletableFuture<Void> despawnLine(final HologramLine line) { // todo: respect the future :)
        return ((PaperHologramLine) line).despawn();
    }

    @Override
    public boolean hasLine(final HologramLine line) {
        return lines.contains(line);
    }

    @Override
    public boolean moveLine(final int line, final int index) {
        if (line == index) return false;
        if (line < 0 || line >= lines.size()) return false;
        if (index < 0 || index >= lines.size()) return false;
        lines.add(index, lines.remove(line));
        hologram.updateHologram();
        return true;
    }

    @Override
    public boolean swapLines(final int line1, final int line2) {
        if (line1 == line2) return false;
        if (line1 < 0 || line1 >= lines.size()) return false;
        if (line2 < 0 || line2 >= lines.size()) return false;
        final var hologramLine1 = lines.get(line1);
        final var hologramLine2 = lines.get(line2);
        lines.set(line1, hologramLine2);
        lines.set(line2, hologramLine1);
        hologram.updateHologram();
        return true;
    }

    @Override
    public EntityHologramLine addEntityLine(final EntityType entityType) throws IllegalArgumentException {
        return addEntityLine(lines.size(), entityType);
    }

    @Override
    public EntityHologramLine addEntityLine(final Class<? extends Entity> entityType) throws IllegalArgumentException {
        return addEntityLine(lines.size(), entityType);
    }

    @Override
    public EntityHologramLine addEntityLine(final int index, final EntityType entityType) throws IllegalArgumentException, IndexOutOfBoundsException {
        return addLine(index, new PaperEntityHologramLine(hologram, null, entityType));
    }

    @Override
    public EntityHologramLine addEntityLine(final int index, final Class<? extends Entity> entityType) throws IllegalArgumentException, IndexOutOfBoundsException {
        return addEntityLine(index, HologramPlugin.getEntityType(entityType));
    }

    @Override
    public BlockHologramLine addBlockLine() {
        return addBlockLine(lines.size());
    }

    @Override
    public BlockHologramLine addBlockLine(final int index) throws IndexOutOfBoundsException {
        return addLine(index, new PaperBlockHologramLine(hologram, null));
    }

    @Override
    public ItemHologramLine addItemLine() {
        return addItemLine(lines.size());
    }

    @Override
    public ItemHologramLine addItemLine(final int index) throws IndexOutOfBoundsException {
        return addLine(index, new PaperItemHologramLine(hologram, null));
    }

    @Override
    public TextHologramLine addTextLine() {
        return addTextLine(lines.size());
    }

    @Override
    public TextHologramLine addTextLine(final int index) throws IndexOutOfBoundsException {
        return addLine(index, new PaperTextHologramLine(hologram, null));
    }

    @Override
    public PagedHologramLine addPagedLine() {
        return addPagedLine(lines.size());
    }

    @Override
    public PagedHologramLine addPagedLine(final int index) throws IndexOutOfBoundsException {
        return addLine(index, new PaperPagedHologramLine(hologram));
    }

    private <T extends HologramLine> T addLine(final int index, final T hologramLine) throws IndexOutOfBoundsException {
        if (index < 0 || index > lines.size())
            throw new IndexOutOfBoundsException("Index: " + index + ", Size: " + lines.size());
        lines.add(index, hologramLine);
        new HologramLineAddEvent(hologram, hologramLine).callEvent();
        hologram.updateHologram();
        return hologramLine;
    }

    @Override
    public EntityHologramLine setEntityLine(final int index, final EntityType entityType) throws IllegalArgumentException, IndexOutOfBoundsException {
        return setLine(index, () -> new PaperEntityHologramLine(hologram, null, entityType));
    }

    @Override
    public EntityHologramLine setEntityLine(final int index, final Class<? extends Entity> entityType) throws IllegalArgumentException, IndexOutOfBoundsException {
        return setEntityLine(index, HologramPlugin.getEntityType(entityType));
    }

    @Override
    public BlockHologramLine setBlockLine(final int index) throws IndexOutOfBoundsException {
        return setLine(index, () -> new PaperBlockHologramLine(hologram, null));
    }

    @Override
    public ItemHologramLine setItemLine(final int index) throws IndexOutOfBoundsException {
        return setLine(index, () -> new PaperItemHologramLine(hologram, null));
    }

    @Override
    public TextHologramLine setTextLine(final int index) throws IndexOutOfBoundsException {
        return setLine(index, () -> new PaperTextHologramLine(hologram, null));
    }

    @Override
    public PagedHologramLine setPagedLine(final int index) throws IndexOutOfBoundsException {
        return setLine(index, () -> new PaperPagedHologramLine(hologram));
    }

    private <T extends HologramLine> T setLine(final int index, final Supplier<T> supplier) throws IndexOutOfBoundsException {
        if (index < 0 || index >= lines.size())
            throw new IndexOutOfBoundsException("Index: " + index + ", Size: " + lines.size());
        final var line = supplier.get();
        despawnLine(lines.set(index, line));
        hologram.updateHologram();
        return line;
    }

    boolean isEmpty() {
        return lines.isEmpty();
    }

    boolean isVisible(final Player player) {
        return lines.stream().anyMatch(line -> line.canSee(player));
    }

    CompletableFuture<Void> despawn(final UUID player) {
        return allOf(line -> line.despawn(player));
    }

    CompletableFuture<Void> despawn() {
        return allOf(PaperHologramLine::despawn);
    }

    CompletableFuture<Void> teleportRelative(final Location previous, final Location location) {
        return allOf(line -> line.teleportRelative(previous, location));
    }

    private CompletableFuture<Void> allOf(final Function<PaperHologramLine, CompletableFuture<Void>> action) {
        return CompletableFuture.allOf(lines.stream()
                .map(PaperHologramLine.class::cast)
                .map(action)
                .toArray(CompletableFuture[]::new));
    }

    void addLines(final Stream<HologramLine> lines) {
        lines.forEach(this.lines::add);
    }

    void copyFrom(final HologramLines other) {
        lines.clear();
        other.forEach(line -> {
            final var hologramLine = switch (line) {
                case final EntityHologramLine entityLine -> addEntityLine(entityLine.getEntityType());
                case final BlockHologramLine ignored -> addBlockLine();
                case final ItemHologramLine ignored -> addItemLine();
                case final TextHologramLine ignored -> addTextLine();
                case final PagedHologramLine ignored -> addPagedLine();
                default -> null;
            };
            if (hologramLine != null) hologramLine.copyFrom(line);
        });
    }
}
