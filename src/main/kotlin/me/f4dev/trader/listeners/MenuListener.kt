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
import org.bukkit.event.inventory.ClickType
import org.bukkit.event.inventory.InventoryClickEvent
import org.bukkit.event.inventory.InventoryCloseEvent
import org.bukkit.event.inventory.InventoryDragEvent
import org.bukkit.event.inventory.InventoryType
import org.bukkit.inventory.Inventory
import org.bukkit.inventory.ItemStack

val sides = Pair(
  listOf(0, 1, 2, 3, 9, 10, 11, 12, 18, 19, 20, 21, 27, 28, 29, 30),
  listOf(5, 6, 7, 8, 14, 15, 16, 17, 23, 24, 25, 26, 32, 33, 34, 35)
);

val trades = mutableSetOf<Pair<Player, Player>>();

data class MutablePair<T1, T2>(var first: T1, var second: T2);

class MenuListener : Listener {
  @EventHandler
  fun onInventoryClick(e: InventoryClickEvent) {
    if (e.view.title.startsWith(LocaleService.get(Locale.Trading))) {
      if (e.isShiftClick) {
        e.isCancelled = true;

        return;
      }

      val item = e.currentItem?.itemMeta?.displayName;
      val material = e.currentItem?.type;
      val players = e.viewers;

      var balanceLeft = e.inventory.getItem(38)?.itemMeta?.displayName?.split(ConfigService.config.getString("balance-prefix")!!)?.last()?.trim();
      var balanceRight = e.inventory.getItem(42)?.itemMeta?.displayName?.split(ConfigService.config.getString("balance-prefix")!!)?.last()?.trim();

      val balance = MutablePair(0, 0);

      when (material) {
        Material.GOLD_NUGGET -> {
          if (e.rawSlot == 38 && balanceLeft != null) {
            e.isCancelled = true;

            balance.first = changeBalance(e, players, balanceLeft.toInt());

          } else if (e.rawSlot == 42 && balanceRight != null) {
            e.isCancelled = true;

            balance.second = changeBalance(e, players, balanceRight.toInt())
          }
        }
        else -> {}
      }

      when (item) {
        " " -> e.isCancelled = true;
        LocaleService.get(Locale.Cancel) -> cancelTrade(players);
        LocaleService.get(Locale.Confirm) -> changeTradeStatus(e, players, e.rawSlot, balance);
        LocaleService.get(Locale.Deny) -> changeTradeStatus(e, players, e.rawSlot, balance);
      }

      if (e.viewers.isEmpty()) return;

      if (e.viewers.last().name == e.view.player.name && sides.first.contains(e.rawSlot)) {
        e.isCancelled = true;

      } else if (e.viewers.first().name == e.view.player.name && sides.second.contains(e.rawSlot)) {
        e.isCancelled = true;

      }
    }
  }

  @EventHandler
  fun onInventoryDrag(e: InventoryDragEvent) {
    e.isCancelled = true;
  }

  @EventHandler
  fun onInventoryClose(e: InventoryCloseEvent) {
    if (e.view.title.startsWith(LocaleService.get(Locale.Trading))) {
      if (e.viewers.size < 2) return;

      val (left, right) = getItems(e.inventory);

      Bukkit.getScheduler().runTaskLater(ConfigService.plugin, Runnable {
        cancelTrade(e.viewers);

      }, 1L);

      val players = trades.firstOrNull() { it.first == e.player || it.second == e.player };

      if (players == null) {
        left.forEach { e.viewers.first().inventory.addItem(it) };
        right.forEach { e.viewers.last().inventory.addItem(it) };

      } else trades.remove(players);
    }
  }

