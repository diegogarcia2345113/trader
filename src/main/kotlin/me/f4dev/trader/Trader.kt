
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
            config.set("economy-support", false)
            logger.severe("Vault or a compatible economy plugin not found, economy support has been disabled.")
        }
    }

    override fun onEnable() {
        saveDefaultConfig()

        LocaleService.init(this)
        ConfigService.init(this)
        VaultService.init(this)

        val tradeCommand = TradeCommand(this)
        getCommand("trade")?.setExecutor(tradeCommand)

        server.pluginManager.registerEvents(tradeCommand, this)
        server.pluginManager.registerEvents(MenuListener(), this)
    }

    override fun onDisable() {
        logger.info("See ya soon!")
    }
}
