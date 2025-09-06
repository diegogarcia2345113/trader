package me.f4dev.trader.gui

import me.f4dev.trader.services.ConfigService
import me.f4dev.trader.services.Locale
import me.f4dev.trader.services.LocaleService
import org.bukkit.Bukkit
import org.bukkit.Material
import org.bukkit.inventory.Inventory
import org.bukkit.inventory.ItemStack

fun createTradeMenu(): Inventory {
  val menu = Bukkit.createInventory(null, 45, LocaleService.get(Locale.Trading));

  for (i in 0..4) createLine(menu, i, i * 9);
  createFunctionsLine(menu, 36);

  return menu;
}

fun createLine(menu: Inventory, iter: Int, initialPosition: Int) {
  val pane = ItemStack(Material.BLACK_STAINED_GLASS_PANE, 1);
  val paneMeta = pane.itemMeta;

  paneMeta?.setDisplayName(" ");
  pane.itemMeta = paneMeta;

  val cancelButton = ItemStack(Material.BARRIER, 1);
  val cancelButtonMeta = cancelButton.itemMeta;

  cancelButtonMeta?.setDisplayName(LocaleService.get(Locale.Cancel));
  cancelButton.itemMeta = cancelButtonMeta;

  if (iter == 2) menu.setItem(initialPosition + 4, cancelButton);
  else menu.setItem(initialPosition + 4, pane);
}

fun createFunctionsLine(menu: Inventory, initialPosition: Int) {
  val confirmPane = ItemStack(Material.RED_STAINED_GLASS_PANE, 1);
  val confirmPaneMeta = confirmPane.itemMeta;

  confirmPaneMeta?.setDisplayName(LocaleService.get(Locale.Confirm));
  confirmPane.itemMeta = confirmPaneMeta;

  val coin = ItemStack(Material.GOLD_NUGGET, 1);
  val coinMeta = coin.itemMeta;
  val multiplier = ConfigService.config.getInt("balance-multiplier");

  coinMeta?.setDisplayName("${ LocaleService.get(Locale.Money) } ${ ConfigService.config.getString("balance-prefix") } 0");
  coinMeta?.lore = listOf(
    "",
    "${ LocaleService.get(Locale.MouseLeft) } -$multiplier",
    "${ LocaleService.get(Locale.MouseRight) } +$multiplier",
  );
  coin.itemMeta = coinMeta;

  val pane = ItemStack(Material.LIGHT_GRAY_STAINED_GLASS_PANE, 1);
  val paneMeta = pane.itemMeta;

  paneMeta?.setDisplayName(" ");
  pane.itemMeta = paneMeta;

  val blackPane = ItemStack(Material.BLACK_STAINED_GLASS_PANE, 1);
  blackPane.itemMeta = paneMeta;

  if (ConfigService.config.getBoolean("balance-support")) {
    menu.setItem(initialPosition + 2, coin);
    menu.setItem(initialPosition + 6, coin);

  } else {
    menu.setItem(initialPosition + 2, pane);
    menu.setItem(initialPosition + 6, pane);
  }

  menu.setItem(initialPosition, confirmPane);
  menu.setItem(initialPosition + 1, pane);
  menu.setItem(initialPosition + 3, pane);
  menu.setItem(initialPosition + 4, blackPane);
  menu.setItem(initialPosition + 5, pane);
  menu.setItem(initialPosition + 7, pane);
  menu.setItem(initialPosition + 8, confirmPane);
}