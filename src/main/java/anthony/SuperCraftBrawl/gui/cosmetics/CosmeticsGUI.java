package anthony.SuperCraftBrawl.gui.cosmetics;

import anthony.SuperCraftBrawl.Core;
import anthony.SuperCraftBrawl.cosmetics.Cosmetic;
import anthony.SuperCraftBrawl.cosmetics.CosmeticCategory;
import anthony.SuperCraftBrawl.cosmetics.CosmeticManager;
import anthony.SuperCraftBrawl.cosmetics.CosmeticType;
import anthony.SuperCraftBrawl.mysterychest.ChestRarity;
import anthony.util.ItemHelper;
import anthony.util.SoundManager;
import fr.minuskube.inv.ClickableItem;
import fr.minuskube.inv.SmartInventory;
import fr.minuskube.inv.content.InventoryContents;
import fr.minuskube.inv.content.InventoryProvider;
import fr.minuskube.inv.content.Pagination;
import fr.minuskube.inv.content.SlotIterator;
import fr.minuskube.inv.content.SlotPos;
import net.md_5.bungee.api.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/*
 * The Cosmetics menu. One tab per cosmetic TYPE (Gadgets, Outfits, Pets, ...) along the top; under them the cosmetics
 * of that type, 21 to a page, laid out like the maps / class list / item list menus:
 *   - page arrows on the sides of the middle row (only when there is a page to go to),
 *   - Randomizer (bottom left, only on the types that show up in games: double jumps, win and death effects),
 *   - Filter (left click cycles the CATEGORY, right click the RARITY), Sorter, and Go Back along the bottom.
 * Cosmetics the player doesn't own are shown as a gray dye.
 */
public class CosmeticsGUI implements InventoryProvider {

    private static final int ROWS = 6;
    private static final int FIRST_ITEM_ROW = 2; // the cosmetics fill rows 2-4, columns 1-7
    private static final int PAGE_ARROW_ROW = 3; // the page arrows sit on the sides of the middle one
    private static final int ITEMS_PER_PAGE = 21;
    private static final String RANDOMIZER_TEXTURE = "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvZDM0ZTA2M2NhZmI0NjdhNWM4ZGU0M2VjNzg2MTkzOTlmMzY5ZjRhNTI0MzRkYTgwMTdhOTgzY2RkOTI1MTZhMCJ9fX0=";

    /** The tabs, in order. */
    private static final CosmeticType[] TYPES = {
            CosmeticType.GADGET,
            CosmeticType.OUTFIT,
            CosmeticType.TRAIL,
            CosmeticType.PET,
            CosmeticType.TITLE,
            CosmeticType.HOOK_TRAIL,
            CosmeticType.DOUBLE_JUMP,
            CosmeticType.DEATH_EFFECT,
            CosmeticType.WIN_EFFECT
    };

    /** The rarity filter: All, each Crate rarity, then Holiday (not a rarity, but holiday cosmetics are listed last). */
    private enum RarityFilter {
        ALL("All", null),
        COMMON("Common", ChestRarity.COMMON),
        UNCOMMON("Uncommon", ChestRarity.UNCOMMON),
        RARE("Rare", ChestRarity.RARE),
        LEGENDARY("Legendary", ChestRarity.LEGENDARY),
        HOLIDAY("Holiday", null);

        final String name;
        final ChestRarity rarity;

        RarityFilter(String name, ChestRarity rarity) {
            this.name = name;
            this.rarity = rarity;
        }

        boolean matches(Cosmetic cosmetic) {
            if (this == ALL) return true;
            if (this == HOLIDAY) return cosmetic.category == CosmeticCategory.HOLIDAY;
            return cosmetic.getChestRarity() == rarity;
        }
    }

    private enum Sorter {
        OWNED("Owned"), CATEGORY("Category"), RARITY("Rarity"), ALPHABETICAL("Alphabetical");

        final String name;

        Sorter(String name) {
            this.name = name;
        }
    }

    /** What one player has chosen in the menu: which tab, and how the list is filtered and sorted. */
    private static final class View {
        CosmeticType type = TYPES[0];
        CosmeticCategory category = null; // null = all categories
        RarityFilter rarity = RarityFilter.ALL;
        Sorter sorter = Sorter.OWNED;
    }

    public Core main;
    public SmartInventory inv;

    // One entry per player who has this menu open. The menu is created per opening, so this goes away with it.
    private final Map<UUID, View> views = new HashMap<>();

    public CosmeticsGUI(Core main) {
        inv = SmartInventory.builder().id("myInventory").provider(this).size(ROWS, 9)
                .title("" + ChatColor.DARK_GRAY + ChatColor.BOLD + "Cosmetics").build();
        this.main = main;
    }

