
package me.f4dev.trader.listeners

import me.f4dev.trader.services.ConfigService
import me.f4dev.trader.services.Locale
import me.f4dev.trader.services.LocaleService
import me.f4dev.trader.services.VaultService
import org.bukkit.Bukkit
import org.bukkit.Material
import org.bukkit.Sound
import org.bukkit.entity.HumanEntity
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.inventory.InventoryClickEvent
import org.bukkit.event.inventory.InventoryCloseEvent
import org.bukkit.event.inventory.InventoryDragEvent
import org.bukkit.inventory.Inventory
import org.bukkit.inventory.ItemStack
import org.bukkit.scheduler.BukkitTask
import java.util.UUID

private val leftSlots = listOf(
    0, 1, 2, 3, 9, 10, 11, 12,
    18, 19, 20, 21, 27, 28, 29, 30
)

private val rightSlots = listOf(
    5, 6, 7, 8, 14, 15, 16, 17,
    23, 24, 25, 26, 32, 33, 34, 35
)

private enum class TradeState {
    OPEN, COUNTDOWN, COMPLETED, CANCELLED
}

private class TradeSession(
    val inventory: Inventory,
    val left: Player,
    val right: Player
) {
    var state = TradeState.OPEN
    var task: BukkitTask? = null
}

class MenuListener : Listener {

    private val sessions = mutableMapOf<Inventory, TradeSession>()

    private fun getSession(
        inventory: Inventory,
        viewers: List<HumanEntity>
    ): TradeSession? {
        sessions[inventory]?.let { return it }

        val players = viewers.filterIsInstance<Player>()
        if (players.size < 2) return null

        val session = TradeSession(
            inventory,
            players.first(),
            players.last()
        )

        sessions[inventory] = session
        return session
    }

    @EventHandler
    fun onInventoryClick(e: InventoryClickEvent) {
        if (!e.view.title.startsWith(LocaleService.get(Locale.Trading))) return
        if (e.rawSlot < 0) return

        val session = getSession(e.inventory, e.viewers)

        if (session == null) {
            e.isCancelled = true
            return
        }

        val item = e.currentItem
        val name = item?.itemMeta?.displayName

        if (session.state != TradeState.OPEN) {
            e.isCancelled = true

            if (name == LocaleService.get(Locale.Cancel)) {
                cancelSession(session)
            }

            return
        }

        if (e.rawSlot >= e.inventory.size) return

        if (e.isShiftClick) {
            e.isCancelled = true
            return
        }

        if (name == " ") {
            e.isCancelled = true
            return
        }

        if (name == LocaleService.get(Locale.Cancel)) {
            e.isCancelled = true
            cancelSession(session)
            return
        }

        if (name == LocaleService.get(Locale.Confirm) ||
            name == LocaleService.get(Locale.Deny)
        ) {
            e.isCancelled = true
            changeTradeStatus(e, session)
            return
        }

        if (item?.type == Material.GOLD_NUGGET) {
            e.isCancelled = true
            changeBalance(e, session)
            return
        }

        if (session.left.uniqueId == e.whoClicked.uniqueId &&
            rightSlots.contains(e.rawSlot)
        ) {
            e.isCancelled = true
        }

        if (session.right.uniqueId == e.whoClicked.uniqueId &&
            leftSlots.contains(e.rawSlot)
        ) {
            e.isCancelled = true
        }
    }

    @EventHandler
    fun onInventoryDrag(e: InventoryDragEvent) {
        if (e.view.title.startsWith(LocaleService.get(Locale.Trading))) {
            e.isCancelled = true
        }
    }

    @EventHandler
    fun onInventoryClose(e: InventoryCloseEvent) {
        val inventory = e.view.topInventory
        val session = sessions[inventory] ?: return

        if (session.state == TradeState.COMPLETED ||
            session.state == TradeState.CANCELLED
        ) {
            return
        }

        cancelSession(session)
    }

