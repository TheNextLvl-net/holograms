package net.thenextlvl.hologram.plugin.service;

import net.thenextlvl.hologram.event.PlayerHologramInteractEvent;
import net.thenextlvl.hologram.plugin.models.PaperHologram;
import net.thenextlvl.service.hologram.action.ClickHandlers;
import net.thenextlvl.service.hologram.action.ClickType;
import net.thenextlvl.service.hologram.action.HologramClick;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.jspecify.annotations.NullMarked;

/**
 * Passes clicks on to the handlers that plugins set with ServiceIO.
 */
@NullMarked
public final class ServiceClickListener implements Listener {
    static final ClickHandlers<PaperHologram> HANDLERS = new ClickHandlers<>();

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onHologramInteract(final PlayerHologramInteractEvent event) {
        if (!(event.getLine().getHologram() instanceof final PaperHologram hologram) || !hologram.isClickable()) return;
        if (!HANDLERS.has(hologram)) {
            hologram.setClickable(false);
            return;
        }
        final var page = hologram.getPageOf(event.getLine());
        HANDLERS.call(hologram, new HologramClick(new ServiceHologram(hologram), event.getPlayer(),
                ClickType.valueOf(event.getClickType().name()), page.getIndex(), page.getLineIndex(event.getLine())));
    }
}