    public CosmeticsGUI(Core main, SmartInventory parent) {
        inv = SmartInventory.builder().id("myInventory").provider(this).size(ROWS, 9)
                .title("" + ChatColor.DARK_GRAY + ChatColor.BOLD + "Cosmetics").parent(parent).build();
        this.main = main;
    }

    private static int indexOf(CosmeticType type) {
        for (int i = 0; i < TYPES.length; i++) {
            if (TYPES[i] == type) return i;
        }
        return -1;
    }

    /** Where a type's cosmetics show up, shown in the lore of its tab. */
    private static String typeScope(CosmeticType type) {
        switch (type) {
            case DOUBLE_JUMP: return "&7Lobby & Game Cosmetic";
            case DEATH_EFFECT:
            case WIN_EFFECT: return "&7Game Cosmetic";
            default: return "&7Lobby Cosmetic";
        }
    }

    private static ItemStack typeIcon(CosmeticType type) {
        switch (type) {
            case GADGET: return new ItemStack(Material.GOLD_BARDING);
            case OUTFIT: return new ItemStack(Material.LEATHER_CHESTPLATE);
            case TRAIL: return new ItemStack(Material.BLAZE_POWDER);
            case PET: return ItemHelper.createMonsterEgg(EntityType.PIG, 1);
            case TITLE: return new ItemStack(Material.NAME_TAG);
            case HOOK_TRAIL: return new ItemStack(Material.FISHING_ROD);
            case DOUBLE_JUMP: return new ItemStack(Material.FEATHER);
            case DEATH_EFFECT: return new ItemStack(Material.REDSTONE);
            case WIN_EFFECT: return new ItemStack(Material.FIREWORK);
            default: return new ItemStack(Material.STAINED_GLASS_PANE);
        }
    }

    /** Some types fall back to a specific cosmetic rather than nothing when unequipped. */
    private static String defaultCosmeticId(CosmeticType type) {
        switch (type) {
            case WIN_EFFECT: return "default";
            default: return null;
        }
    }

