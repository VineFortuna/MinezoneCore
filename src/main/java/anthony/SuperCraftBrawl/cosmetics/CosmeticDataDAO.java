package anthony.SuperCraftBrawl.cosmetics;

import anthony.SuperCraftBrawl.Core;
import org.bukkit.Bukkit;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;

public class CosmeticDataDAO {

    private static final String TABLE = "scb_player_cosmetics";
    // The "category" column of this table holds the cosmetic TYPE (OUTFIT, GADGET, ...). The column keeps its old
    // name so saved data keeps working; the code calls it a type.

    private final Core main;

    public CosmeticDataDAO(Core main) {
        this.main = main;
    }

    /** Synchronous, indexed PK lookup - called once per join, same pattern as PlayerDataManager's join-time load. */
    public Map<CosmeticType, String> loadEquipped(UUID uuid) {
        Map<CosmeticType, String> result = new EnumMap<>(CosmeticType.class);
        String sql = "SELECT category, cosmetic_id FROM " + TABLE + " WHERE uuid = ?";
        try (PreparedStatement ps = main.getDatabaseManager().getConnection().prepareStatement(sql)) {
            ps.setString(1, uuid.toString());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    try {
                        CosmeticType type = CosmeticType.valueOf(rs.getString("category"));
                        result.put(type, rs.getString("cosmetic_id"));
                    } catch (IllegalArgumentException ignored) {
                        // unknown/renamed type value in the DB - skip defensively
                    }
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return result;
    }

    /** Saves the player's equipped cosmetic to the database asynchronously to avoid blocking the main server thread. */
    public void saveEquipped(UUID uuid, CosmeticType type, String cosmeticId) {
        Bukkit.getScheduler().runTaskAsynchronously(main, () -> {
            String sql = "INSERT INTO " + TABLE + " (uuid, category, cosmetic_id) VALUES (?, ?, ?) " +
                    "ON DUPLICATE KEY UPDATE cosmetic_id = VALUES(cosmetic_id)";
            try (PreparedStatement ps = main.getDatabaseManager().getConnection().prepareStatement(sql)) {
                ps.setString(1, uuid.toString());
                ps.setString(2, type.name());
                ps.setString(3, cosmeticId);
                ps.executeUpdate();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        });
    }

    public void deleteEquipped(UUID uuid, CosmeticType type) {
        Bukkit.getScheduler().runTaskAsynchronously(main, () -> {
            String sql = "DELETE FROM " + TABLE + " WHERE uuid = ? AND category = ?";
            try (PreparedStatement ps = main.getDatabaseManager().getConnection().prepareStatement(sql)) {
                ps.setString(1, uuid.toString());
                ps.setString(2, type.name());
                ps.executeUpdate();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        });
    }
}