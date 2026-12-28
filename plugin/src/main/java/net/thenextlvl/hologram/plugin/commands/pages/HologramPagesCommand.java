package net.thenextlvl.hologram.plugin.commands.pages;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import net.kyori.adventure.text.minimessage.tag.resolver.Formatter;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.thenextlvl.hologram.Hologram;
import net.thenextlvl.hologram.plugin.HologramPlugin;
import net.thenextlvl.hologram.plugin.commands.brigadier.BrigadierCommand;
import org.bukkit.entity.Player;
import org.jspecify.annotations.NullMarked;

import java.util.stream.IntStream;

import static com.mojang.brigadier.Command.SINGLE_SUCCESS;
import static net.thenextlvl.hologram.plugin.commands.HologramCommand.hologramArgument;
import static net.thenextlvl.hologram.plugin.commands.HologramCommand.shownPage;

/**
 * Manages the pages of a hologram. The pages of a single line are managed with the page command.
 */
@NullMarked
public final class HologramPagesCommand extends BrigadierCommand {
    private static final SuggestionProvider<CommandSourceStack> PAGES = (context, builder) -> {
        final var hologram = context.getLastChild().getArgument("hologram", Hologram.class);
        IntStream.rangeClosed(1, hologram.getPageCount()).mapToObj(String::valueOf)
                .filter(page -> page.contains(builder.getRemaining())).forEach(builder::suggest);
        return builder.buildFuture();
    };

    private HologramPagesCommand(final HologramPlugin plugin, final String name, final String permission) {
        super(plugin, name, permission);
    }

    public static LiteralArgumentBuilder<CommandSourceStack> create(final HologramPlugin plugin) {
        final var command = new HologramPagesCommand(plugin, "pages", "holograms.command.pages");
        return command.create()
                .then(subCommand(plugin, "add").then(hologramArgument(plugin).executes(command::add)))
                .then(subCommand(plugin, "insert").then(hologramArgument(plugin)
                        .then(page("page").executes(command::insert))))
                .then(subCommand(plugin, "list").then(hologramArgument(plugin).executes(command::list)))
                .then(subCommand(plugin, "move").then(hologramArgument(plugin)
                        .then(page("from").then(page("to").executes(command::move)))))
                .then(subCommand(plugin, "remove").then(hologramArgument(plugin)
                        .then(page("page").executes(command::remove))))
                .then(subCommand(plugin, "show").requires(source -> source.getSender() instanceof Player
                        && source.getSender().hasPermission("holograms.command.pages.show"))
                        .then(hologramArgument(plugin).then(page("page").executes(command::show))));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> subCommand(final HologramPlugin plugin, final String name) {
        return new HologramPagesCommand(plugin, name, "holograms.command.pages." + name).create();
    }

    private static RequiredArgumentBuilder<CommandSourceStack, Integer> page(final String name) {
        return Commands.argument(name, IntegerArgumentType.integer(1)).suggests(PAGES);
    }

    private int add(final CommandContext<CommandSourceStack> context) {
        final var hologram = context.getArgument("hologram", Hologram.class);
        return added(context, hologram, hologram.getPageCount());
    }

    private int insert(final CommandContext<CommandSourceStack> context) {
        final var hologram = context.getArgument("hologram", Hologram.class);
        final var index = context.getArgument("page", int.class) - 1;
        if (index > hologram.getPageCount()) return result(context, false, "hologram.page.invalid");
        return added(context, hologram, index);
    }

    /**
     * Adds a page and shows it to the player who added it, so that they can add lines to it.
     */
    private int added(final CommandContext<CommandSourceStack> context, final Hologram hologram, final int index) {
        hologram.addPage(index);
        if (context.getSource().getSender() instanceof final Player player) hologram.setPage(player, index);
        return result(context, true, "hologram.pages.add", Formatter.number("page", index + 1));
    }

    private int list(final CommandContext<CommandSourceStack> context) {
        final var hologram = context.getArgument("hologram", Hologram.class);
        final var shown = shownPage(context, hologram).getIndex();
        result(context, true, "hologram.pages.list.header", Formatter.number("count", hologram.getPageCount()));
        hologram.getPages().forEach(page -> result(context, true, "hologram.pages.list.entry",
                Formatter.number("page", page.getIndex() + 1),
                Formatter.number("lines", page.getLineCount()),
                Formatter.booleanChoice("shown", page.getIndex() == shown)));
        return SINGLE_SUCCESS;
    }

    private int move(final CommandContext<CommandSourceStack> context) {
        final var hologram = context.getArgument("hologram", Hologram.class);
        final var from = context.getArgument("from", int.class);
        final var to = context.getArgument("to", int.class);
        final var success = hologram.movePage(from - 1, to - 1);
        return result(context, success, success ? "hologram.pages.move" : "hologram.page.move.failed",
                Formatter.number("from", from), Formatter.number("to", to));
    }

    private int remove(final CommandContext<CommandSourceStack> context) {
        final var hologram = context.getArgument("hologram", Hologram.class);
        final var page = context.getArgument("page", int.class);
        if (hologram.getPageCount() == 1) return result(context, false, "hologram.pages.remove.last");
        final var success = hologram.removePage(page - 1);
        return result(context, success, success ? "hologram.pages.remove" : "hologram.page.invalid", Formatter.number("page", page));
    }

    private int show(final CommandContext<CommandSourceStack> context) {
        final var hologram = context.getArgument("hologram", Hologram.class);
        final var page = context.getArgument("page", int.class);
        if (page > hologram.getPageCount()) return result(context, false, "hologram.page.invalid");
        hologram.setPage((Player) context.getSource().getSender(), page - 1);
        return result(context, true, "hologram.pages.show", Formatter.number("page", page));
    }

    private int result(final CommandContext<CommandSourceStack> context, final boolean success, final String message, final TagResolver... placeholders) {
        plugin.bundle().sendMessage(context.getSource().getSender(), message, TagResolver.resolver(placeholders),
                Placeholder.unparsed("hologram", context.getArgument("hologram", Hologram.class).getName()));
        return success ? SINGLE_SUCCESS : 0;
    }
}