    @Override
    public void init(Player player, InventoryContents contents) {
        View view = views.computeIfAbsent(player.getUniqueId(), id -> new View());
        CosmeticType selected = view.type;
        CosmeticManager manager = main.getCosmeticManager();
        Pagination pagination = contents.pagination();

        List<Cosmetic> shown = getShownCosmetics(player, manager, view);

        ClickableItem[] items = new ClickableItem[shown.size()];
        for (int i = 0; i < shown.size(); i++) {
            Cosmetic cosmetic = shown.get(i);

            // Cosmetics the player can't use yet are a gray dye with the same name and lore
            ItemStack icon = cosmetic.getMenuIcon(player, manager.canUse(player, cosmetic));
            if (cosmetic.id.equals(manager.getEquippedId(player, selected))) {
                icon = CosmeticGuiUtil.withStatusLore(icon, "&aSelected");
            }

            // Stay on the same page after picking one
            Runnable reopen = () -> inv.open(player, pagination.getPage());
            items[i] = selected == CosmeticType.WIN_EFFECT
                    ? CosmeticGuiUtil.selectItem(main, manager, cosmetic, player, icon, reopen)
                    : CosmeticGuiUtil.toggleItem(main, manager, cosmetic, player, icon, reopen);
        }

        pagination.setItems(items);
        pagination.setItemsPerPage(ITEMS_PER_PAGE);

        // Gray glass around everything, like the maps / class list menus; the controls below go on top of it
        contents.fillBorders(ClickableItem.of(ItemHelper.getGlassFiller(), e -> {
        }));

        // Type tabs, with a divider row under them (lime under the selected one)
        int selectedCol = indexOf(selected);
        for (int col = 0; col < 9; col++) {
            short paneData = col == selectedCol ? (short) 5 : (short) 0;
            contents.set(1, col, ClickableItem
                    .of(ItemHelper.setDetails(new ItemStack(Material.STAINED_GLASS_PANE, 1, paneData), " "), e -> {
                    }));
        }

        for (int i = 0; i < TYPES.length; i++) {
            CosmeticType type = TYPES[i];
            boolean isSelected = type == selected;

            ItemStack tabIcon = ItemHelper.setDetails(typeIcon(type), ChatColor.YELLOW + type.pluralLabel,
                    typeScope(type));
            if (isSelected) tabIcon = CosmeticGuiUtil.withStatusLore(tabIcon, "&aCurrently Viewing");

            contents.set(0, i, ClickableItem.of(tabIcon, e -> {
                view.type = type;
                SoundManager.playClickSound(player);
                inv.open(player);
            }));
        }

        // Previous / Next page, only when there is a page to go to
        if (!pagination.isFirst()) {
            contents.set(PAGE_ARROW_ROW, 0, ClickableItem.of(ItemHelper.getPreviousPageItem(), e -> {
                SoundManager.playClickSound(player);
                inv.open(player, pagination.previous().getPage());
            }));
        }
        if (!pagination.isLast()) {
            contents.set(PAGE_ARROW_ROW, 8, ClickableItem.of(ItemHelper.getNextPageItem(), e -> {
                SoundManager.playClickSound(player);
                inv.open(player, pagination.next().getPage());
            }));
        }

        if (shown.isEmpty()) {
            boolean filtered = view.category != null || view.rarity != RarityFilter.ALL;
            contents.set(PAGE_ARROW_ROW, 4, ClickableItem.of(ItemHelper.setDetails(new ItemStack(Material.BARRIER),
                    "&cNo Cosmetics", filtered ? "&7Nothing matches the current filter" : "&7There are none here yet"),
                    e -> {
                    }));
        }

        // Bottom row: Randomizer, Filter, Reset, Sorter, Go Back
        if (CosmeticManager.supportsRandomizer(selected)) {
            contents.set(ROWS - 1, 0, ClickableItem.of(getRandomizerItem(manager, player, selected),
                    e -> handleRandomizerClick(e, player, manager, selected, pagination.getPage())));
        }
        contents.set(ROWS - 1, 3, ClickableItem.of(getFilterItem(view), e -> handleFilterClick(e, player, view)));

        String defaultId = defaultCosmeticId(selected);
        Cosmetic equippedCosmetic = manager.getEquipped(player, selected);
        if (equippedCosmetic == null && defaultId != null && !manager.isRandom(player, selected)) {
            equippedCosmetic = manager.registry().get(selected, defaultId);
        }
        String equippedLabel;
        if (manager.isRandom(player, selected)) {
            equippedLabel = ChatColor.LIGHT_PURPLE + "Random";
        } else if (equippedCosmetic != null) {
            equippedLabel = equippedCosmetic.getIcon(player).getItemMeta().getDisplayName();
        } else {
            equippedLabel = ChatColor.GRAY + "Nothing";
        }

        contents.set(ROWS - 1, 4, ClickableItem.of(
                ItemHelper.setDetails(new ItemStack(Material.BARRIER), ChatColor.RED + "Reset",
                        "", "&7Currently selected:", equippedLabel), e -> {
                    if (defaultId != null) {
                        Cosmetic defaultCosmetic = manager.registry().get(selected, defaultId);
                        if (defaultCosmetic != null) manager.equip(player, defaultCosmetic);
                    } else {
                        manager.unequip(player, selected);
                    }
                    player.sendMessage(main.color("&9&l(!) &rYou reset your " + selected.label));
                    SoundManager.playClickSound(player);
                    inv.open(player, pagination.getPage());
                }));

        contents.set(ROWS - 1, 5, ClickableItem.of(getSorterItem(view), e -> handleSortClick(e, player, view)));

        if (inv.getParent().isPresent()) {
            contents.set(ROWS - 1, 8, ClickableItem.of(ItemHelper.getGoBackItem(), e -> {
                SoundManager.playClickSound(player);
                inv.getParent().get().open(player);
            }));
        }

        SlotIterator iterator = contents.newIterator(SlotIterator.Type.HORIZONTAL, SlotPos.of(FIRST_ITEM_ROW, 1));
        iterator.allowOverride(false);
        pagination.addToIterator(iterator);
    }

    // ===== Items =====

    private ItemStack getRandomizerItem(CosmeticManager manager, Player player, CosmeticType type) {
        boolean on = manager.isRandom(player, type);
        ItemStack item = ItemHelper.setDetails(ItemHelper.createSkullTexture(RANDOMIZER_TEXTURE),
                "&6Randomizer: " + (on ? "&aOn" : "&cOff"),
                "&7Use a random " + type.label.toLowerCase() + " every game,",
                "&7picked from the ones you can use",
                "",
                on ? "&eClick to turn off" : "&eClick to turn on");
        return on ? ItemHelper.setGlowing(item, true) : item;
    }

    private ItemStack getFilterItem(View view) {
        return ItemHelper.setDetails(new ItemStack(Material.HOPPER),
                "&6Filtering: &a" + categoryName(view.category) + "/" + view.rarity.name,
                "&7Filter specific cosmetic categories and rarities",
                "",
                "&7Next: &a" + categoryName(nextCategory(view.category)),
                "&eLeft click to cycle &ncategory",
                "",
                "&7Next: &a" + next(RarityFilter.values(), view.rarity).name,
                "&eRight click to cycle &nrarity");
    }

