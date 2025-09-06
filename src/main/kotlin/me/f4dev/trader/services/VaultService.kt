package me.f4dev.trader.services

import net.milkbowl.vault.economy.Economy
import org.bukkit.Bukkit
import org.bukkit.plugin.java.JavaPlugin

object VaultService {
  lateinit var economy: Economy;

  fun init(plugin: JavaPlugin) {
    val vaultEconomy = Bukkit.getServicesManager().getRegistration(Economy::class.java);

    if (vaultEconomy != null) {
      economy = vaultEconomy.provider;

    } else {
      plugin.config.set("balance-support", false);
      plugin.logger.severe("Vault or a compatible economy plugin not found, economy support has been disabled.");

      return;
    }
  }
}