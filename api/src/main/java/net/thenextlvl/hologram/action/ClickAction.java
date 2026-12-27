package net.thenextlvl.hologram.action;

import net.thenextlvl.binder.StaticBinder;
import net.thenextlvl.hologram.Copyable;
import net.thenextlvl.hologram.line.HologramLine;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.CheckReturnValue;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.Range;
import org.jspecify.annotations.Nullable;

import java.time.Duration;
import java.util.EnumSet;
import java.util.Optional;

/**
 * Represents a type of click action that can be performed on a hologram line.
 *
 * @since 0.6.0
 */
@ApiStatus.NonExtendable
public interface ClickAction<T> extends Copyable<ClickAction<T>> {
    /**
     * Gets the factory for creating click actions.
     *
     * @return click action factory
     * @since 0.9.0
     */
    static @CheckReturnValue ClickActionFactory factory() {
        return StaticBinder.getInstance(ClickActionFactory.class.getClassLoader()).find(ClickActionFactory.class);
    }

    /**
     * Gets the action type of this click action.
     *
     * @return action type
     * @since 0.6.0
     */
    @Contract(pure = true)
    ActionType<T> getActionType();

    /**
     * Gets the click types of this click action.
     *
     * @return a clone of the click types
     * @since 0.6.0
     */
    @Contract(value = " -> new", pure = true)
    EnumSet<ClickType> getClickTypes();

    /**
     * Sets the click types of this click action.
     *
     * @param clickTypes new click types
     * @return {@code true} if the click types were successfully set, {@code false} otherwise
     * @since 0.6.0
     */
    @Contract(mutates = "this")
    boolean setClickTypes(EnumSet<ClickType> clickTypes);

    /**
     * Checks if this click action supports the given click type.
     *
     * @param type click type to check
     * @return {@code true} if this click action supports the given click type, {@code false} otherwise
     * @since 0.6.0
     */
    @Contract(pure = true)
    boolean isSupportedClickType(ClickType type);

    /**
     * Gets the input of this click action.
     *
     * @return input
     * @since 0.6.0
     */
    @Contract(pure = true)
    T getInput();

    /**
     * Sets the input of this click action.
     *
     * @param input new input
     * @return {@code true} if the input was successfully set, {@code false} otherwise
     * @since 0.6.0
     */
    @Contract(mutates = "this")
    boolean setInput(T input);

    /**
     * Gets the chance of this click action in percent.
     *
     * @return chance in percent
     * @since 0.6.0
     */
    @Contract(pure = true)
    @Range(from = 0, to = 100)
    int getChance();

    /**
     * Sets the chance of this click action in percent.
     *
     * @param chance new chance in percent
     * @return {@code true} if the chance was successfully set, {@code false} otherwise
     * @since 0.6.0
     */
    @Contract(mutates = "this")
    boolean setChance(@Range(from = 0, to = 100) int chance);

    /**
     * Gets the permission required to perform this click action.
     *
     * @return permission
     * @since 0.9.0
     */
    @Contract(pure = true)
    Optional<String> getPermission();

    /**
     * Sets the permission required to perform this click action.
     *
     * @param permission new permission
     * @return {@code true} if the permission was successfully set, {@code false} otherwise
     * @since 0.6.0
     */
    @Contract(mutates = "this")
    boolean setPermission(@Nullable String permission);

    /**
     * Gets the currency name used for transactions of this click action.
     *
     * @return an {@code Optional} containing the name of the currency
     * @since 1.2.0
     */
    @Contract(pure = true)
    Optional<String> getCurrency();

    /**
     * Sets the currency name used for transaction of this click action.
     *
     * @param currency the name of the new currency
     * @return {@code true} if the currency was successfully set, {@code false} otherwise
     * @since 1.2.0
     */
    @Contract(mutates = "this")
    boolean setCurrency(@Nullable String currency);

    /**
     * Gets the cost of this click action.
     *
     * @return cost
     * @since 0.9.0
     */
    @Contract(pure = true)
    double getCost();

    /**
     * Sets the cost of this click action.
     *
     * @param cost new cost
     * @return {@code true} if the cost was successfully set, {@code false} otherwise
     * @since 0.9.0
     */
    @Contract(mutates = "this")
    boolean setCost(double cost);

    /**
     * Gets the cooldown for this click action.
     *
     * @return cooldown
     * @since 0.6.0
     */
    @Contract(pure = true)
    Duration getCooldown();

    /**
     * Sets the cooldown for this click action.
     *
     * @param cooldown new cooldown
     * @return {@code true} if the cooldown was successfully set, {@code false} otherwise
     * @since 0.6.0
     */
    @Contract(mutates = "this")
    boolean setCooldown(Duration cooldown);

    /**
     * Checks if this click action is on cooldown for the given player.
     *
     * @param player player to check
     * @return {@code true} if this click action is on cooldown for the given player, {@code false} otherwise
     * @since 0.6.0
     */
    @Contract(pure = true)
    boolean isOnCooldown(Player player);

    /**
     * Resets the cooldown for the given player.
     *
     * @param player player to reset the cooldown for
     * @return {@code true} if the cooldown was successfully reset, {@code false} otherwise
     * @since 0.6.0
     */
    @Contract(mutates = "this")
    boolean resetCooldown(Player player);

    /**
     * Invokes this click action on the given hologram line for the given player.
     * If the action has a cost, it runs once the player was charged, and not at all if they cannot pay.
     *
     * @param line   hologram line
     * @param player player
     * @return {@code true} if the action was invoked or waits for the payment, {@code false} otherwise
     * @since 0.6.0
     */
    boolean invoke(HologramLine line, Player player);
}
