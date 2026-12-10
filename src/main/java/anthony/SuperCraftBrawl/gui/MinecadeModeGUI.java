package anthony.SuperCraftBrawl.gui;

import anthony.SuperCraftBrawl.Core;
import anthony.SuperCraftBrawl.Game.GameType;
import fr.minuskube.inv.SmartInventory;

/** The maps of the SCB OG game (the same maps as Classic, played with the Minecade OG classes). */
public class MinecadeModeGUI extends GenericModeGUI {

    public MinecadeModeGUI(Core main, SmartInventory parent) {
        super(main, parent, GameType.CLASSIC, "SCB OG Maps", 6, 9);
        this.minecadeOG = true;
    }
}
