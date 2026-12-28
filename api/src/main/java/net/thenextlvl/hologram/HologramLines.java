package net.thenextlvl.hologram;

import net.thenextlvl.hologram.line.BlockHologramLine;
import net.thenextlvl.hologram.line.EntityHologramLine;
import net.thenextlvl.hologram.line.HologramLine;
import net.thenextlvl.hologram.line.ItemHologramLine;
import net.thenextlvl.hologram.line.PagedHologramLine;
import net.thenextlvl.hologram.line.TextHologramLine;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Contract;

import java.util.Collection;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Lines that are shown below each other: those of a {@link HologramPage}, or those of the first page of a {@link Hologram}.
 *
 * @since 1.6.0
 */
@ApiStatus.NonExtendable
public interface HologramLines extends Iterable<HologramLine> {
    /**
     * Returns all lines of this hologram.
     *
     * @return a stream of hologram lines
     * @since 0.4.0
     */
    @Contract(pure = true)
    Stream<HologramLine> getLines();

    /**
     * Returns the number of lines in this hologram.
     *
     * @return number of lines
     * @since 0.1.0
     */
    @Contract(pure = true)
    int getLineCount();

    /**
     * Returns the line at the given index.
     *
     * @param index line index
     * @return line at the given index
     * @since 0.4.0
     */
    @Contract(pure = true)
    Optional<HologramLine> getLine(int index);

    /**
     * Returns the line at the given index if the line is of the given type.
     *
     * @param index line index
     * @param type  line type
     * @param <T>   line type
     * @return an optional containing the line at the given index of the given type
     * @since 0.4.0
     */
    @Contract(pure = true)
    <T extends HologramLine> Optional<T> getLine(int index, Class<T> type);

    /**
     * Returns the index of the given line.
     *
     * @param line the line to find the index of
     * @return index of the given line or {@code -1} if the line is not found
     * @see java.util.List#indexOf(Object)
     * @since 0.4.0
     */
    @Contract(pure = true)
    int getLineIndex(HologramLine line);

    /**
     * Removes the given line from this hologram.
     *
     * @param line the line to remove
     * @return {@code true} if the line was removed, {@code false} otherwise
     * @since 0.1.0
     */
    @Contract(mutates = "this")
    boolean removeLine(HologramLine line);

    /**
     * Removes the line at the given index from this hologram.
     *
     * @param index the index of the line to remove
     * @return {@code true} if the line was removed, {@code false} otherwise
     * @since 0.1.0
     */
    @Contract(mutates = "this")
    boolean removeLine(int index);

    /**
     * Removes all the given lines from this hologram.
     *
     * @param lines the lines to remove
     * @return {@code true} if any lines were removed, {@code false} otherwise
     * @since 0.1.0
     */
    @Contract(mutates = "this")
    boolean removeLines(Collection<HologramLine> lines);

    /**
     * Removes all lines from this hologram.
     *
     * @return {@code true} if any lines were removed, {@code false} otherwise
     * @since 1.0.0
     */
    @Contract(mutates = "this")
    boolean clearLines();

    /**
     * Checks if the given line is in this hologram.
     *
     * @param line the line to check
     * @return {@code true} if this hologram has the given line, {@code false} otherwise
     * @since 0.1.0
     */
    @Contract(pure = true)
    boolean hasLine(HologramLine line);

    /**
     * Moves the line at the given index to the given index.
     *
     * @param from source index
     * @param to   destination index
     * @return {@code true} if the line was moved, {@code false} otherwise
     * @since 0.3.0
     */
    @Contract(mutates = "this")
    boolean moveLine(int from, int to);

    /**
     * Swaps the lines at the given indices.
     *
     * @param line1 first line index
     * @param line2 second line index
     * @return {@code true} if the lines were swapped, {@code false} otherwise
     * @since 0.3.0
     */
    @Contract(mutates = "this")
    boolean swapLines(int line1, int line2);

    /**
     * Adds an entity line to this hologram.
     *
     * @param entityType entity type
     * @return a new entity hologram line
     * @throws IllegalArgumentException if the entity type is not spawnable
     * @since 0.3.0
     */
    @Contract(value = "_ -> new", mutates = "this")
    EntityHologramLine addEntityLine(EntityType entityType) throws IllegalArgumentException;

    /**
     * Adds an entity line to this hologram.
     *
     * @param entityType entity type
     * @return a new entity hologram line
     * @throws IllegalArgumentException if the entity type is not spawnable
     * @since 0.1.0
     */
    @Contract(value = "_ -> new", mutates = "this")
    EntityHologramLine addEntityLine(Class<? extends Entity> entityType) throws IllegalArgumentException;

    /**
     * Adds an entity line to this hologram at the given index.
     *
     * @param entityType entity type
     * @param index      line index
     * @return a new entity hologram line
     * @throws IllegalArgumentException  if the entity type is not spawnable
     * @throws IndexOutOfBoundsException if the index is out of bounds
     * @since 0.6.0
     */
    @Contract(value = "_, _ -> new", mutates = "this")
    EntityHologramLine addEntityLine(int index, EntityType entityType) throws IllegalArgumentException, IndexOutOfBoundsException;

