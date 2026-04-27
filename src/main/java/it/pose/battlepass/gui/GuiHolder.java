package it.pose.battlepass.gui;

import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

public class GuiHolder implements InventoryHolder {

    public enum Kind { PASS, CHALLENGES }

    private final Kind kind;
    private final int page;
    private Inventory inventory;

    public GuiHolder(Kind kind, int page) {
        this.kind = kind;
        this.page = page;
    }

    public Kind kind() { return kind; }
    public int page() { return page; }

    public void setInventory(Inventory inventory) { this.inventory = inventory; }

    @Override
    public Inventory getInventory() {
        if (inventory != null) return inventory;
        return org.bukkit.Bukkit.createInventory(this, InventoryType.CHEST);
    }
}