    private ItemStack getSorterItem(View view) {
        return ItemHelper.setDetails(new ItemStack(Material.HOPPER_MINECART),
                "&6Sorted by: &a" + view.sorter.name,
                "&7Sort the cosmetics",
                "",
                "&7Next: &a" + next(Sorter.values(), view.sorter).name,
                "&eLeft click to cycle");
    }

    // ===== Clicks =====

    private void handleRandomizerClick(InventoryClickEvent e, Player player, CosmeticManager manager, CosmeticType type,
                                       int page) {
        if (!e.isLeftClick() && !e.isRightClick()) return;

        boolean turnOn = !manager.isRandom(player, type);
        if (turnOn && manager.getRandomPool(player, type).isEmpty()) {
            player.sendMessage(main.color("&c&l(!) &rYou don't have any " + type.pluralLabel.toLowerCase()
                    + " to randomize yet!"));
            return;
        }

        manager.setRandom(player, type, turnOn);
        player.sendMessage(main.color(turnOn
                ? "&9&l(!) &rYou will now get a &drandom &e" + type.label + " &revery game"
                : "&9&l(!) &rYou turned off the randomizer for your &e" + type.label));
        SoundManager.playClickSound(player);
        inv.open(player, page);
    }

    private void handleFilterClick(InventoryClickEvent e, Player player, View view) {
        if (e.isLeftClick()) view.category = nextCategory(view.category);
        else if (e.isRightClick()) view.rarity = next(RarityFilter.values(), view.rarity);
        else return;

        SoundManager.playClickSound(player);
        inv.open(player);
    }

    private void handleSortClick(InventoryClickEvent e, Player player, View view) {
        if (!e.isLeftClick()) return;

        view.sorter = next(Sorter.values(), view.sorter);
        SoundManager.playClickSound(player);
        inv.open(player);
    }

    // ===== Filtering & Sorting =====

    private List<Cosmetic> getShownCosmetics(Player player, CosmeticManager manager, View view) {
        List<Cosmetic> shown = new ArrayList<>();
        for (Cosmetic cosmetic : manager.registry().getAll(view.type)) {
            if (view.category != null && cosmetic.category != view.category) continue;
            if (!view.rarity.matches(cosmetic)) continue;
            shown.add(cosmetic);
        }

        // Gadgets and Supplies are one list: nothing here looks at which is which
        final Set<Cosmetic> owned = new HashSet<>();
        for (Cosmetic cosmetic : shown) {
            if (manager.canUse(player, cosmetic)) owned.add(cosmetic);
        }

        Comparator<Cosmetic> byName = new Comparator<Cosmetic>() {
            public int compare(Cosmetic a, Cosmetic b) {
                return plainName(a).compareToIgnoreCase(plainName(b));
            }
        };
        Comparator<Cosmetic> byRarity = Comparator.comparingInt(CosmeticsGUI::rarityRank).thenComparing(byName);

        switch (view.sorter) {
            case OWNED:
                // Owned first, then the best ones first
                shown.sort(Comparator.comparing((Cosmetic c) -> !owned.contains(c)).thenComparing(byRarity));
                break;
            case CATEGORY:
                shown.sort(Comparator.comparingInt(CosmeticsGUI::categoryRank).thenComparing(byRarity));
                break;
            case RARITY:
                shown.sort(byRarity);
                break;
            default:
                shown.sort(byName);
                break;
        }
        return shown;
    }

    private static String plainName(Cosmetic cosmetic) {
        return ChatColor.stripColor(cosmetic.displayName);
    }

    /** Crate cosmetics by rarity (Common first), then Holiday, then everything else. */
    private static int rarityRank(Cosmetic cosmetic) {
        ChestRarity rarity = cosmetic.getChestRarity();
        if (rarity != null) return rarity.ordinal();
        return cosmetic.category == CosmeticCategory.HOLIDAY ? ChestRarity.values().length : ChestRarity.values().length + 1;
    }

    /** Crate, Holiday, Rank, Achievement, then the cosmetics everybody starts with. */
    private static int categoryRank(Cosmetic cosmetic) {
        return cosmetic.category == null ? CosmeticCategory.values().length : cosmetic.category.ordinal();
    }

    /** The next category filter: All, then each category. */
    private static CosmeticCategory nextCategory(CosmeticCategory current) {
        CosmeticCategory[] categories = CosmeticCategory.values();
        if (current == null) return categories[0];
        return current.ordinal() + 1 < categories.length ? categories[current.ordinal() + 1] : null;
    }

    private static String categoryName(CosmeticCategory category) {
        return category == null ? "All" : category.label;
    }

    private static <T> T next(T[] values, T current) {
        return values[(Arrays.asList(values).indexOf(current) + 1) % values.length];
    }

    @Override
    public void update(Player player, InventoryContents contents) {

    }
}