    private fun changeTradeStatus(
        e: InventoryClickEvent,
        session: TradeSession
    ) {
        val player = e.whoClicked
        val slot = e.rawSlot

        val isLeft = player.uniqueId == session.left.uniqueId
        val isRight = player.uniqueId == session.right.uniqueId

        if ((!isLeft || slot != 36) && (!isRight || slot != 44)) return

        val status = e.inventory.getItem(slot)?.type ==
            Material.LIME_STAINED_GLASS_PANE

        val pane = ItemStack(
            if (status) Material.RED_STAINED_GLASS_PANE
            else Material.LIME_STAINED_GLASS_PANE
        )

        val meta = pane.itemMeta
        meta?.setDisplayName(
            if (status) LocaleService.get(Locale.Confirm)
            else LocaleService.get(Locale.Deny)
        )
        pane.itemMeta = meta

        e.inventory.setItem(slot, pane)

        if (e.inventory.getItem(36)?.type ==
                Material.LIME_STAINED_GLASS_PANE &&
            e.inventory.getItem(44)?.type ==
                Material.LIME_STAINED_GLASS_PANE
        ) {
            startCountdown(session)
        }
    }

    private fun startCountdown(session: TradeSession) {
        if (session.state != TradeState.OPEN) return

        val (leftItems, rightItems) = getItems(session.inventory)
        val leftBalance = getBalance(session.inventory, 38)
        val rightBalance = getBalance(session.inventory, 42)

        if (leftItems.isEmpty() && rightItems.isEmpty() &&
            leftBalance == 0 && rightBalance == 0
        ) {
            cancelSession(
                session,
                LocaleService.get(Locale.EmptyTrade)
            )
            return
        }

        session.state = TradeState.COUNTDOWN

        session.left.sendMessage("§eIntercambio: completando en 3 segundos...")
        session.right.sendMessage("§eIntercambio: completando en 3 segundos...")

        session.task = Bukkit.getScheduler().runTaskLater(
            ConfigService.plugin,
            Runnable {
                completeTrade(session)
            },
            60L
        )
    }

    private fun completeTrade(session: TradeSession) {
        if (session.state != TradeState.COUNTDOWN) return

        val left = Bukkit.getPlayer(session.left.uniqueId)
        val right = Bukkit.getPlayer(session.right.uniqueId)

        if (left == null || right == null ||
            !left.isOnline || !right.isOnline ||
            left.openInventory.topInventory != session.inventory ||
            right.openInventory.topInventory != session.inventory
        ) {
            cancelSession(session)
            return
        }

        if (session.inventory.getItem(36)?.type !=
                Material.LIME_STAINED_GLASS_PANE ||
            session.inventory.getItem(44)?.type !=
                Material.LIME_STAINED_GLASS_PANE
        ) {
            cancelSession(session)
            return
        }

        val leftBalance = getBalance(session.inventory, 38)
        val rightBalance = getBalance(session.inventory, 42)

        if (ConfigService.config.getBoolean("economy-support")) {
            val economy = VaultService.economy

            if (economy.getBalance(left) < leftBalance ||
                economy.getBalance(right) < rightBalance
            ) {
                cancelSession(
                    session,
                    LocaleService.get(Locale.InsufficientBalance)
                )
                return
            }

            val leftWithdraw = economy.withdrawPlayer(
                left, leftBalance.toDouble()
            )

            if (!leftWithdraw.transactionSuccess()) {
                cancelSession(
                    session,
                    LocaleService.get(Locale.InsufficientBalance)
                )
                return
            }

            val rightWithdraw = economy.withdrawPlayer(
                right, rightBalance.toDouble()
            )

            if (!rightWithdraw.transactionSuccess()) {
                economy.depositPlayer(left, leftBalance.toDouble())
                cancelSession(
                    session,
                    LocaleService.get(Locale.InsufficientBalance)
                )
                return
            }

            val rightDeposit = economy.depositPlayer(
                right, leftBalance.toDouble()
            )

            val leftDeposit = economy.depositPlayer(
                left, rightBalance.toDouble()
            )

            if (!rightDeposit.transactionSuccess() ||
                !leftDeposit.transactionSuccess()
            ) {
                economy.withdrawPlayer(right, leftBalance.toDouble())
                economy.withdrawPlayer(left, rightBalance.toDouble())
                economy.depositPlayer(left, leftBalance.toDouble())
                economy.depositPlayer(right, rightBalance.toDouble())

                cancelSession(session)
                return
            }
        }

        val (leftItems, rightItems) = getItems(session.inventory)

        leftSlots.forEach { session.inventory.setItem(it, null) }
        rightSlots.forEach { session.inventory.setItem(it, null) }

        session.state = TradeState.COMPLETED
        session.task?.cancel()
        sessions.remove(session.inventory)

        giveItems(right, leftItems)
        giveItems(left, rightItems)

        for (player in listOf(left, right)) {
            player.playSound(
                player.location,
                Sound.ENTITY_VILLAGER_TRADE,
                1.0f,
                1.0f
            )
            player.sendMessage(
                LocaleService.get(Locale.SuccessfulTrade)
            )
            player.closeInventory()
        }
    }

