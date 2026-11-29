package anthony.SuperCraftBrawl.Game.classes.dataTypes;

import anthony.util.ItemHelper;
import io.vavr.control.Either;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import java.util.List;

public record ClassArmour(
    Either<Material, String> helmet,
    Either<Material, String> chestplate,
    Either<Material, String> leggings,
    Either<Material, String> boots,
    int                      protectionLevel
) {
    public List<ItemStack> createArmour() {
        ItemStack helmet     = createHelmet();
        ItemStack chestplate = createChestplate();
        ItemStack leggings   = createLeggings();
        ItemStack boots      = createBoots();

        return List.of(helmet, chestplate, leggings, boots);
    }

    private ItemStack createHelmetItem(String color) {
        return ItemHelper.createColoredArmour(Material.LEATHER_HELMET, color);
    }

    private ItemStack createHelmet() {
        return helmet().fold(
                ItemHelper::create,
                this::createHelmetItem
        );
    }

    private ItemStack createChestplateItem(String color) {
        return ItemHelper.createColoredArmour(Material.LEATHER_CHESTPLATE, color);
    }

    private ItemStack createChestplate() {
        return chestplate().fold(
                ItemHelper::create,
                this::createChestplateItem
        );
    }

    private ItemStack createLeggingsItem(String color) {
        return ItemHelper.createColoredArmour(Material.LEATHER_LEGGINGS, color);
    }

    private ItemStack createLeggings() {
        return leggings().fold(
                ItemHelper::create,
                this::createLeggingsItem
        );
    }

    private ItemStack createBootsItem(String color) {
        return ItemHelper.createColoredArmour(Material.LEATHER_BOOTS, color);
    }

    private ItemStack createBoots() {
        return boots().fold(
                ItemHelper::create,
                this::createBootsItem
        );
    }
}
