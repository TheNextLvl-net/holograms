package net.thenextlvl.hologram.plugin.service;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.thenextlvl.hologram.HologramLines;
import net.thenextlvl.hologram.line.BlockHologramLine;
import net.thenextlvl.hologram.line.DisplayHologramLine;
import net.thenextlvl.hologram.line.EntityHologramLine;
import net.thenextlvl.hologram.line.ItemHologramLine;
import net.thenextlvl.hologram.line.PagedHologramLine;
import net.thenextlvl.hologram.line.StaticHologramLine;
import net.thenextlvl.hologram.line.TextHologramLine;
import net.thenextlvl.service.hologram.HologramStyle;
import net.thenextlvl.service.hologram.line.BlockLine;
import net.thenextlvl.service.hologram.line.EntityLine;
import net.thenextlvl.service.hologram.line.HologramLine;
import net.thenextlvl.service.hologram.line.ItemLine;
import net.thenextlvl.service.hologram.line.LineSettings;
import net.thenextlvl.service.hologram.line.PagedLine;
import net.thenextlvl.service.hologram.line.TextLine;
import org.joml.Vector3f;
import org.jspecify.annotations.NullMarked;

import java.time.Duration;
import java.util.List;

/**
 * Translates between the lines of ServiceIO and the lines of a hologram.
 */
@NullMarked
final class ServiceLines {
    private static final Duration TICK = Duration.ofMillis(50);

    private ServiceLines() {
    }

    static boolean canDisplay(final HologramLine line) {
        if (line instanceof final PagedLine paged) return paged.pages().stream().allMatch(ServiceLines::canDisplay);
        return !(line instanceof final EntityLine entity) || entity.type().getEntityClass() != null && entity.type().isSpawnable();
    }

    static void requireDisplayable(final List<HologramLine> lines) {
        lines.stream().filter(line -> !canDisplay(line)).findFirst().ifPresent(line -> {
            throw new UnsupportedOperationException("Holograms cannot display " + line);
        });
    }

    static List<HologramLine> read(final HologramLines page, final HologramStyle style) {
        return page.getLines().map(line -> read(line, style)).toList();
    }

    private static HologramLine read(final net.thenextlvl.hologram.line.HologramLine line, final HologramStyle style) {
        return switch (line) {
            case final StaticHologramLine single -> readContent(single).withSettings(readSettings(single, style));
            case final PagedHologramLine paged -> readPaged(paged, style);
            default -> throw new IllegalStateException("Unexpected line: " + line);
        };
    }

    /**
     * Reads a paged line. Settings that all pages share are those of the line.
     */
    private static HologramLine readPaged(final PagedHologramLine line, final HologramStyle style) {
        final var permission = line.getViewPermission().orElse(null);
        final var pages = line.getPages().map(page -> read(page, style)).toList();
        if (pages.isEmpty()) return HologramLine.text(Component.empty()).withViewPermission(permission);
        final var shared = pages.getFirst().settings();
        final var interval = line.getInterval().compareTo(TICK) < 0 ? TICK : line.getInterval();
        return pages.stream().allMatch(page -> page.settings().equals(shared))
                ? new PagedLine(pages.stream().map(page -> page.withSettings(LineSettings.DEFAULT)).toList(), interval,
                permission != null ? shared.withViewPermission(permission) : shared)
                : new PagedLine(pages, interval, LineSettings.DEFAULT.withViewPermission(permission));
    }

    private static HologramLine readContent(final StaticHologramLine line) {
        return switch (line) {
            case final TextHologramLine text -> HologramLine.text(text.getUnparsedText()
                    .<Component>map(string -> MiniMessage.miniMessage().deserialize(string.replace('§', '&')))
                    .orElseGet(Component::empty));
            case final ItemHologramLine item -> HologramLine.item(item.getItemStack());
            case final BlockHologramLine block -> HologramLine.block(block.getBlock());
            case final EntityHologramLine entity -> HologramLine.entity(entity.getEntityType());
            default -> throw new IllegalStateException("Unexpected line: " + line);
        };
    }

    private static LineSettings readSettings(final StaticHologramLine line, final HologramStyle style) {
        final var offset = switch (line) {
            case final DisplayHologramLine display -> display.getOffset();
            case final EntityHologramLine entity -> entity.getOffset();
            default -> LineSettings.DEFAULT.offset();
        };
        final var own = ServiceStyles.read(line, style);
        return new LineSettings(offset, own.equals(style) ? null : own, line.getViewPermission().orElse(null));
    }