    private fun getItems(
        inventory: Inventory
    ): Pair<MutableList<ItemStack>, MutableList<ItemStack>> {
        val left = mutableListOf<ItemStack>()
        val right = mutableListOf<ItemStack>()

        for (slot in leftSlots) {
            inventory.getItem(slot)?.let { left.add(it.clone()) }
        }

        for (slot in rightSlots) {
            inventory.getItem(slot)?.let { right.add(it.clone()) }
        }

        return Pair(left, right)
    }

    private fun getBalance(inventory: Inventory, slot: Int): Int {
        val prefix = ConfigService.config.getString("balance-prefix") ?: "$"
        val name = inventory.getItem(slot)?.itemMeta?.displayName ?: return 0

        return name.substringAfter(prefix, "0").trim().toIntOrNull() ?: 0
    }

    private fun changeBalance(
        e: InventoryClickEvent,
        session: TradeSession
    ) {
        val player = e.whoClicked
        val slot = e.rawSlot

        if (e.click == org.bukkit.event.inventory.ClickType.DOUBLE_CLICK) return

        if (slot == 38 && player.uniqueId != session.left.uniqueId) return
        if (slot == 42 && player.uniqueId != session.right.uniqueId) return

        val current = getBalance(e.inventory, slot)
        val multiplier = ConfigService.config.getInt("balance-multiplier")

        var updated = current

        if (e.isLeftClick && current > 0) {
            updated = (current - multiplier).coerceAtLeast(0)
        } else if (e.isRightClick) {
            updated = current + multiplier
        }

        val meta = e.currentItem?.itemMeta
        meta?.setDisplayName(
            "${LocaleService.get(Locale.Money)} " +
                "${ConfigService.config.getString("balance-prefix")} $updated"
        )
        e.currentItem?.itemMeta = meta
    }

    private fun giveItems(player: Player, items: List<ItemStack>) {
        for (item in items) {
            val leftovers = player.inventory.addItem(item)

            leftovers.values.forEach {
                player.world.dropItemNaturally(player.location, it)
            }
        }
    }

    private fun cancelSession(
        session: TradeSession,
        message: String = LocaleService.get(Locale.TradeCancelled)
    ) {
        if (session.state == TradeState.COMPLETED ||
            session.state == TradeState.CANCELLED
        ) return

        session.state = TradeState.CANCELLED
        session.task?.cancel()
        sessions.remove(session.inventory)

        val (leftItems, rightItems) = getItems(session.inventory)

        leftSlots.forEach { session.inventory.setItem(it, null) }
        rightSlots.forEach { session.inventory.setItem(it, null) }

        if (session.left.isOnline) giveItems(session.left, leftItems)
        if (session.right.isOnline) giveItems(session.right, rightItems)

        for (player in listOf(session.left, session.right)) {
            if (player.isOnline) {
                player.playSound(
                    player.location,
                    Sound.ENTITY_VILLAGER_NO,
                    1.0f,
                    1.0f
                )
                player.sendMessage(message)

                if (player.openInventory.topInventory == session.inventory) {
                    player.closeInventory()
                }
            }
        }
    }
}
