package net.thenextlvl.hologram;

import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Contract;

/**
 * A page of a hologram with its own lines. Every player sees one page of a hologram at a time.
 * <p>
 * To change the content of a single line, use a {@link net.thenextlvl.hologram.line.PagedHologramLine} instead.
 *
 * @see Hologram#getPages()
 * @since 1.6.0
 */
@ApiStatus.NonExtendable
public interface HologramPage extends HologramLines {
    /**
     * Returns the hologram this page belongs to.
     *
     * @return the hologram
     * @since 1.6.0
     */
    @Contract(pure = true)
    Hologram getHologram();

    /**
     * Returns the index of this page.
     *
     * @return the index, or {@code -1} if the page was removed
     * @since 1.6.0
     */
    @Contract(pure = true)
    int getIndex();
}
