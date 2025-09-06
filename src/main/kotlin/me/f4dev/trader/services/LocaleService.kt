package me.f4dev.trader.services

import org.bukkit.configuration.file.FileConfiguration
import org.bukkit.configuration.file.YamlConfiguration
import org.bukkit.plugin.java.JavaPlugin
import java.io.File

sealed class Locale(val key: String) {
  data object NoPermission: Locale("no-permission");
  data object Trading: Locale("trading");
  data object Cancel: Locale("cancel");
  data object TradeCancelled: Locale("trade-cancelled");
  data object Confirm: Locale("confirm");
  data object Deny: Locale("deny");
  data object Money: Locale("money");
  data object MouseLeft: Locale("left-button");
  data object MouseRight: Locale("right-button");
  data object EmptyTrade: Locale("empty-trade");
  data object DisablingPlugin: Locale("disabling-plugin");
  data object InsufficientBalance: Locale("insufficient-balance");
  data object Usage: Locale("usage");
  data object Message: Locale("message");
  data object SelfTrade: Locale("self-trade");
  data object TradeRequest: Locale("trade-request");
  data object NoTrade: Locale("no-trade");
  data object TradeNotAccepted: Locale("trade-not-accepted");
  data object PlayerOffline: Locale("player-offline");
  data object SuccessfulTrade: Locale("succesful-trade");
}

object LocaleService {
  private lateinit var plugin: JavaPlugin;
  private lateinit var locale: FileConfiguration;
  private lateinit var language: String;

  fun init(pl: JavaPlugin) {
    plugin = pl;

    val file = File(pl.dataFolder, "locale.yml");

    if (!file.exists()) pl.saveResource("locale.yml", false);

    locale = YamlConfiguration.loadConfiguration(file);
    language = pl.config.getString("language") ?: "en";
  }

  fun get(key: Locale): String = locale.getString("$language.${ key.key }") ?: "An error has occurred while getting localization.";
}