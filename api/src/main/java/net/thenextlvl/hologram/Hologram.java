package net.thenextlvl.hologram;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.Unmodifiable;
import org.jspecify.annotations.Nullable;

import java.nio.file.Path;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

/**
 * An interface that represents a hologram.
 * <p>
 * A hologram has one or more {@link #getPages() pages}. The methods for lines are those of the first page.
 *
 * @since 0.1.0
 */
@ApiStatus.NonExtendable
public interface Hologram extends HologramLike, HologramLines, Copyable<Hologram> {
    /**
     * Sets the name of the hologram.
     * <p>
     * Calling this method involves renaming the hologram's data files.
     *
     * @param name new hologram name
     * @return {@code true} if the name was changed, {@code false} otherwise
     * @since 0.3.0
     */
    @Contract(mutates = "this,io")
    boolean setName(String name);

    /**
     * Returns the location of the hologram.
     *
     * @return the location of the hologram
     * @since 0.3.0
     */
    @Contract(value = " -> new", pure = true)
    Location getLocation();

    /**
     * Returns the world of the hologram.
     *
     * @return the world of the hologram
     * @since 0.3.0
     */
    @Contract(pure = true)
    World getWorld();

    /**
     * Teleports the hologram to the given location.
     * <p>
     * Calling this method may involve moving the hologram's data files.
     *
     * @param location new hologram location
     * @return {@link CompletableFuture} that completes with {@code true}
     * if the hologram was teleported, {@code false} otherwise
     * @since 0.3.0
     */
    @Contract(mutates = "this,io")
    CompletableFuture<Boolean> teleportAsync(Location location);

    /**
     * Returns the pages of the hologram.
     *
     * @return the pages, at least one
     * @since 1.6.0
     */
    @Unmodifiable
    @Contract(pure = true)
    List<HologramPage> getPages();

    /**
     * Returns the page at the given index.
     *
     * @param index page index
     * @return the page, or empty if there is none
     * @since 1.6.0
     */
    @Contract(pure = true)
    Optional<HologramPage> getPage(int index);

    /**
     * Returns the number of pages.
     *
     * @return the number of pages, at least one
     * @since 1.6.0
     */
    @Contract(pure = true)
    int getPageCount();

    /**
     * Adds an empty page after the last one.
     *
     * @return the new page
     * @since 1.6.0
     */
    @Contract(value = " -> new", mutates = "this")
    HologramPage addPage();

    /**
     * Inserts an empty page.
     *
     * @param index page index
     * @return the new page
     * @throws IndexOutOfBoundsException if the index is out of bounds
     * @since 1.6.0
     */
    @Contract(value = "_ -> new", mutates = "this")
    HologramPage addPage(int index) throws IndexOutOfBoundsException;

    /**
     * Removes a page. The last remaining page cannot be removed.
     *
     * @param index page index
     * @return {@code true} if the page was removed, {@code false} otherwise
     * @since 1.6.0
     */
    @Contract(mutates = "this")
    boolean removePage(int index);

    /**
     * Moves a page to another index.
     *
     * @param from index of the page
     * @param to   new index of the page
     * @return {@code true} if the page was moved, {@code false} otherwise
     * @since 1.6.0
     */
    @Contract(mutates = "this")
    boolean movePage(int from, int to);

    /**
     * Returns the page the player sees. That is the first one until it is changed, and again after the player left.
     *
     * @param player player
     * @return the page of the player
     * @since 1.6.0
     */
    @Contract(pure = true)
    HologramPage getCurrentPage(Player player);

    /**
     * Shows a page to the player.
     *
     * @param player player
     * @param index  page index
     * @return a future that completes with {@code true} if the page was changed, {@code false} otherwise
     * @throws IndexOutOfBoundsException if the index is out of bounds
     * @since 1.6.0
     */
    @Contract(mutates = "this")
    CompletableFuture<Boolean> setPage(Player player, int index) throws IndexOutOfBoundsException;

    /**
     * Turns the page for the player. The first page follows the last one.
     *
     * @param player player
     * @param amount number of pages to turn, negative to turn back
     * @return a future that completes with {@code true} if the page was changed, {@code false} otherwise
     * @since 1.6.0
     */
    @Contract(mutates = "this")
    CompletableFuture<Boolean> cyclePage(Player player, int amount);

    /**
     * Returns the view permission of this hologram.
     *
     * @return view permission
     * @since 0.4.0
     */
    @Contract(pure = true)
    Optional<String> getViewPermission();

    /**
     * Sets the view permission of this hologram.
     *
     * @param permission view permission
     * @return {@code true} if the view permission was changed, {@code false} otherwise
     * @since 0.1.0
     */
    @Contract(mutates = "this")
    boolean setViewPermission(@Nullable String permission);

    /**
     * Returns the players that are tracking this hologram.
     *
     * @return players that are tracking this hologram
     * @since 1.0.0
     */
    @Contract(pure = true)
    Stream<Player> getTrackedBy();

    /**
     * Returns the viewers of this hologram.
     *
     * @return viewers
     * @since 0.1.0
     */
    @Unmodifiable
    @Contract(pure = true)
    Set<UUID> getViewers();

