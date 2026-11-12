package anthony.SuperCraftBrawl.cosmetics;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public class CosmeticRegistry {

    private final Map<CosmeticType, List<Cosmetic>> byType = new EnumMap<>(CosmeticType.class);

    public void register(Cosmetic cosmetic) {
        byType.computeIfAbsent(cosmetic.type, c -> new ArrayList<>()).add(cosmetic);
    }

    public Cosmetic get(CosmeticType type, String id) {
        if (id == null) return null;
        for (Cosmetic cosmetic : getAll(type)) {
            if (cosmetic.id.equals(id)) return cosmetic;
        }
        return null;
    }

    /** Same order they were registered in, so GUI slot order matches registration order. */
    public List<Cosmetic> getAll(CosmeticType type) {
        return byType.getOrDefault(type, Collections.emptyList());
    }

    /** Every registered cosmetic with a recurring visual (getTickPeriod() > 0), across all types. */
    public List<Cosmetic> getTicking() {
        List<Cosmetic> ticking = new ArrayList<>();
        for (List<Cosmetic> cosmetics : byType.values()) {
            for (Cosmetic cosmetic : cosmetics) {
                if (cosmetic.getTickPeriod() > 0) ticking.add(cosmetic);
            }
        }
        return ticking;
    }
}