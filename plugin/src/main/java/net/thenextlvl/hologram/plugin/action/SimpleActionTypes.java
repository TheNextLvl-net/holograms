package net.thenextlvl.hologram.plugin.action;

import com.google.common.io.ByteStreams;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.title.Title;
import net.thenextlvl.hologram.Hologram;
import net.thenextlvl.hologram.action.ActionType;
import net.thenextlvl.hologram.action.ActionTypes;
import net.thenextlvl.hologram.action.PageChange;
import net.thenextlvl.hologram.action.UnparsedTitle;
import net.thenextlvl.hologram.line.HologramLine;
import net.thenextlvl.hologram.line.PagedHologramLine;
import net.thenextlvl.hologram.plugin.HologramPlugin;
import net.thenextlvl.hologram.plugin.models.PaperHologram;
import net.thenextlvl.hologram.plugin.models.line.PaperTextHologramLine;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.jspecify.annotations.NullMarked;

import java.net.InetSocketAddress;
import java.util.function.Consumer;

import static org.bukkit.event.player.PlayerTeleportEvent.TeleportCause.PLUGIN;

@NullMarked
public final class SimpleActionTypes implements ActionTypes {
    public static final ActionTypes INSTANCE = new SimpleActionTypes();
    private static final HologramPlugin plugin = JavaPlugin.getPlugin(HologramPlugin.class);

    private final ActionType<String> sendActionbar = ActionType.create("send_actionbar", String.class, (line, player, actionbar) -> {
        player.sendActionBar(PaperTextHologramLine.parse(plugin, (PaperHologram) line.getHologram(), line, actionbar, player));
    });

    private final ActionType<String> sendMessage = ActionType.create("send_message", String.class, (line, player, message) -> {
        player.sendMessage(PaperTextHologramLine.parse(plugin, (PaperHologram) line.getHologram(), line, message, player));
    });

    private final ActionType<InetSocketAddress> transfer = ActionType.create("transfer", InetSocketAddress.class, (line, player, address) -> {
        player.transfer(address.getHostName(), address.getPort());
    });

    private final ActionType<Location> teleport = ActionType.create("teleport", Location.class, (line, player, location) -> {
        if (location.isWorldLoaded()) player.teleportAsync(location, PLUGIN);
        else plugin.getComponentLogger().warn("Invalid target world for teleport for hologram {} ({})",
                line.getHologram().getName(), location);
    });

    private final ActionType<Sound> playSound = ActionType.create("play_sound", Sound.class, (line, player, input) -> {
        player.playSound(input);
    });

    private final ActionType<String> runConsoleCommand = ActionType.create("run_console_command", String.class, (line, player, input) -> {
        var command = input.replace("<player>", player.getName());
        player.getServer().dispatchCommand(player.getServer().getConsoleSender(), command);
    });

    private final ActionType<String> runCommand = ActionType.create("run_command", String.class, (line, player, command) -> {
        player.performCommand(command.replace("<player>", player.getName()));
    });

    private final ActionType<UnparsedTitle> sendTitle = ActionType.create("send_title", UnparsedTitle.class, (line, player, title) -> {
        var titleComponent = PaperTextHologramLine.parse(plugin, (PaperHologram) line.getHologram(), line, title.title(), player);
        var subtitleComponent = PaperTextHologramLine.parse(plugin, (PaperHologram) line.getHologram(), line, title.subtitle(), player);
        player.showTitle(Title.title(titleComponent, subtitleComponent, title.times()));
    });

    private final ActionType<String> connect = ActionType.create("connect", String.class, (line, player, server) -> {
        var dataOutput = ByteStreams.newDataOutput();
        dataOutput.writeUTF("Connect");
        dataOutput.writeUTF(server);
        player.sendPluginMessage(plugin, "BungeeCord", dataOutput.toByteArray());
    });

    private final ActionType<PageChange> cyclePage = ActionType.create("cycle_page", PageChange.class, (line, player, change) -> {
        changePage(line, player, change,
                pagedLine -> pagedLine.cyclePage(player, change.page()),
                hologram -> hologram.cyclePage(player, change.page()));
    });

    private final ActionType<PageChange> setPage = ActionType.create("set_page", PageChange.class, (line, player, change) -> {
        changePage(line, player, change, pagedLine -> {
            if (isPage(change, pagedLine.getPageCount(), line)) pagedLine.setPage(player, change.page());
        }, hologram -> {
            if (isPage(change, hologram.getPageCount(), line)) hologram.setPage(player, change.page());
        });
    });

    /**
     * Changes the page of the given line, or of the clicked line if it is paged, and otherwise that of the hologram.
     * If the clicked hologram is given explicitly, that of the hologram is changed even if the line is paged.
     */
    private void changePage(
            final HologramLine line, final Player player, final PageChange change,
            final Consumer<PagedHologramLine> pagedLine, final Consumer<Hologram> pages
    ) {
        final var target = change.hologram() != null ? change.hologram() : line.getHologram();
        final var hologram = target.getHologram().orElse(null);
        if (hologram == null) {
            plugin.getComponentLogger().warn("Hologram {} does not exist", target.getName());
        } else if (change.line() != null) {
            hologram.getCurrentPage(player).getLine(change.line(), PagedHologramLine.class).ifPresentOrElse(pagedLine, () ->
                    plugin.getComponentLogger().warn("Line {} of hologram {} is not a paged line", change.line() + 1, hologram.getName()));
        } else if (line instanceof final PagedHologramLine clicked && hologram.equals(line.getHologram())
                && (change.hologram() == null || hologram.getPageCount() == 1)) {
            pagedLine.accept(clicked);
        } else if (hologram.getPageCount() > 1) {
            pages.accept(hologram);
        } else {
            plugin.getComponentLogger().warn("Hologram {} has only one page", hologram.getName());
        }
    }

    private boolean isPage(final PageChange change, final int pages, final HologramLine line) {
        if (change.page() >= 0 && change.page() < pages) return true;
        plugin.getComponentLogger().warn("Invalid page index for hologram {}: {}/{}", line.getHologram().getName(), change.page(), pages);
        return false;
    }

    @Override
    public ActionType<String> sendActionbar() {
        return sendActionbar;
    }

    @Override
    public ActionType<String> sendMessage() {
        return sendMessage;
    }

    @Override
    public ActionType<InetSocketAddress> transfer() {
        return transfer;
    }

    @Override
    public ActionType<Location> teleport() {
        return teleport;
    }

    @Override
    public ActionType<Sound> playSound() {
        return playSound;
    }

    @Override
    public ActionType<String> runConsoleCommand() {
        return runConsoleCommand;
    }

    @Override
    public ActionType<String> runCommand() {
        return runCommand;
    }

    @Override
    public ActionType<UnparsedTitle> sendTitle() {
        return sendTitle;
    }

    @Override
    public ActionType<String> connect() {
        return connect;
    }

    @Override
    public ActionType<PageChange> cyclePage() {
        return cyclePage;
    }

    @Override
    public ActionType<PageChange> setPage() {
        return setPage;
    }
}