    /**
     * Adds a viewer to this hologram.
     *
     * @param player viewer
     * @return {@code true} if the viewer was added, {@code false} otherwise
     * @since 0.1.0
     */
    @Contract(mutates = "this")
    boolean addViewer(UUID player);

    /**
     * Adds viewers to this hologram.
     *
     * @param players viewers
     * @return {@code true} if any viewers were added, {@code false} otherwise
     * @since 0.1.0
     */
    @Contract(mutates = "this")
    boolean addViewers(Collection<UUID> players);

    /**
     * Removes a viewer from this hologram.
     *
     * @param player viewer
     * @return {@code true} if the viewer was removed, {@code false} otherwise
     * @since 0.1.0
     */
    @Contract(mutates = "this")
    boolean removeViewer(UUID player);

    /**
     * Removes viewers from this hologram.
     *
     * @param players viewers
     * @return {@code true} if any viewers were removed, {@code false} otherwise
     * @since 0.1.0
     */
    @Contract(mutates = "this")
    boolean removeViewers(Collection<UUID> players);

    /**
     * Checks if this hologram has the given viewer.
     *
     * @param player viewer
     * @return {@code true} if this hologram has the given viewer, {@code false} otherwise
     * @since 0.1.0
     */
    @Contract(pure = true)
    boolean isViewer(UUID player);

    /**
     * Checks if the given player can see this hologram.
     * <p>
     * This method is different to {@link #isTrackedBy(Player)} in that it checks
     * if the player has the permission to see the hologram.
     *
     * @param player player
     * @return {@code true} if the given player can see this hologram, {@code false} otherwise
     * @see #getViewPermission()
     * @see #isVisibleByDefault()
     * @see #isViewer(UUID)
     * @see #isTrackedBy(Player)
     * @since 0.1.0
     */
    @Contract(pure = true)
    boolean canSee(Player player);

    /**
     * Checks if this hologram is visible by default.
     *
     * @return {@code true} if this hologram is visible by default, {@code false} otherwise
     * @since 0.1.0
     */
    @Contract(pure = true)
    boolean isVisibleByDefault();

    /**
     * Sets whether this hologram is visible by default.
     *
     * @param visible {@code true} if this hologram should be visible by default, {@code false} otherwise
     * @return {@code true} if the visibility was changed, {@code false} otherwise
     * @since 0.1.0
     */
    @Contract(mutates = "this")
    boolean setVisibleByDefault(boolean visible);

    /**
     * Sets whether this hologram is persistent.
     *
     * @param persistent {@code true} if this hologram should be persistent, {@code false} otherwise
     * @return {@code true} if the persistence was changed, {@code false} otherwise
     * @since 0.1.0
     */
    @Contract(mutates = "this")
    boolean setPersistent(boolean persistent);

    /**
     * Checks if this hologram is persistent.
     *
     * @return {@code true} if this hologram is persistent, {@code false} otherwise
     * @since 0.1.0
     */
    @Contract(pure = true)
    boolean isPersistent();

    /**
     * Persists this hologram.
     *
     * @return {@code true} if the hologram was persisted, {@code false} otherwise
     * @since 0.3.0
     */
    @Contract(mutates = "io")
    boolean persist();

    /**
     * Returns the data file of this hologram.
     *
     * @return data file
     * @since 0.3.0
     */
    @Contract(pure = true)
    Path getDataFile();

    /**
     * Returns the backup file of this hologram.
     *
     * @return backup file
     * @since 0.3.0
     */
    @Contract(pure = true)
    Path getBackupFile();

    /**
     * Spawns this hologram for all players.
     *
     * @return a {@link CompletableFuture} that completes when the hologram is spawned
     * @since 0.4.0
     */
    @Contract(mutates = "this")
    CompletableFuture<Void> spawn();

    /**
     * Spawns this hologram for the given player.
     *
     * @param player the player to spawn for
     * @return a {@link CompletableFuture} that completes with {@code true}
     * if the hologram was spawned for the given player, {@code false} otherwise
     * @since 0.4.0
     */
    @Contract(mutates = "this")
    CompletableFuture<Boolean> spawn(Player player);

    /**
     * Despawns this hologram for all players.
     *
     * @return a {@link CompletableFuture} that completes when the hologram is despawned
     * @since 0.4.0
     */
    @Contract(mutates = "this")
    CompletableFuture<Void> despawn();

    /**
     * Despawns this hologram for the given player.
     *
     * @param player the player to despawn for
     * @return a {@link CompletableFuture} that completes with {@code true}
     * if the hologram was despawned for the given player, {@code false} otherwise
     * @since 0.4.0
     */
    @Contract(mutates = "this")
    CompletableFuture<Boolean> despawn(Player player);

    /**
     * Checks if this hologram is spawned for the given player.
     *
     * @param player the player to check for
     * @return {@code true} if this hologram is spawned for the given player, {@code false} otherwise
     * @since 1.0.0
     */
    @Contract(pure = true)
    boolean isTrackedBy(Player player);

    /**
     * Checks if the given entity is part of this hologram.
     *
     * @param entity the entity to check for
     * @return {@code true} if the given entity is part of this hologram, {@code false} otherwise
     * @since 0.5.0
     */
    @Contract(pure = true)
    boolean isPart(Entity entity);
}
