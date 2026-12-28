package net.thenextlvl.hologram.plugin.models;

import com.google.common.base.Preconditions;
import io.papermc.paper.math.Position;
import net.thenextlvl.hologram.Hologram;
import net.thenextlvl.hologram.HologramPage;
import net.thenextlvl.hologram.event.HologramPageTurnEvent;
import net.thenextlvl.hologram.event.HologramTeleportEvent;
import net.thenextlvl.hologram.event.HologramViewerAddEvent;
import net.thenextlvl.hologram.event.HologramViewerRemoveEvent;
import net.thenextlvl.hologram.line.BlockHologramLine;
import net.thenextlvl.hologram.line.EntityHologramLine;
import net.thenextlvl.hologram.line.HologramLine;
import net.thenextlvl.hologram.line.ItemHologramLine;
import net.thenextlvl.hologram.line.LineType;
import net.thenextlvl.hologram.line.PagedHologramLine;
import net.thenextlvl.hologram.line.TextHologramLine;
import net.thenextlvl.hologram.plugin.HologramPlugin;
import net.thenextlvl.hologram.plugin.models.line.PaperHologramLine;
import net.thenextlvl.hologram.plugin.models.line.PaperPagedHologramLine;
import net.thenextlvl.hologram.plugin.models.line.PaperTextHologramLine;
import net.thenextlvl.nbt.NBTOutputStream;
import net.thenextlvl.nbt.serialization.ParserException;
import net.thenextlvl.nbt.serialization.TagDeserializationContext;
import net.thenextlvl.nbt.serialization.TagSerializable;
import net.thenextlvl.nbt.tag.CompoundTag;
import net.thenextlvl.nbt.tag.ListTag;
import net.thenextlvl.nbt.tag.Tag;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.jetbrains.annotations.Unmodifiable;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentSkipListSet;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;
import java.util.stream.Stream;

import static java.nio.file.StandardCopyOption.REPLACE_EXISTING;
import static net.thenextlvl.hologram.plugin.HologramPlugin.ISSUES;

@NullMarked
public class PaperHologram implements Hologram, TagSerializable<CompoundTag> {
    private volatile List<PaperHologramPage> pages = new CopyOnWriteArrayList<>(List.of(new PaperHologramPage(this)));
    private final Set<UUID> viewers = new ConcurrentSkipListSet<>();
    private final Map<UUID, PaperHologramPage> currentPages = new ConcurrentHashMap<>();
    private final Map<UUID, PaperHologramPage> spawned = new ConcurrentHashMap<>();

    private final HologramPlugin plugin;

    private volatile String name;

    private volatile Path dataFile;
    private volatile Path backupFile;

    private volatile Location location;
    private volatile @Nullable String viewPermission;

    private volatile boolean persistent = true;
    private volatile boolean visibleByDefault = true;
    private volatile boolean clickable;

    public PaperHologram(final HologramPlugin plugin, final String name, final Location location) {
        Preconditions.checkArgument(location.getWorld() != null, "World cannot be null");

        this.plugin = plugin;
        this.location = location;
        this.name = name;

        final var dataFolder = plugin.hologramProvider().getDataFolder(location.getWorld());
        this.dataFile = dataFolder.resolve(name + ".dat");
        this.backupFile = dataFolder.resolve(name + ".dat_old");
    }

    public PaperHologram(final HologramPlugin plugin, final String name, final World world) {
        this(plugin, name, new Location(world, 0, 0, 0));
    }

    public HologramPlugin getPlugin() {
        return plugin;
    }

