package net.thenextlvl.hologram.event;

import net.thenextlvl.hologram.Hologram;
import net.thenextlvl.hologram.HologramPage;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Contract;

/**
 * Called when a player gets to see another page of a hologram.
 *
 * @see Hologram#setPage(Player, int)
 * @see HologramPageChangeEvent
 * @since 1.6.0
 */
public final class HologramPageTurnEvent extends HologramEvent implements Cancellable {
    private static final HandlerList handlers = new HandlerList();
    private final HologramPage newPage;
    private final HologramPage oldPage;
    private final Player player;
    private boolean cancelled;

    @ApiStatus.Internal
    public HologramPageTurnEvent(final Hologram hologram, final Player player, final HologramPage oldPage, final HologramPage newPage) {
        super(hologram);
        this.player = player;
        this.oldPage = oldPage;
        this.newPage = newPage;
    }

    /**
     * Returns the player for whom the page is changing.
     *
     * @return the player
     * @since 1.6.0
     */
    @Contract(pure = true)
    public Player getPlayer() {
        return player;
    }

    /**
     * Returns the page the player saw so far.
     *
     * @return the old page
     * @since 1.6.0
     */
    @Contract(pure = true)
    public HologramPage getOldPage() {
        return oldPage;
    }

    /**
     * Returns the page the player will see.
     *
     * @return the new page
     * @since 1.6.0
     */
    @Contract(pure = true)
    public HologramPage getNewPage() {
        return newPage;
    }

    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    @Override
    public void setCancelled(final boolean cancel) {
        this.cancelled = cancel;
    }

    @Override
    public HandlerList getHandlers() {
        return handlers;
    }

    @Contract(pure = true)
    public static HandlerList getHandlerList() {
        return handlers;
    }
}
