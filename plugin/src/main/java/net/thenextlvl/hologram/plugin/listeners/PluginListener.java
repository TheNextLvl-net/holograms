package net.thenextlvl.hologram.plugin.listeners;

import net.thenextlvl.hologram.plugin.service.ServiceClickListener;
import net.thenextlvl.hologram.plugin.HologramPlugin;
import net.thenextlvl.hologram.plugin.economy.ServiceEconomyProvider;
import net.thenextlvl.hologram.plugin.economy.VaultEconomyProvider;
import net.thenextlvl.hologram.plugin.locale.MiniPlaceholdersFormatter;
import net.thenextlvl.hologram.plugin.locale.PlaceholderAPIFormatter;
import net.thenextlvl.hologram.plugin.locale.ServicePlaceholders;
import net.thenextlvl.hologram.plugin.service.ServiceHologramController;
import net.thenextlvl.service.hologram.HologramController;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.server.PluginEnableEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.ServicePriority;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PluginListener implements Listener {
    private final HologramPlugin plugin;

    public PluginListener(final HologramPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPluginEnable(final PluginEnableEvent event) {
        if (isPlugin(event.getPlugin(), "PlaceholderAPI")) {
            plugin.papiFormatter = new PlaceholderAPIFormatter();
            if (plugin.servicePlaceholders == null)
                plugin.getComponentLogger().info("PlaceholderAPI detected, using for placeholders");
        }
        if (isPlugin(event.getPlugin(), "MiniPlaceholders")) {
            plugin.miniFormatter = new MiniPlaceholdersFormatter();
            if (plugin.servicePlaceholders == null)
                plugin.getComponentLogger().info("MiniPlaceholders detected, using for placeholders");
        }

        if (isPlugin(event.getPlugin(), "ServiceIO")) {
            final var version = event.getPlugin().getPluginMeta().getVersion();
            if (supportsServices(event.getPlugin())) {
                plugin.getServer().getServicesManager().register(
                        HologramController.class,
                        new ServiceHologramController(plugin),
                        plugin,
                        ServicePriority.Highest
                );

                plugin.getServer().getPluginManager().registerEvents(new ServiceClickListener(), plugin);

                plugin.economyProvider = new ServiceEconomyProvider();
                plugin.servicePlaceholders = new ServicePlaceholders();
                plugin.getComponentLogger().info("ServiceIO detected, using for all services");
            } else {
                plugin.getComponentLogger().warn("ServiceIO version {} is not supported (requires 3.0.0-rc.0 or newer)", version);
            }
        } else if (isPlugin(event.getPlugin(), "Vault")) {
            plugin.economyProvider = new VaultEconomyProvider(event.getPlugin());
            plugin.getComponentLogger().info("Vault detected, using for economy");
        }
    }

    /**
     * Checks for the placeholder API of version 3, which the snapshots of version 3 do not have.
     */
    private boolean supportsServices(final Plugin serviceIO) {
        try {
            Class.forName("net.thenextlvl.service.placeholder.Placeholders", false, serviceIO.getClass().getClassLoader());
            return true;
        } catch (final ClassNotFoundException e) {
            return false;
        }
    }

    private boolean isPlugin(final Plugin plugin, final String name) {
        return plugin.getName().equals(name) || plugin.getPluginMeta().getProvidedPlugins().contains(name);
    }
}
