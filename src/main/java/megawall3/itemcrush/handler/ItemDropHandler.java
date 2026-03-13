package megawall3.itemcrush.handler;

import megawall3.itemcrush.ItemCrush;
import megawall3.itemcrush.config.ConfigHandler;
import net.minecraftforge.event.ForgeSubscribe;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import cpw.mods.fml.common.ITickHandler;
import cpw.mods.fml.common.TickType;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class ItemDropHandler implements ITickHandler {
    
    // 核心常量定义
    private static final int CRUSH_LIFESPAN = 20;      // 物品销毁周期 (20 ticks = 1s)
    private static final int TRIGGER_AGE = 15;         // 粒子触发年龄 (接近销毁时)
    private static final byte STATUS_FLAG_BIT = (byte) 0x80; // 用于同步的 DataWatcher 位 (Bit 7)
    
    // 客户端：记录已播放过粒子的物品 ID，避免重复播放
    @SideOnly(Side.CLIENT)
    private static final Set<Integer> playedParticles = new HashSet<Integer>();
    
    public ItemDropHandler() {
    }
    
    // 服务端：处理丢出的物品，设置生命周期和标记
    @ForgeSubscribe
    public void onItemToss(ItemTossEvent event) {
        EntityItem entityItem = event.entityItem;
        ItemStack itemStack = entityItem.getEntityItem();
        World world = event.player.worldObj;
        
        if (itemStack != null && ConfigHandler.shouldCrushItem(itemStack.itemID)) {
            if (!world.isRemote) {
                entityItem.lifespan = CRUSH_LIFESPAN;
                entityItem.age = 0; 
                
                // 设置同步标记
                try {
                    byte flags = entityItem.getDataWatcher().getWatchableObjectByte(0);
                    entityItem.getDataWatcher().updateObject(0, (byte)(flags | STATUS_FLAG_BIT));
                } catch (Exception e) {}
            }
        }
    }
    
    // ITickHandler实现
    @Override
    public void tickStart(EnumSet<TickType> type, Object... tickData) {
    }
    
    @Override
    public void tickEnd(EnumSet<TickType> type, Object... tickData) {
        if (type.contains(TickType.CLIENT)) {
            onClientTick();
        }
    }
    
    @Override
    public EnumSet<TickType> ticks() {
        return EnumSet.of(TickType.CLIENT);
    }
    
    @Override
    public String getLabel() {
        return ItemCrush.NAME;
    }
    
    // 客户端Tick：检测可粉碎物品并在0.75秒时播放粒子
    @SideOnly(Side.CLIENT)
    private void onClientTick() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null || mc.thePlayer == null) {
            return;
        }
        
        World world = mc.theWorld;
        List entities = world.loadedEntityList;
        
        for (Object obj : entities) {
            if (!(obj instanceof EntityItem)) {
                continue;
            }
            
            EntityItem entityItem = (EntityItem) obj;
            ItemStack itemStack = entityItem.getEntityItem();
            
            if (itemStack == null || !ConfigHandler.shouldCrushItem(itemStack.itemID)) {
                continue;
            }
            
            // 检查同步标记
            byte flags = 0;
            try {
                flags = entityItem.getDataWatcher().getWatchableObjectByte(0);
            } catch (Exception e) {}
            
            if ((flags & STATUS_FLAG_BIT) != 0) {
                int entityId = entityItem.entityId;
                if (!playedParticles.contains(entityId) && entityItem.age > TRIGGER_AGE) {
                    spawnCrushEffect(entityItem);
                    playedParticles.add(entityId);
                }
            }
        }
        
        // 动态清理机制：仅保留当前世界中还存在的实体 ID，防止 ID 复用导致触发失效
        Set<Integer> currentEntityIds = new HashSet<Integer>();
        for (Object obj : entities) {
            if (obj instanceof net.minecraft.entity.Entity) {
                currentEntityIds.add(((net.minecraft.entity.Entity)obj).entityId);
            }
        }
        playedParticles.retainAll(currentEntityIds);
    }
    
    @SideOnly(Side.CLIENT)
    private void spawnCrushEffect(EntityItem entityItem) {
        World world = entityItem.worldObj;
        double x = entityItem.posX;
        double y = entityItem.posY + 0.2;
        double z = entityItem.posZ;
        
        // 使用世界自带的随机数生成器 (更高效且符合MC标准)
        java.util.Random rand = world.rand;
        
        for (int i = 0; i < 25; i++) {
            double offsetX = (rand.nextDouble() - 0.5) * 0.5;
            double offsetY = rand.nextDouble() * 0.5;
            double offsetZ = (rand.nextDouble() - 0.5) * 0.5;
            
            double velX = (rand.nextDouble() - 0.5) * 0.5;
            double velY = rand.nextDouble() * 0.4;
            double velZ = (rand.nextDouble() - 0.5) * 0.5;
            
            world.spawnParticle("crit", x + offsetX, y + offsetY, z + offsetZ, velX, velY, velZ);
        }
    }
}