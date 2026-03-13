package megawall3.itemcrush;

import megawall3.itemcrush.config.ConfigHandler;
import megawall3.itemcrush.handler.ItemDropHandler;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.Mod.EventHandler;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.registry.TickRegistry;
import cpw.mods.fml.relauncher.Side;
import net.minecraftforge.common.MinecraftForge;

@Mod(modid = ItemCrush.MODID, version = ItemCrush.VERSION, name = ItemCrush.NAME)
public class ItemCrush {
    public static final String MODID = "itemcrush";
    public static final String VERSION = "@VERSION@";
    public static final String NAME = "ItemCrush";
    
    @Mod.Instance(MODID)
    public static ItemCrush instance;
    
    @EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        ConfigHandler.init(event.getSuggestedConfigurationFile());
    }
    
    @EventHandler
    public void init(FMLInitializationEvent event) {
        ItemDropHandler handler = new ItemDropHandler();
        MinecraftForge.EVENT_BUS.register(handler);
        
        if (event.getSide().isClient()) {
            TickRegistry.registerTickHandler(handler, Side.CLIENT);
        }
    }
}