    /**
     * Adds an entity line to this hologram at the given index.
     *
     * @param entityType entity type
     * @param index      line index
     * @return a new entity hologram line
     * @throws IllegalArgumentException  if the entity type is not spawnable
     * @throws IndexOutOfBoundsException if the index is out of bounds
     * @since 0.6.0
     */
    @Contract(value = "_, _ -> new", mutates = "this")
    EntityHologramLine addEntityLine(int index, Class<? extends Entity> entityType) throws IllegalArgumentException, IndexOutOfBoundsException;

    /**
     * Adds a block line to this hologram.
     *
     * @return a new block hologram line
     * @since 0.1.0
     */
    @Contract(value = " -> new", mutates = "this")
    BlockHologramLine addBlockLine();

    /**
     * Adds a block line to this hologram at the given index.
     *
     * @param index line index
     * @return a new block hologram line
     * @throws IndexOutOfBoundsException if the index is out of bounds
     * @since 0.1.0
     */
    @Contract(value = "_ -> new", mutates = "this")
    BlockHologramLine addBlockLine(int index) throws IndexOutOfBoundsException;

    /**
     * Adds an item line to this hologram.
     *
     * @return a new item hologram line
     * @since 0.1.0
     */
    @Contract(value = " -> new", mutates = "this")
    ItemHologramLine addItemLine();

    /**
     * Adds an item line to this hologram at the given index.
     *
     * @param index line index
     * @return a new item hologram line
     * @throws IndexOutOfBoundsException if the index is out of bounds
     * @since 0.1.0
     */
    @Contract(value = "_ -> new", mutates = "this")
    ItemHologramLine addItemLine(int index) throws IndexOutOfBoundsException;

    /**
     * Adds a text line to this hologram.
     *
     * @return a new text hologram line
     * @since 0.1.0
     */
    @Contract(value = " -> new", mutates = "this")
    TextHologramLine addTextLine();

    /**
     * Adds a text line to this hologram at the given index.
     *
     * @param index line index
     * @return a new text hologram line
     * @throws IndexOutOfBoundsException if the index is out of bounds
     * @since 0.1.0
     */
    @Contract(value = "_ -> new", mutates = "this")
    TextHologramLine addTextLine(int index) throws IndexOutOfBoundsException;

    /**
     * Adds a paged line to this hologram.
     * A paged line can contain multiple pages of different line types
     * that cycle through at a configurable interval.
     *
     * @return a new paged hologram line
     * @since 0.5.0
     */
    @Contract(value = " -> new", mutates = "this")
    PagedHologramLine addPagedLine();

    /**
     * Adds a paged line to this hologram at the given index.
     *
     * @param index line index
     * @return a new paged hologram line
     * @throws IndexOutOfBoundsException if the index is out of bounds
     * @since 0.5.0
     */
    @Contract(value = "_ -> new", mutates = "this")
    PagedHologramLine addPagedLine(int index) throws IndexOutOfBoundsException;

    /**
     * Sets a paged line at the given index.
     *
     * @param index line index
     * @return a new paged hologram line
     * @throws IndexOutOfBoundsException if the index is out of bounds
     * @since 0.5.0
     */
    @Contract(value = "_ -> new", mutates = "this")
    PagedHologramLine setPagedLine(int index) throws IndexOutOfBoundsException;

    /**
     * Sets an entity line at the given index.
     *
     * @param entityType entity type
     * @param index      line index
     * @return a new entity hologram line
     * @throws IllegalArgumentException  if the entity type is not spawnable
     * @throws IndexOutOfBoundsException if the index is out of bounds
     * @since 0.6.0
     */
    @Contract(value = "_, _ -> new", mutates = "this")
    EntityHologramLine setEntityLine(int index, EntityType entityType) throws IllegalArgumentException, IndexOutOfBoundsException;

    /**
     * Sets an entity line at the given index.
     *
     * @param entityType entity type
     * @param index      line index
     * @return a new entity hologram line
     * @throws IllegalArgumentException  if the entity type is not spawnable
     * @throws IndexOutOfBoundsException if the index is out of bounds
     * @since 0.6.0
     */
    @Contract(value = "_, _ -> new", mutates = "this")
    EntityHologramLine setEntityLine(int index, Class<? extends Entity> entityType) throws IllegalArgumentException, IndexOutOfBoundsException;

    /**
     * Sets a block line at the given index.
     *
     * @param index line index
     * @return a new block hologram line
     * @throws IndexOutOfBoundsException if the index is out of bounds
     * @since 0.3.0
     */
    @Contract(value = "_ -> new", mutates = "this")
    BlockHologramLine setBlockLine(int index) throws IndexOutOfBoundsException;

    /**
     * Sets an item line at the given index.
     *
     * @param index line index
     * @return a new item hologram line
     * @throws IndexOutOfBoundsException if the index is out of bounds
     * @since 0.3.0
     */
    @Contract(value = "_ -> new", mutates = "this")
    ItemHologramLine setItemLine(int index) throws IndexOutOfBoundsException;

    /**
     * Sets a text line at the given index.
     *
     * @param index line index
     * @return a new text hologram line
     * @throws IndexOutOfBoundsException if the index is out of bounds
     * @since 0.3.0
     */
    @Contract(value = "_ -> new", mutates = "this")
    TextHologramLine setTextLine(int index) throws IndexOutOfBoundsException;
}
