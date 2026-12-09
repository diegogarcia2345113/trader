
package me.f4dev.trader.commands

import me.f4dev.trader.gui.createTradeMenu
import me.f4dev.trader.services.Locale
import me.f4dev.trader.services.LocaleService
import org.bukkit.Bukkit
import org.bukkit.command.Command
import org.bukkit.command.CommandExecutor
import org.bukkit.command.CommandSender
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.player.PlayerInteractEntityEvent
import org.bukkit.inventory.EquipmentSlot
import org.bukkit.inventory.Inventory
import org.bukkit.plugin.java.JavaPlugin
import java.util.UUID

val tradeRequests = mutableSetOf<Triple<UUID, UUID, Inventory>>()

class TradeCommand(private val plugin: JavaPlugin) : CommandExecutor, Listener {

    override fun onCommand(
        sender: CommandSender,
        command: Command,
        label: String,
        args: Array<out String?>
    ): Boolean {
        if (sender !is Player || !sender.hasPermission("trader.trade")) {
            sender.sendMessage(LocaleService.get(Locale.NoPermission))
            return true
        }

        if (args.isEmpty()) {
            sender.sendMessage(LocaleService.get(Locale.Usage))
            return true
        }

        when (args[0]?.lowercase()) {
            "a" -> {
                acceptRequest(sender)
                return true
            }
            "d" -> {
                denyRequest(sender)
                return true
            }
        }

        val target = Bukkit.getPlayer(args[0] ?: "")
        if (target == null) {
            sender.sendMessage(LocaleService.get(Locale.PlayerOffline))
            return true
        }

        sendRequest(sender, target)
        return true
    }

    @EventHandler
    fun onPlayerInteractEntity(event: PlayerInteractEntityEvent) {
        if (event.hand != EquipmentSlot.HAND) return
        if (!event.player.isSneaking) return

        val target = event.rightClicked as? Player ?: return
        val sender = event.player

        event.isCancelled = true

        if (!sender.hasPermission("trader.trade")) {
            sender.sendMessage(LocaleService.get(Locale.NoPermission))
            return
        }

        val incoming = tradeRequests.firstOrNull {
            it.first == target.uniqueId && it.second == sender.uniqueId
        }

        if (incoming != null) {
            acceptRequest(sender)
        } else {
            sendRequest(sender, target)
        }
    }

    private fun sendRequest(sender: Player, target: Player) {
        if (sender.uniqueId == target.uniqueId) {
            sender.sendMessage(LocaleService.get(Locale.SelfTrade))
            return
        }

        if (tradeRequests.any {
                it.first == sender.uniqueId && it.second == target.uniqueId
            }) {
            sender.sendMessage(LocaleService.get(Locale.TradeRequest))
            return
        }

        val previousRequests = tradeRequests.filter {
            it.first == sender.uniqueId || it.second == sender.uniqueId
        }
        tradeRequests.removeAll(previousRequests.toSet())

        val request = Triple(sender.uniqueId, target.uniqueId, createTradeMenu())
        tradeRequests.add(request)

        sender.sendMessage(LocaleService.get(Locale.TradeRequest))
        target.sendMessage(
            LocaleService.get(Locale.Message).replace("%PLAYER%", sender.name)
        )

        Bukkit.getScheduler().runTaskLater(plugin, Runnable {
            if (tradeRequests.remove(request)) {
                if (sender.isOnline) {
                    sender.sendMessage(LocaleService.get(Locale.TradeNotAccepted))
                }
                if (target.isOnline) {
                    target.sendMessage(LocaleService.get(Locale.TradeNotAccepted))
                }
            }
        }, 20L * 60L)
    }

    private fun acceptRequest(receiver: Player) {
        val request = tradeRequests.firstOrNull {
            it.second == receiver.uniqueId
        }

        if (request == null) {
            receiver.sendMessage(LocaleService.get(Locale.NoTrade))
            return
        }

        val requester = Bukkit.getPlayer(request.first)
        if (requester == null) {
            tradeRequests.remove(request)
            receiver.sendMessage(LocaleService.get(Locale.PlayerOffline))
            return
        }

        tradeRequests.remove(request)

        requester.openInventory(request.third)
        receiver.openInventory(request.third)
    }

    private fun denyRequest(receiver: Player) {
        val request = tradeRequests.firstOrNull {
            it.second == receiver.uniqueId
        }

        if (request == null) {
            receiver.sendMessage(LocaleService.get(Locale.NoTrade))
            return
        }

        tradeRequests.remove(request)

        receiver.sendMessage(LocaleService.get(Locale.TradeCancelled))
        Bukkit.getPlayer(request.first)?.sendMessage(
            LocaleService.get(Locale.TradeCancelled)
        )
    }
}
