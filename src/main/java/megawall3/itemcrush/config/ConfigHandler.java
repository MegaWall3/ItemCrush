package megawall3.itemcrush.config;

import net.minecraftforge.common.Configuration;
import java.io.File;
import java.util.HashSet;
import java.util.Set;

public class ConfigHandler {
    public static Configuration config;
    public static boolean playSound = false;
    public static Set<Integer> crushableItems = new HashSet<Integer>();
    
    private static final int[] DEFAULT_ITEMS = {3, 4, 13, 13340}; // 泥土, 圆石, 沙砾, 雄蜂(林业Mod)
    
    public static void init(File configFile) {
        config = new Configuration(configFile);
        config.load();
        
        playSound = config.get(Configuration.CATEGORY_GENERAL, "playSound", false, "Whether to play a sound when an item is crushed. [default: false]").getBoolean(false);
        int[] ids = config.get(Configuration.CATEGORY_GENERAL, "crushableItems", DEFAULT_ITEMS).getIntList();
        
        crushableItems.clear();
        for (int id : (ids != null ? ids : DEFAULT_ITEMS)) {
            crushableItems.add(id);
        }
        
        if (config.hasChanged()) {
            config.save();
        }
    }
    
    public static boolean shouldCrushItem(int itemId) {
        return crushableItems.contains(itemId);
    }
}