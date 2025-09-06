package me.f4dev.trader.services

import org.bukkit.configuration.file.FileConfiguration
import org.bukkit.plugin.java.JavaPlugin

object ConfigService {
  lateinit var config: FileConfiguration;
  lateinit var plugin: JavaPlugin;

  fun init(pl: JavaPlugin) {
    config = pl.config;
    plugin = pl;
  }
}