  fun changeTradeStatus(e: InventoryClickEvent, players: List<HumanEntity>, slot: Int, balance: MutablePair<Int, Int>) {
    e.isCancelled = true;

    val status = e.inventory.getItem(slot)?.type == Material.LIME_STAINED_GLASS_PANE;

    val pane = if (status) ItemStack(Material.RED_STAINED_GLASS_PANE, 1) else ItemStack(Material.LIME_STAINED_GLASS_PANE);
    val paneMeta = pane.itemMeta;

    paneMeta?.setDisplayName(if (status) LocaleService.get(Locale.Confirm) else LocaleService.get(Locale.Deny));
    pane.itemMeta = paneMeta;

    if (e.rawSlot == 36 && players.first().name == e.view.player.name) {
      e.inventory.setItem(36, pane);

    } else if (e.rawSlot == 44 && players.last().name == e.view.player.name) {
      e.inventory.setItem(44, pane);

    }

    if (e.inventory.getItem(36)?.type == Material.LIME_STAINED_GLASS_PANE && e.inventory.getItem(44)?.type == Material.LIME_STAINED_GLASS_PANE) {
      confirmTrade(e, players, balance);
    }
  }

  fun getItems(inventory: Inventory): Pair<MutableList<ItemStack>, MutableList<ItemStack>> {
    val playerLeft = mutableListOf<ItemStack>();
    val playerRight = mutableListOf<ItemStack>();

    for (i in sides.first) {
      val item = inventory.getItem(i);

      if (item != null) playerLeft.add(item);
    }

    for (i in sides.second) {
      val item = inventory.getItem(i);

      if (item != null) playerRight.add(item);
    }

    return Pair(playerLeft, playerRight);
  }

  fun confirmTrade(e: InventoryClickEvent, players: List<HumanEntity>, balance: MutablePair<Int, Int>) {
    val (playerLeft, playerRight) = getItems(e.inventory);

    if (playerLeft.isEmpty() && playerRight.isEmpty() && balance.first == 0 && balance.second == 0) {
      cancelTrade(players, LocaleService.get(Locale.EmptyTrade));

      return;
    }

    if (ConfigService.config.getBoolean("economy-support")) {
      val economy = VaultService.economy;

      if (economy.getBalance(players.first() as Player) >= balance.first) {
        val amount = balance.first.toDouble();

        economy.withdrawPlayer(players.first() as Player, amount);
        economy.depositPlayer(players.last() as Player, amount);

      } else {
        cancelTrade(players, LocaleService.get(Locale.InsufficientBalance));

        return;
      }

      if (economy.getBalance(players.last() as Player) >= balance.second) {
        val amount = balance.second.toDouble();

        economy.withdrawPlayer(players.last() as Player, amount);
        economy.depositPlayer(players.first() as Player, amount);

      } else {
        cancelTrade(players, LocaleService.get(Locale.InsufficientBalance));

        return;
      }
    }

    trades.add(Pair(e.viewers.first() as Player, e.viewers.last() as Player));
    playerLeft.forEach { players.last().inventory.addItem(it) }
    playerRight.forEach { players.first().inventory.addItem(it) }

    for (viewer in players.toList()) {
      if (viewer is Player) {
        viewer.playSound(viewer.location, Sound.ENTITY_VILLAGER_TRADE, 1.0f, 1.0f);

        viewer.sendMessage(LocaleService.get(Locale.SuccessfulTrade));

        viewer.closeInventory();
      }
    }
  }

  fun changeBalance(e: InventoryClickEvent, players: List<HumanEntity>, balance: Int): Int {
    if (e.rawSlot == 38 && players.last().name == e.view.player.name || e.rawSlot == 42 && players.first().name == e.view.player.name) return balance;
    if (e.click == ClickType.DOUBLE_CLICK) return balance;

    val meta = e.currentItem?.itemMeta;
    var newBalance = balance;

    if (e.isLeftClick && balance > 0) newBalance = balance - ConfigService.config.getInt("balance-multiplier");
    else if (e.isRightClick) newBalance = balance + ConfigService.config.getInt("balance-multiplier");

    meta?.setDisplayName("${ LocaleService.get(Locale.Money) } ${ ConfigService.config.getString("balance-prefix") } $newBalance");
    e.currentItem?.itemMeta = meta;

    return newBalance;
  }

  fun cancelTrade(viewers: List<HumanEntity>, message: String = LocaleService.get(Locale.TradeCancelled)) {
    for (viewer in viewers.toList()) {
      if (viewer is Player && viewer.openInventory.topInventory.type != InventoryType.PLAYER) {
        viewer.playSound(viewer.location, Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);

        viewer.sendMessage(message);

        viewer.closeInventory();
      };
    }
  }
}