    /**
     * Changes the lines between the first and the last difference, so that all others keep their text with its tags and
     * the properties ServiceIO does not know. New lines get the actions all others share.
     */
    static void write(final HologramLines page, final List<HologramLine> lines, final HologramStyle style) {
        final var before = read(page, style);
        final var actions = ServiceActions.sharedBy(page);
        final var shorter = Math.min(before.size(), lines.size());
        var start = 0;
        while (start < shorter && before.get(start).equals(lines.get(start))) start++;
        var end = 0;
        while (end < shorter - start && before.get(before.size() - 1 - end).equals(lines.get(lines.size() - 1 - end))) end++;

        final var newEnd = lines.size() - end;
        for (var index = before.size() - end - 1; index >= Math.max(start, newEnd); index--) page.removeLine(index);
        for (var index = start; index < newEnd; index++) {
            final var exists = index < before.size() - end;
            if (exists && page.getLine(index).orElseThrow() instanceof final StaticHologramLine line
                    && update(line, before.get(index), lines.get(index), style)) continue;
            actions.accept(add(page, index, exists, lines.get(index), style));
        }
    }

    /**
     * Changes a line that shows the same kind of content.
     *
     * @return whether that was possible
     */
    private static boolean update(final StaticHologramLine line, final HologramLine before, final HologramLine value, final HologramStyle style) {
        if (before.getClass() != value.getClass()) return false;
        if (!before.withSettings(LineSettings.DEFAULT).equals(value.withSettings(LineSettings.DEFAULT))) writeContent(line, value);
        if (!before.settings().equals(value.settings())) writeSettings(line, value.settings(), style);
        return true;
    }

    private static void writeContent(final StaticHologramLine line, final HologramLine value) {
        switch (value) {
            case final TextLine text -> ((TextHologramLine) line).setText(text.text());
            case final ItemLine item -> ((ItemHologramLine) line).setItemStack(item.item());
            case final BlockLine block -> ((BlockHologramLine) line).setBlock(block.block());
            case final EntityLine entity -> ((EntityHologramLine) line).setEntityType(entity.type());
            case final PagedLine ignored -> throw new IllegalStateException("A page cannot be paged itself");
        }
    }

    private static void writeSettings(final StaticHologramLine line, final LineSettings settings, final HologramStyle style) {
        ServiceStyles.write(line, settings.style() != null ? settings.style() : style);
        if (line instanceof final DisplayHologramLine display) display.setOffset(new Vector3f(settings.offset()));
        if (line instanceof final EntityHologramLine entity) entity.setOffset(new Vector3f(settings.offset()));
        line.setViewPermission(settings.viewPermission());
    }

    private static net.thenextlvl.hologram.line.HologramLine add(
            final HologramLines page, final int index, final boolean replace, final HologramLine value, final HologramStyle style
    ) {
        if (value instanceof final PagedLine paged) {
            final var line = replace ? page.setPagedLine(index) : page.addPagedLine(index);
            line.setInterval(paged.interval());
            for (var i = 0; i < paged.pages().size(); i++) addPage(line, paged.page(i), style);
            return line;
        }
        final var line = switch (value) {
            case final TextLine ignored -> replace ? page.setTextLine(index) : page.addTextLine(index);
            case final ItemLine ignored -> replace ? page.setItemLine(index) : page.addItemLine(index);
            case final BlockLine ignored -> replace ? page.setBlockLine(index) : page.addBlockLine(index);
            case final EntityLine entity ->
                    replace ? page.setEntityLine(index, entity.type()) : page.addEntityLine(index, entity.type());
            case final PagedLine ignored -> throw new IllegalStateException("A paged line has pages");
        };
        writeContent(line, value);
        writeSettings(line, value.settings(), style);
        return line;
    }

    private static void addPage(final PagedHologramLine line, final HologramLine value, final HologramStyle style) {
        final var page = switch (value) {
            case final TextLine ignored -> line.addTextPage();
            case final ItemLine ignored -> line.addItemPage();
            case final BlockLine ignored -> line.addBlockPage();
            case final EntityLine entity -> line.addEntityPage(entity.type());
            case final PagedLine ignored -> throw new IllegalStateException("A page cannot be paged itself");
        };
        writeContent(page, value);
        writeSettings(page, value.settings(), style);
    }
}