    public Stream<? extends Entity> getEntities(final Player player) {
        return getAllLines()
                .map(hologramLine -> hologramLine.getEntity(player).orElse(null))
                .filter(Objects::nonNull);
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public Optional<Hologram> getHologram() {
        return Optional.of(this);
    }

    @Override
    public boolean setName(final String name) {
        if (Objects.equals(this.name, name)) return false;
        if (plugin.hologramProvider().hasHologram(name)) return false;

        if (!updatePaths(getWorld(), name)) return false;

        this.name = name;
        updateText();
        return true;
    }

    private boolean updatePaths(final World world, final String name) {
        final var dataFolder = plugin.hologramProvider().getDataFolder(world);
        final var dataFile = dataFolder.resolve(name + ".dat");
        final var backupFile = dataFolder.resolve(name + ".dat_old");

        try {
            Files.createDirectories(dataFolder);
            if (Files.isRegularFile(getDataFile())) Files.move(getDataFile(), dataFile, REPLACE_EXISTING);
            if (Files.isRegularFile(getBackupFile())) Files.move(getBackupFile(), backupFile, REPLACE_EXISTING);
        } catch (final IOException e) {
            plugin.getComponentLogger().warn("Failed to move hologram data files for: {}", getName(), e);
            plugin.getComponentLogger().warn("Please look for similar issues or report this on GitHub: {}", ISSUES);
            HologramPlugin.ERROR_TRACKER.trackError(e);
            return false;
        }

        this.dataFile = dataFile;
        this.backupFile = backupFile;
        return true;
    }

    @Override
    public Location getLocation() {
        return location.clone();
    }

    public float getYaw() {
        return location.getYaw();
    }

    public float getPitch() {
        return location.getPitch();
    }

    @Override
    public World getWorld() {
        return location.getWorld();
    }

    public boolean isInChunk(final Chunk chunk) {
        final var chunkX = location.getBlockX() >> 4;
        final var chunkZ = location.getBlockZ() >> 4;
        return chunkX == chunk.getX() && chunkZ == chunk.getZ();
    }

    @Override
    public CompletableFuture<Boolean> teleportAsync(final Location location) {
        Preconditions.checkArgument(location.getWorld() != null, "World cannot be null");
        final var previous = this.location;
        final var event = new HologramTeleportEvent(this, previous, location);
        if (!event.callEvent()) return CompletableFuture.completedFuture(false);
        final var destination = event.getTo();
        final var success = setLocation(destination);
        if (!success) return CompletableFuture.completedFuture(false);
        return CompletableFuture.allOf(pages.stream()
                .map(page -> page.teleportRelative(previous, destination))
                .toArray(CompletableFuture[]::new)
        ).thenApply(v -> true);
    }

    private boolean setLocation(final Location location) {
        if (this.location.equals(location)) return false;

        if (this.location.getWorld().equals(location.getWorld())) {
            this.location = location;
            return true;
        }

        if (!updatePaths(location.getWorld(), name)) return false;

        this.location = location;
        return true;
    }

    @Override
    public @Unmodifiable List<HologramPage> getPages() {
        return List.copyOf(pages);
    }

    @Override
    public Optional<HologramPage> getPage(final int index) {
        if (index < 0 || index >= pages.size()) return Optional.empty();
        return Optional.of(pages.get(index));
    }

    @Override
    public int getPageCount() {
        return pages.size();
    }

    @Override
    public HologramPage addPage() {
        return addPage(pages.size());
    }

    @Override
    public HologramPage addPage(final int index) throws IndexOutOfBoundsException {
        final var page = new PaperHologramPage(this);
        pages.add(index, page);
        updateHologram();
        return page;
    }

    @Override
    public boolean removePage(final int index) {
        if (index < 0 || index >= pages.size() || pages.size() == 1) return false;
        final var removed = pages.remove(index);
        currentPages.values().removeIf(removed::equals);
        updateHologram();
        removed.despawn();
        return true;
    }

    @Override
    public boolean movePage(final int from, final int to) {
        if (from == to) return false;
        if (from < 0 || from >= pages.size()) return false;
        if (to < 0 || to >= pages.size()) return false;
        final var reordered = new ArrayList<>(pages);
        reordered.add(to, reordered.remove(from));
        pages = new CopyOnWriteArrayList<>(reordered);
        updateHologram();
        return true;
    }

    @Override
    public PaperHologramPage getCurrentPage(final Player player) {
        final var page = currentPages.get(player.getUniqueId());
        return page != null ? page : pages.getFirst();
    }

    @Override
    public CompletableFuture<Boolean> setPage(final Player player, final int index) throws IndexOutOfBoundsException {
        final var page = pages.get(index);
        final var previous = getCurrentPage(player);
        if (previous == page || !player.isConnected()) return CompletableFuture.completedFuture(false);
        if (!new HologramPageTurnEvent(this, player, previous, page).callEvent())
            return CompletableFuture.completedFuture(false);
        currentPages.put(player.getUniqueId(), page);
        if (!isTrackedBy(player) && !isNear(player)) return CompletableFuture.completedFuture(true);
        return updateHologram(player).thenApply(ignored -> true);
    }

    @Override
    public CompletableFuture<Boolean> cyclePage(final Player player, final int amount) {
        return setPage(player, Math.floorMod(getCurrentPage(player).getIndex() + amount, pages.size()));
    }

    /**
     * Checks whether lines without actions can be clicked too.
     */
    public boolean isClickable() {
        return clickable;
    }

    /**
     * Sets whether lines without actions can be clicked too, for plugins that listen to clicks. This is not saved.
     */
    public void setClickable(final boolean clickable) {
        if (this.clickable == clickable) return;
        this.clickable = clickable;
        updateHologram();
    }

    private boolean isNear(final Player player) {
        return player.getWorld().equals(getWorld()) && player.isChunkSent(Chunk.getChunkKey(location));
    }

    /**
     * Shows the first page the next time the player sees the hologram.
     */
    public void forgetPage(final Player player) {
        currentPages.remove(player.getUniqueId());
    }

    /**
     * Returns the lines of all pages.
     */
    public Stream<HologramLine> getAllLines() {
        return pages.stream().flatMap(PaperHologramPage::getLines);
    }

    /**
     * Returns the page that has the line, or the first one if none does.
     */
    public HologramPage getPageOf(final HologramLine line) {
        return pages.stream().filter(page -> page.hasLine(line)).findFirst().orElseGet(pages::getFirst);
    }

    @Override
    public Stream<HologramLine> getLines() {
        return pages.getFirst().getLines();
    }

    @Override
    public int getLineCount() {
        return pages.getFirst().getLineCount();
    }

    @Override
    public Optional<HologramLine> getLine(final int index) {
        return pages.getFirst().getLine(index);
    }

    @Override
    public <T extends HologramLine> Optional<T> getLine(final int index, final Class<T> type) {
        return pages.getFirst().getLine(index, type);
    }

    @Override
    public int getLineIndex(final HologramLine line) {
        return pages.getFirst().getLineIndex(line);
    }

    @Override
    public boolean removeLine(final HologramLine line) {
        return pages.getFirst().removeLine(line);
    }

    @Override
    public boolean removeLine(final int index) {
        return pages.getFirst().removeLine(index);
    }

    @Override
    public boolean removeLines(final Collection<HologramLine> lines) {
        return pages.getFirst().removeLines(lines);
    }

    @Override
    public boolean clearLines() {
        return pages.getFirst().clearLines();
    }

    @Override
    public boolean hasLine(final HologramLine line) {
        return pages.getFirst().hasLine(line);
    }

    @Override
    public boolean moveLine(final int line, final int index) {
        return pages.getFirst().moveLine(line, index);
    }

    @Override
    public boolean swapLines(final int line1, final int line2) {
        return pages.getFirst().swapLines(line1, line2);
    }

    @Override
    public EntityHologramLine addEntityLine(final EntityType entityType) throws IllegalArgumentException {
        return pages.getFirst().addEntityLine(entityType);
    }

    @Override
    public EntityHologramLine addEntityLine(final Class<? extends Entity> entityType) throws IllegalArgumentException {
        return pages.getFirst().addEntityLine(entityType);
    }

    @Override
    public EntityHologramLine addEntityLine(final int index, final EntityType entityType) throws IllegalArgumentException, IndexOutOfBoundsException {
        return pages.getFirst().addEntityLine(index, entityType);
    }

    @Override
    public EntityHologramLine addEntityLine(final int index, final Class<? extends Entity> entityType) throws IllegalArgumentException, IndexOutOfBoundsException {
        return pages.getFirst().addEntityLine(index, entityType);
    }

    @Override
    public BlockHologramLine addBlockLine() {
        return pages.getFirst().addBlockLine();
    }

    @Override
    public BlockHologramLine addBlockLine(final int index) throws IndexOutOfBoundsException {
        return pages.getFirst().addBlockLine(index);
    }

    @Override
    public ItemHologramLine addItemLine() {
        return pages.getFirst().addItemLine();
    }

    @Override
    public ItemHologramLine addItemLine(final int index) throws IndexOutOfBoundsException {
        return pages.getFirst().addItemLine(index);
    }

    @Override
    public TextHologramLine addTextLine() {
        return pages.getFirst().addTextLine();
    }

    @Override
    public TextHologramLine addTextLine(final int index) throws IndexOutOfBoundsException {
        return pages.getFirst().addTextLine(index);
    }

    @Override
    public PagedHologramLine addPagedLine() {
        return pages.getFirst().addPagedLine();
    }

    @Override
    public PagedHologramLine addPagedLine(final int index) throws IndexOutOfBoundsException {
        return pages.getFirst().addPagedLine(index);
    }

    @Override
    public EntityHologramLine setEntityLine(final int index, final EntityType entityType) throws IllegalArgumentException, IndexOutOfBoundsException {
        return pages.getFirst().setEntityLine(index, entityType);
    }

    @Override
    public EntityHologramLine setEntityLine(final int index, final Class<? extends Entity> entityType) throws IllegalArgumentException, IndexOutOfBoundsException {
        return pages.getFirst().setEntityLine(index, entityType);
    }

    @Override
    public BlockHologramLine setBlockLine(final int index) throws IndexOutOfBoundsException {
        return pages.getFirst().setBlockLine(index);
    }

    @Override
    public ItemHologramLine setItemLine(final int index) throws IndexOutOfBoundsException {
        return pages.getFirst().setItemLine(index);
    }

    @Override
    public TextHologramLine setTextLine(final int index) throws IndexOutOfBoundsException {
        return pages.getFirst().setTextLine(index);
    }

    @Override
    public PagedHologramLine setPagedLine(final int index) throws IndexOutOfBoundsException {
        return pages.getFirst().setPagedLine(index);
    }

    @Override
    public Optional<String> getViewPermission() {
        return Optional.ofNullable(viewPermission);
    }

    @Override
    public boolean setViewPermission(@Nullable final String permission) {
        if (Objects.equals(this.viewPermission, permission)) return false;
        this.viewPermission = permission;
        updateVisibility();
        return true;
    }

    @Override
    public Stream<Player> getTrackedBy() {
        return spawned.keySet().stream()
                .map(plugin.getServer()::getPlayer)
                .filter(Objects::nonNull);
    }

    @Override
    public @Unmodifiable Set<UUID> getViewers() {
        return Set.copyOf(viewers);
    }

    @Override
    public boolean addViewer(final UUID player) {
        final var event = new HologramViewerAddEvent(this, player);
        if (!event.callEvent()) return false;
        if (!viewers.add(player)) return false;
        if (isVisibleByDefault()) return true;
        final var online = plugin.getServer().getPlayer(player);
        if (online != null) spawn(online);
        return true;
    }

    @Override
    public boolean addViewers(final Collection<UUID> players) {
        return players.stream().map(this::addViewer).reduce(false, Boolean::logicalOr);
    }

    @Override
    public boolean removeViewer(final UUID player) {
        final var event = new HologramViewerRemoveEvent(this, player);
        if (!event.callEvent()) return false;
        if (!viewers.remove(player)) return false;
        if (isVisibleByDefault()) return true;
        final var online = plugin.getServer().getPlayer(player);
        if (online != null) despawn(online);
        return true;
    }

    @Override
    public boolean removeViewers(final Collection<UUID> players) {
        return players.stream().map(this::removeViewer).reduce(false, Boolean::logicalOr);
    }

    @Override
    public boolean isViewer(final UUID player) {
        return viewers.contains(player);
    }

    @Override
    public boolean canSee(final Player player) {
        return !getCurrentPage(player).isEmpty() && isAllowed(player);
    }

    private boolean isAllowed(final Player player) {
        if (!player.getWorld().equals(location.getWorld())) return false;
        if (!isVisibleByDefault() && !isViewer(player.getUniqueId())) return false;
        return getViewPermission().map(player::hasPermission).orElse(true);
    }

    @Override
    public boolean isVisibleByDefault() {
        return visibleByDefault;
    }

    @Override
    public boolean setVisibleByDefault(final boolean visible) {
        if (this.visibleByDefault == visible) return false;
        this.visibleByDefault = visible;
        return true;
    }

    @Override
    public boolean setPersistent(final boolean persistent) {
        if (this.persistent == persistent) return false;
        this.persistent = persistent;
        return true;
    }

    @Override
    public boolean isPersistent() {
        return persistent;
    }

    @Override
    public boolean persist() {
        if (!isPersistent()) return false;
        final var file = getDataFile();
        final var backup = getBackupFile();
        try {
            if (Files.isRegularFile(file)) Files.move(file, backup, REPLACE_EXISTING);
            else Files.createDirectories(file.getParent());
            try (final var outputStream = NBTOutputStream.create(file)) {
                outputStream.writeTag(getName(), serialize());
                return true;
            }
        } catch (final Throwable t) {
            if (Files.isRegularFile(backup)) try {
                Files.copy(backup, file, REPLACE_EXISTING);
                plugin.getComponentLogger().warn("Recovered hologram {} from potential data loss", getName());
            } catch (final IOException e) {
                plugin.getComponentLogger().error("Failed to restore hologram {}", getName(), e);
            }
            plugin.getComponentLogger().error("Failed to save hologram {}", getName(), t);
            plugin.getComponentLogger().error("Please look for similar issues or report this on GitHub: {}", ISSUES);
            HologramPlugin.ERROR_TRACKER.trackError(t);
            return false;
        }
    }

    @Override
    public Path getDataFile() {
        return dataFile;
    }

    @Override
    public Path getBackupFile() {
        return backupFile;
    }

    @Override
    public CompletableFuture<Void> spawn() {
        final var futures = plugin.getServer().getOnlinePlayers().stream()
                .map(this::spawn)
                .toArray(CompletableFuture[]::new);
        return CompletableFuture.allOf(futures);
    }

    @Override
    public CompletableFuture<Boolean> spawn(final Player player) {
        return spawn(player, false);
    }

    public CompletableFuture<Boolean> spawn(final Player player, final boolean update) {
        if (!location.isChunkLoaded() || !player.isConnected())
            return CompletableFuture.completedFuture(false);
        final var page = getCurrentPage(player);
        if (!isAllowed(player) || !page.isEmpty() && !page.isVisible(player))
            return despawn(player);
        final var previous = spawned.put(player.getUniqueId(), page);
        if (previous == page && !update)
            return CompletableFuture.completedFuture(false);
        final var turned = previous != null && previous != page
                ? previous.despawn(player.getUniqueId())
                : CompletableFuture.<Void>completedFuture(null);
        return turned.thenCompose(ignored -> getPlugin().supply(location, () -> {
            return spawnLine(player, page, page.getLineCount() - 1, 0d);
        })).thenCompose(Function.identity());
    }

    private CompletableFuture<Boolean> spawnLine(final Player player, final PaperHologramPage page, final int index, final double offset) {
        if (spawned.get(player.getUniqueId()) != page) return CompletableFuture.completedFuture(false);
        final var line = (PaperHologramLine) page.getLine(index).orElse(null);
        if (line == null || !player.isConnected()) return CompletableFuture.completedFuture(false);
        final var currentOffset = offset + line.getOffsetBefore(player);
        return line.spawn(player, currentOffset).thenCompose(entity -> {
            if (index == 0) return CompletableFuture.completedFuture(entity != null);
            final var nextOffset = entity != null
                    ? currentOffset + 0.05 + line.getHeight(player) + line.getOffsetAfter(player)
                    : offset;
            return spawnLine(player, page, index - 1, nextOffset);
        });
    }

    @Override
    public CompletableFuture<Void> despawn() {
        final var futures = getTrackedBy()
                .map(this::despawn)
                .toArray(CompletableFuture[]::new);
        return CompletableFuture.allOf(futures);
    }

    @Override
    public CompletableFuture<Boolean> despawn(final Player player) {
        final var page = spawned.remove(player.getUniqueId());
        if (page == null) return CompletableFuture.completedFuture(false);
        return page.despawn(player.getUniqueId()).thenApply(ignored -> true);
    }

    @Override
    public boolean isTrackedBy(final Player player) {
        return spawned.containsKey(player.getUniqueId());
    }

    @Override
    public boolean isPart(final Entity entity) {
        return getAllLines().anyMatch(line -> line.isPart(entity));
    }

    @Override
    public Iterator<HologramLine> iterator() {
        return pages.getFirst().iterator();
    }

    public void updateVisibility() {
        plugin.getServer().getOnlinePlayers().forEach(this::updateHologram);
    }

    public void updateHologram() {
        getTrackedBy().forEach(this::updateHologram);
    }

    public CompletableFuture<Boolean> updateHologram(final Player player) {
        return spawn(player, true);
    }

    public void updateText() {
        getAllLines().forEach(hologramLine -> {
            if (hologramLine instanceof final PaperTextHologramLine line) line.updateText();
        });
    }

    public void updateText(final Player player) {
        getAllLines().forEach(hologramLine -> {
            if (!(hologramLine instanceof final PaperTextHologramLine line)) return;
            line.getEntity(player, TextDisplay.class).ifPresent(textDisplay -> line.updateText(player, textDisplay));
        });
    }

    @Override
    public CompoundTag serialize() throws ParserException {
        final var nbt = plugin.serializer(getWorld());
        final var builder = CompoundTag.builder();

        builder.put("position", nbt.serialize(location));
        builder.put("rotation", CompoundTag.builder()
                .put("yaw", location.getYaw())
                .put("pitch", location.getPitch())
                .build());
        builder.put("visibleByDefault", visibleByDefault);
        getViewPermission().ifPresent(permission -> builder.put("viewPermission", permission));

        final var lines = getLines().map(nbt::serialize).toList();
        if (!lines.isEmpty()) builder.put("lines", ListTag.of(lines));

        final var pages = this.pages.stream().skip(1).map(page -> CompoundTag.builder()
                .put("lines", ListTag.of(CompoundTag.ID, page.getLines().map(nbt::serialize).toList()))
                .build()).toList();
        if (!pages.isEmpty()) builder.put("pages", ListTag.of(pages));

        return builder.build();
    }

    @Override
    public void deserialize(final CompoundTag tag) throws ParserException {
        final var nbt = plugin.deserializer(this);

        tag.optional("position").map(tag1 -> nbt.deserialize(tag1, Position.class)).ifPresent(position -> {
            this.location.setX(position.x());
            this.location.setY(position.y());
            this.location.setZ(position.z());
        });
        tag.optional("rotation").map(Tag::getAsCompound).ifPresent(rotation -> {
            rotation.optional("yaw").map(Tag::getAsFloat).ifPresent(location::setYaw);
            rotation.optional("pitch").map(Tag::getAsFloat).ifPresent(location::setPitch);
        });

        tag.optional("viewPermission").map(Tag::getAsString).ifPresent(this::setViewPermission);
        tag.optional("visibleByDefault").map(Tag::getAsBoolean).ifPresent(this::setVisibleByDefault);

        tag.optional("lines").map(Tag::<CompoundTag>getAsList).ifPresent(lines -> {
            pages.getFirst().addLines(lines.stream().map(line -> deserializeLine(nbt, line)));
        });
        tag.optional("pages").map(Tag::<CompoundTag>getAsList).ifPresent(pages -> pages.forEach(page -> {
            final var added = new PaperHologramPage(this);
            page.optional("lines").map(Tag::<CompoundTag>getAsList).ifPresent(lines -> {
                added.addLines(lines.stream().map(line -> deserializeLine(nbt, line)));
            });
            this.pages.add(added);
        }));
    }

    public static HologramLine deserializeLine(final TagDeserializationContext context, final CompoundTag line) {
        final var type = context.deserialize(line.get("lineType"), LineType.class);
        return context.deserialize(line, switch (type) {
            case ENTITY -> EntityHologramLine.class;
            case BLOCK -> BlockHologramLine.class;
            case ITEM -> ItemHologramLine.class;
            case TEXT -> TextHologramLine.class;
            case PAGED -> PaperPagedHologramLine.class;
        });
    }

    @Override
    public Hologram copyFrom(final Hologram other) {
        despawn();

        currentPages.clear();
        final var copies = other.getPages();
        while (pages.size() > copies.size()) removePage(pages.size() - 1);
        while (pages.size() < copies.size()) addPage();
        for (var index = 0; index < copies.size(); index++) pages.get(index).copyFrom(copies.get(index));

        viewers.clear();
        viewers.addAll(other.getViewers());
        viewPermission = other.getViewPermission().orElse(null);
        persistent = other.isPersistent();
        visibleByDefault = other.isVisibleByDefault();
        return this;
    }
}
