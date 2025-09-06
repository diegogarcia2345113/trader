package me.f4dev.trader.commands

import me.f4dev.trader.gui.createTradeMenu
import me.f4dev.trader.services.Locale
import me.f4dev.trader.services.LocaleService
import org.bukkit.Bukkit
import org.bukkit.command.Command
import org.bukkit.command.CommandExecutor
import org.bukkit.command.CommandSender
import org.bukkit.entity.Player
import org.bukkit.inventory.Inventory
import org.bukkit.plugin.java.JavaPlugin
import java.util.UUID

val tradeRequests = mutableSetOf<Triple<UUID, UUID, Inventory>>();

class TradeCommand(private val plugin: JavaPlugin) : CommandExecutor {
  override fun onCommand(sender: CommandSender, command: Command, label: String, args: Array<out String?>): Boolean {
    if (sender !is Player || !sender.hasPermission("trader.trade")) {
      sender.sendMessage(LocaleService.get(Locale.NoPermission));

      return true
    }

    if (args.isEmpty()) {
      sender.sendMessage(LocaleService.get(Locale.Usage));

      return true;
    }

    if (args[0] == "a" || args[0] == "d") {
      val tradeRequest = tradeRequests.firstOrNull() { it.second == sender.uniqueId }

      if (tradeRequest != null) {
        tradeRequests.remove(tradeRequest);

        val inventory = tradeRequest.third;
        val player = Bukkit.getPlayer(tradeRequest.first);

        player?.openInventory(inventory);
        sender.openInventory(inventory);

      } else {
        sender.sendMessage(LocaleService.get(Locale.NoTrade));

      }

      return true;
    }

    val player = Bukkit.getPlayer(args[0]!!);

    if (player == null) {
      sender.sendMessage(LocaleService.get(Locale.PlayerOffline));

      return true;
    }

    if (player == sender) {
      sender.sendMessage(LocaleService.get(Locale.SelfTrade))

      return true;
    }

    val previousRequests = tradeRequests.filter { it.first == sender.uniqueId || it.second == sender.uniqueId };

    if (previousRequests.isNotEmpty()) {
      previousRequests.forEach { tradeRequests.remove(it) };

    }

    sender.sendMessage(LocaleService.get(Locale.TradeRequest));
    player.sendMessage(LocaleService.get(Locale.Message).replace("%PLAYER%", sender.name));

    val tradeRequest = Triple(sender.uniqueId, player.uniqueId, createTradeMenu());

    tradeRequests.add(tradeRequest);

    Bukkit.getScheduler().runTaskLater(plugin, Runnable {
      if (tradeRequests.firstOrNull() { it == tradeRequest } != null) {
        sender.sendMessage(LocaleService.get(Locale.TradeNotAccepted));

        tradeRequests.remove(tradeRequest);
      }

    }, 20 * 60L);

    return true;
  }
}