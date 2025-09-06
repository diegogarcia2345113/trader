package me.f4dev.trader

import me.f4dev.trader.commands.TradeCommand
import me.f4dev.trader.listeners.MenuListener
import me.f4dev.trader.services.ConfigService
import me.f4dev.trader.services.LocaleService
import me.f4dev.trader.services.VaultService
import org.bukkit.plugin.java.JavaPlugin

class Trader : JavaPlugin() {
  override fun onLoad() {
    if (server.pluginManager.getPlugin("Vault") == null) {
      logger.severe("Vault is not installed, disabling...");
      server.pluginManager.disablePlugin(this);

      return;
    }
  }

  override fun onEnable() {
    saveDefaultConfig();

    // Services
    LocaleService.init(this);
    ConfigService.init(this);
    VaultService.init(this);

    // Commands
    this.getCommand("trade")?.setExecutor(TradeCommand(this));

    // Listeners
    this.server.pluginManager.registerEvents(MenuListener(), this);
  }

  override fun onDisable() = logger.info("See ya soon!");
}
