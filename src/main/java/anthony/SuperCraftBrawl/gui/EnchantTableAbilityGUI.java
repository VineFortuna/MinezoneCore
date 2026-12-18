package anthony.SuperCraftBrawl.gui;

import anthony.SuperCraftBrawl.Core;
import anthony.SuperCraftBrawl.Game.classes.all.EnchantTableClass;
import anthony.util.ChatColorHelper;
import anthony.util.ItemHelper;
import anthony.util.SoundManager;
import fr.minuskube.inv.ClickableItem;
import fr.minuskube.inv.SmartInventory;
import fr.minuskube.inv.content.InventoryContents;
import fr.minuskube.inv.content.InventoryProvider;
import org.bukkit.Sound;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;
import java.util.stream.Stream;

public class EnchantTableAbilityGUI implements InventoryProvider {

    public Core main;
    public SmartInventory inv;
    public int totalRows = 1;
    public int totalColumns = 9;
    private final EnchantTableClass enchantTableClass;

    public EnchantTableAbilityGUI(Core main, EnchantTableClass enchantTableClass) {
        this.main = main;
        this.enchantTableClass = enchantTableClass;

        buildInventory();
    }

    private void buildInventory() {
        inv = SmartInventory.builder()
                .id("myInventory")
                .provider(this).size(totalRows, totalColumns)
                .title(ChatColorHelper.color("&8&lEnchantments - &d&l" + enchantTableClass.getTotalLevels() + "&8&l levels"))
                .build()
        ;
    }

    @Override
    public void init(Player player, InventoryContents contents) {
        int index = 0;

        // Iterating over enchantments to place them into the gui
        for (EnchantTableClass.Enchantment enchantment : EnchantTableClass.Enchantment.values()) {
            if (index >= totalRows * totalColumns) break;

            // Calculate row and column based on index
            int row = index / totalColumns;
            int column = index % totalColumns;

            // Set the item in the GUI
            ItemStack item = enchantment.getItem().clone();
            if (hasEnchantment(enchantment)) ItemHelper.setGlowing(item, true);

            contents.set(row, column, ClickableItem.of(
                    item,
                    event -> {
                        if (event.isLeftClick() || event.isRightClick()) {
                            handleEnchant(player, enchantment);
                        }
                    }
            ));
            index++;
        }
    }

    @Override
    public void update(Player player, InventoryContents inventoryContents) {}

    private void handleEnchant(Player player, EnchantTableClass.Enchantment enchantment) {
        boolean hasEnoughLevels = enchantTableClass.getTotalLevels() >= enchantment.getCost();
        boolean hasEnchant = hasEnchantment(enchantment);
        boolean canEnchant = hasEnoughLevels && !hasEnchant;

        if (!canEnchant) {
            onUnsuccessfulEnchant(player);
            return;
        }

        onSuccessfulEnchant(player, enchantment);
    }

    private void onUnsuccessfulEnchant(Player player) {
        player.playSound(player.getLocation(), Sound.ITEM_BREAK, 1, 1);
    }

    private void onSuccessfulEnchant(Player player, EnchantTableClass.Enchantment enchantment) {
        subtractLevels(enchantment);
        updateWeapon(player, enchantment);
        updateInvTitle(player);
        SoundManager.playSoundToAll(player, Sound.ZOMBIE_REMEDY, 1, 2);
    }

    private void updateWeapon(Player player, EnchantTableClass.Enchantment enchantment) {
        ItemStack weapon = enchantTableClass.getAttackWeapon();
        ItemMeta itemMeta = weapon.getItemMeta();
        List<String> lore = itemMeta.getLore();
        if (lore == null) lore = new ArrayList<>();
        lore.add(ChatColorHelper.color("&7" + enchantment.getDisplayName()));
        itemMeta.setLore(lore);
        weapon.setItemMeta(itemMeta);
        if (enchantment == EnchantTableClass.Enchantment.SHARPNESS_2) {
            weapon.addEnchantment(Enchantment.DAMAGE_ALL, 2);
        } else if (enchantment == EnchantTableClass.Enchantment.BOOMERANG) {
            ItemHelper.addRightClickMessage(weapon);
        }
        ItemHelper.setGlowing(weapon, true);
        enchantTableClass.applyCustomWeaponDamage();
        player.getInventory().setItem(0, weapon);
    }

    private void subtractLevels(EnchantTableClass.Enchantment enchantment) {
        enchantTableClass.subtractExp(enchantment.getCost() * EnchantTableClass.PER_LEVEL_EXP);
    }

    private boolean hasEnchantment(EnchantTableClass.Enchantment enchantment) {
        ItemMeta itemMeta = enchantTableClass.getAttackWeapon().getItemMeta();
        if (!itemMeta.hasLore()) return false;
        List<String> lore = itemMeta.getLore();
        String searchString = enchantment.getDisplayName();
        return lore.stream()
                .anyMatch(line -> line.contains(searchString));
    }

    public void updateInvTitle(Player player) {
        buildInventory();
        inv.open(player);
    }
}
