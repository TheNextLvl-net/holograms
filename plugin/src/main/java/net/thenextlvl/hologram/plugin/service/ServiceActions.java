package net.thenextlvl.hologram.plugin.service;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.thenextlvl.hologram.Hologram;
import net.thenextlvl.hologram.HologramLines;
import net.thenextlvl.hologram.action.ActionType;
import net.thenextlvl.hologram.action.ActionTypes;
import net.thenextlvl.hologram.action.PageChange;
import net.thenextlvl.hologram.line.HologramLine;
import net.thenextlvl.hologram.line.PagedHologramLine;
import net.thenextlvl.service.hologram.action.ClickAction;
import net.thenextlvl.service.hologram.action.ClickType;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Translates between the click actions of ServiceIO, which belong to a page, and those of the lines of a page.
 */
@NullMarked
final class ServiceActions {
    private static final String PLAYER = "{player}";
    private static final String PLAYER_TAG = "<player>";

    private ServiceActions() {
    }

    static Map<ClickType, List<ClickAction>> copy(final Map<ClickType, ? extends List<? extends ClickAction>> actions) {
        final var copy = new EnumMap<ClickType, List<ClickAction>>(ClickType.class);
        actions.forEach((type, list) -> {
            if (!list.isEmpty()) copy.put(type, List.copyOf(list));
        });
        return copy;
    }

    /**
     * Reads the actions of all lines; those that several lines have are only read once.
     */
    static Map<ClickType, List<ClickAction>> read(final HologramLines page) {
        final var actions = new EnumMap<ClickType, List<ClickAction>>(ClickType.class);
        page.getLines().map(ServiceActions::read).distinct().toList().forEach(line -> line.forEach((type, list) ->
                actions.merge(type, list, (first, second) -> Stream.concat(first.stream(), second.stream()).toList())));
        return Map.copyOf(actions);
    }

    private static Map<ClickType, List<ClickAction>> read(final HologramLine line) {
        final var actions = new EnumMap<ClickType, List<ClickAction>>(ClickType.class);
        for (final var type : ClickType.values()) {
            final var click = net.thenextlvl.hologram.action.ClickType.valueOf(type.name());
            final var list = line.getActions().values().stream()
                    .filter(action -> action.isSupportedClickType(click))
                    .flatMap(action -> read(line.getHologram(), action).stream()).toList();
            if (!list.isEmpty()) actions.put(type, list);
        }
        return actions;
    }

    static void write(final HologramLines page, final Map<ClickType, List<ClickAction>> actions) {
        page.getLines().toList().forEach(line -> {
            line.getActions().keySet().forEach(line::removeAction);
            write(line, actions);
        });
    }

    private static void write(final HologramLine line, final Map<ClickType, List<ClickAction>> actions) {
        final var hologram = line instanceof PagedHologramLine ? line.getHologram() : null;
        actions.forEach((type, list) -> {
            for (var index = 0; index < list.size(); index++)
                line.addAction("%s-%02d".formatted(type.name().toLowerCase(Locale.ROOT), index + 1), write(hologram, type, list.get(index)));
        });
    }

    /**
     * Returns what gives a new line the actions that all lines of a page share, if they do.
     * <p>
     * They are taken from a line of the same kind if there is one, with everything ServiceIO does not know.
     */
    static Consumer<HologramLine> sharedBy(final HologramLines page) {
        final var lines = page.getLines().toList();
        final var shared = lines.stream().map(ServiceActions::read).distinct().toList();
        if (shared.size() != 1) return line -> {
        };
        final var actions = lines.stream().collect(Collectors.groupingBy(PagedHologramLine.class::isInstance,
                Collectors.mapping(HologramLine::getActions, Collectors.toSet())));
        return line -> {
            final var same = actions.getOrDefault(line instanceof PagedHologramLine, Set.of());
            if (same.isEmpty()) write(line, shared.getFirst());
            else if (same.size() == 1) same.iterator().next().forEach(line::addAction);
        };
    }

    private static Optional<ClickAction> read(final Hologram hologram, final net.thenextlvl.hologram.action.ClickAction<?> action) {
        final var types = ActionTypes.types();
        final var type = action.getActionType();
        return Optional.ofNullable(switch (action.getInput()) {
            case final String text when type.equals(types.sendMessage()) ->
                    new ClickAction.Message(MiniMessage.miniMessage().deserialize(text.replace(PLAYER_TAG, PLAYER).replace('§', '&')));
            case final String command when type.equals(types.runCommand()) ->
                    new ClickAction.PlayerCommand(command.replace(PLAYER_TAG, PLAYER));
            case final String command when type.equals(types.runConsoleCommand()) ->
                    new ClickAction.ConsoleCommand(command.replace(PLAYER_TAG, PLAYER));
            case final String server when type.equals(types.connect()) -> new ClickAction.Connect(server);
            case final org.bukkit.Location location when type.equals(types.teleport()) && location.isWorldLoaded() ->
                    new ClickAction.Teleport(location);
            case final net.kyori.adventure.sound.Sound sound when type.equals(types.playSound()) ->
                    new ClickAction.PlaySound(sound);
            case final PageChange change when isPageOf(hologram, change) -> readPage(type, change);
            default -> null;
        });
    }

    private static boolean isPageOf(final Hologram hologram, final PageChange change) {
        return change.line() == null && (change.hologram() == null || change.hologram().getName().equals(hologram.getName()));
    }

    private static @Nullable ClickAction readPage(final ActionType<?> type, final PageChange change) {
        if (type.equals(ActionTypes.types().setPage())) return new ClickAction.ShowPage(change.page());
        return switch (change.page()) {
            case 1 -> new ClickAction.NextPage();
            case -1 -> new ClickAction.PreviousPage();
            default -> null;
        };
    }

    /**
     * Creates an action. Only a paged line needs the hologram, because it would turn its own page without it.
     */
    private static net.thenextlvl.hologram.action.ClickAction<?> write(@Nullable final Hologram hologram, final ClickType type, final ClickAction action) {
        final var types = ActionTypes.types();
        return switch (action) {
            case ClickAction.Message(final var text) ->
                    create(types.sendMessage(), type, MiniMessage.miniMessage().serialize(text).replace(PLAYER, PLAYER_TAG));
            case ClickAction.PlayerCommand(final var command) ->
                    create(types.runCommand(), type, command.replace(PLAYER, PLAYER_TAG));
            case ClickAction.ConsoleCommand(final var command) ->
                    create(types.runConsoleCommand(), type, command.replace(PLAYER, PLAYER_TAG));
            case ClickAction.Connect(final var server) -> create(types.connect(), type, server);
            case ClickAction.Teleport(final var location) -> create(types.teleport(), type, location);
            case ClickAction.PlaySound(final var sound) -> create(types.playSound(), type, sound);
            case ClickAction.NextPage() -> create(types.cyclePage(), type, new PageChange(hologram, null, 1));
            case ClickAction.PreviousPage() -> create(types.cyclePage(), type, new PageChange(hologram, null, -1));
            case ClickAction.ShowPage(final var page) -> create(types.setPage(), type, new PageChange(hologram, null, page));
        };
    }

    private static <T> net.thenextlvl.hologram.action.ClickAction<T> create(final ActionType<T> action, final ClickType type, final T input) {
        return net.thenextlvl.hologram.action.ClickAction.factory().create(action,
                EnumSet.of(net.thenextlvl.hologram.action.ClickType.valueOf(type.name())), Objects.requireNonNull(input));
    }
}
