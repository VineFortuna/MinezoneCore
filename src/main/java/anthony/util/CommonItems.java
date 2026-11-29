package anthony.util;

import org.bukkit.DyeColor;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import java.util.function.Supplier;

public enum CommonItems {

    GUI_GO_BACK(() -> ItemHelper.create(Material.ARROW, 1, ChatColorHelper.color("&7Go back"))),

    GUI_NEXT_PAGE(() -> ItemHelper.createSkullHeadPlayer(
            "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvMTliZjMyOTJlMTI2YTEwNWI1NGViYTcxM2FhMWIxNTJkNTQxYTFkODkzODgyOWM1NjM2NGQxNzhlZDIyYmYifX19",
            1, "&7Next Page")),

    GUI_LAST_PAGE(() -> ItemHelper.createSkullHeadPlayer(
            "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvYmQ2OWUwNmU1ZGFkZmQ4NGU1ZjNkMWMyMTA2M2YyNTUzYjJmYTk0NWVlMWQ0ZDcxNTJmZGM1NDI1YmMxMmE5In19fQ==",
            1, "&7Previous Page")),

    GUI_FILLER(() -> ItemHelper.create(Material.STAINED_GLASS_PANE, 1, (short) DyeColor.GRAY.getData(), " "));

    private final Supplier<ItemStack> creator;

    CommonItems(Supplier<ItemStack> creator) {
        this.creator = creator;
    }

    public ItemStack createItem() {
        return creator.get();
    }
}
