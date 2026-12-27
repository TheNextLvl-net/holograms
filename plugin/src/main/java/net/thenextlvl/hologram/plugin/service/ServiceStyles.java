package net.thenextlvl.hologram.plugin.service;

import net.kyori.adventure.text.format.TextColor;
import net.thenextlvl.hologram.Hologram;
import net.thenextlvl.hologram.HologramPage;
import net.thenextlvl.hologram.line.DisplayHologramLine;
import net.thenextlvl.hologram.line.EntityHologramLine;
import net.thenextlvl.hologram.line.PagedHologramLine;
import net.thenextlvl.hologram.line.StaticHologramLine;
import net.thenextlvl.hologram.line.TextHologramLine;
import net.thenextlvl.service.hologram.HologramStyle;
import org.bukkit.Color;
import org.bukkit.util.Transformation;
import org.joml.Vector3f;
import org.jspecify.annotations.NullMarked;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.stream.Stream;

/**
 * Translates between styles and the properties of lines.
 * <p>
 * Only lines have a style, not the hologram. So the one that was set for the hologram is remembered, and a line has a
 * style of its own if it looks different. After a restart, the hologram has the style of its first line.
 */
@NullMarked
final class ServiceStyles {
    /**
     * How many blocks a view range of 1 is.
     */
    private static final float VIEW_DISTANCE = 64;
    private static final Map<Hologram, HologramStyle> STYLES = Collections.synchronizedMap(new WeakHashMap<>());

    private ServiceStyles() {
    }

    private static Stream<StaticHologramLine> lines(final Hologram hologram) {
        return hologram.getPages().stream().flatMap(HologramPage::getLines).flatMap(line -> switch (line) {
            case final StaticHologramLine single -> Stream.of(single);
            case final PagedHologramLine paged -> paged.getPages();
            default -> Stream.empty();
        });
    }

    /**
     * Reads the style of a hologram, which without one that was set is that of the first line, and what only applies to
     * text that of the first line of text.
     */
    static HologramStyle read(final Hologram hologram) {
        final var remembered = STYLES.get(hologram);
        if (remembered != null) return remembered;
        final var style = lines(hologram).findFirst().map(line -> read(line, HologramStyle.DEFAULT)).orElse(HologramStyle.DEFAULT);
        return lines(hologram).filter(TextHologramLine.class::isInstance).map(TextHologramLine.class::cast).findFirst()
                .map(text -> readText(text, style)).orElse(style);
    }

    static void remember(final Hologram hologram, final HologramStyle style) {
        STYLES.put(hologram, style);
    }

    /**
     * Changes the style of a hologram and of all lines that look like it.
     */
    static void write(final Hologram hologram, final HologramStyle style) {
        final var before = read(hologram);
        lines(hologram).filter(line -> read(line, before).equals(before)).forEach(line -> write(line, style));
        remember(hologram, style);
    }

    /**
     * Reads the style of a line. What does not apply to it is that of the hologram.
     */
    static HologramStyle read(final StaticHologramLine line, final HologramStyle hologram) {
        final var style = hologram.withGlowColor(line.isGlowing() ? line.getGlowColor()
                .map(TextColor::value).map(Color::fromRGB).orElse(Color.WHITE) : null);
        return switch (line) {
            case final TextHologramLine text -> readText(text, readDisplay(text, style));
            case final DisplayHologramLine display -> readDisplay(display, style);
            case final EntityHologramLine entity ->
                    (float) entity.getScale() == style.scale().y() ? style : style.withScale((float) entity.getScale());
            default -> style;
        };
    }

    private static HologramStyle readDisplay(final DisplayHologramLine line, final HologramStyle style) {
        return style.withBillboard(line.getBillboard()).withScale(line.getTransformation().getScale())
                .withBrightness(line.getBrightness().orElse(null)).withShadow(line.getShadowRadius(), line.getShadowStrength())
                .withViewDistance(line.getViewRange() == 1 ? null : Math.round(line.getViewRange() * VIEW_DISTANCE));
    }

    private static HologramStyle readText(final TextHologramLine line, final HologramStyle style) {
        return style.withBackground(line.getBackgroundColor().orElse(null)).withShadowed(line.isShadowed())
                .withSeeThrough(line.isSeeThrough()).withAlignment(line.getAlignment())
                .withTextOpacity(Math.round(25 + (100 - line.getTextOpacity()) * 2.3f))
                .withLineWidth(line.getLineWidth() == Integer.MAX_VALUE ? null : line.getLineWidth());
    }

    /**
     * Changes the style of a line. The opacity of text has steps of about 1% and is at least 25.
     */
    static void write(final StaticHologramLine line, final HologramStyle style) {
        line.setGlowing(style.glowColor() != null);
        line.setGlowColor(style.glowColor() != null ? TextColor.color(style.glowColor().asRGB()) : null);
        if (line instanceof final EntityHologramLine entity) entity.setScale(style.scale().y());
        if (line instanceof final DisplayHologramLine display) {
            final var transformation = display.getTransformation();
            display.setBillboard(style.billboard());
            display.setBrightness(style.brightness());
            display.setTransformation(new Transformation(transformation.getTranslation(), transformation.getLeftRotation(),
                    new Vector3f(style.scale()), transformation.getRightRotation()));
            display.setShadowRadius(style.shadowRadius());
            display.setShadowStrength(style.shadowStrength());
            display.setViewRange(style.viewDistance() != null ? style.viewDistance() / VIEW_DISTANCE : 1);
        }
        if (line instanceof final TextHologramLine text) {
            text.setBackgroundColor(style.background());
            text.setShadowed(style.shadowed());
            text.setSeeThrough(style.seeThrough());
            text.setAlignment(style.alignment());
            text.setTextOpacity(Math.clamp(100 - Math.round((style.textOpacity() - 25) / 2.3f), 0, 100));
            text.setLineWidth(style.lineWidth() != null ? style.lineWidth() : Integer.MAX_VALUE);
        }
    }
}
