package megawall3.itemcrush.handler;

import megawall3.itemcrush.ItemCrush;
import megawall3.itemcrush.config.ConfigHandler;
import net.minecraftforge.event.ForgeSubscribe;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Icon;
import net.minecraft.world.World;
import net.minecraft.client.particle.EntityFX;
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
    
    public ItemDropHandler() {}
    
    @ForgeSubscribe
    public void onItemToss(ItemTossEvent event) {
        EntityItem entityItem = event.entityItem;
        ItemStack itemStack = entityItem.getEntityItem();
        World world = event.player.worldObj;
        
        if (itemStack != null && ConfigHandler.shouldCrushItem(itemStack.itemID)) {
            if (!world.isRemote) {
                entityItem.lifespan = CRUSH_LIFESPAN;
                entityItem.age = 0; 
                
                // 同步标记到客户端
                try {
                    byte flags = entityItem.getDataWatcher().getWatchableObjectByte(0);
                    entityItem.getDataWatcher().updateObject(0, (byte)(flags | STATUS_FLAG_BIT));
                } catch (Exception e) {}
            }
        }
    }
    
    @Override
    public void tickStart(EnumSet<TickType> type, Object... tickData) {}
    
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
    
    @SideOnly(Side.CLIENT)
    private void onClientTick() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null || mc.thePlayer == null) return;
        
        World world = mc.theWorld;
        List entities = world.loadedEntityList;
        
        Set<Integer> currentEntityIds = new HashSet<Integer>();
        
        for (Object obj : entities) {
            if (!(obj instanceof EntityItem)) continue;
            
            EntityItem entityItem = (EntityItem) obj;
            currentEntityIds.add(entityItem.entityId);
            
            ItemStack itemStack = entityItem.getEntityItem();
            if (itemStack == null || !ConfigHandler.shouldCrushItem(itemStack.itemID)) continue;
            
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
        
        playedParticles.retainAll(currentEntityIds);
    }
    
    @SideOnly(Side.CLIENT)
    private void spawnCrushEffect(EntityItem entityItem) {
        Minecraft mc = Minecraft.getMinecraft();
        World world = entityItem.worldObj;
        ItemStack stack = entityItem.getEntityItem();
        if (stack == null) return;
        
        double x = entityItem.posX;
        double y = entityItem.posY + 0.3;
        double z = entityItem.posZ;
        java.util.Random rand = world.rand;
        
        Icon icon = stack.getItem().getIconIndex(stack);
        
        // 中心向四面八方爆发
        for (int i = 0; i < 20; i++) {
            double speed = 0.1D + rand.nextDouble() * 0.2D;
            double yaw = rand.nextDouble() * Math.PI * 2.0D;
            double pitch = (rand.nextDouble() - 0.5D) * Math.PI;
            
            double mx = speed * Math.cos(pitch) * Math.cos(yaw);
            double my = speed * Math.sin(pitch) + 0.15D;
            double mz = speed * Math.cos(pitch) * Math.sin(yaw);
            
            EntityCrushFX fx = new EntityCrushFX(world, x, y, z, mx, my, mz, icon);
            mc.effectRenderer.addEffect(fx);
        }
        
        if (ConfigHandler.playSound) {
        world.playSound(x, y, z, "random.break", 0.5F, 1.2F + rand.nextFloat() * 0.2F, false);
        }
    }

    @SideOnly(Side.CLIENT)
    public static class EntityCrushFX extends EntityFX {
        public EntityCrushFX(World world, double x, double y, double z, double mx, double my, double mz, Icon icon) {
            super(world, x, y, z, mx, my, mz);
            this.particleIcon = icon; 
            this.particleScale = 0.6F + rand.nextFloat() * 0.4F;
            this.particleMaxAge = 10 + rand.nextInt(10);
            this.noClip = false;
            this.motionX = mx;
            this.motionY = my;
            this.motionZ = mz;
        }

        @Override
        public void onUpdate() {
            this.prevPosX = this.posX;
            this.prevPosY = this.posY;
            this.prevPosZ = this.posZ;
            if (this.particleAge++ >= this.particleMaxAge) this.setDead();

            this.motionY -= 0.04D;
            this.moveEntity(this.motionX, this.motionY, this.motionZ);
            
            this.motionX *= 0.95D;
            this.motionY *= 0.95D;
            this.motionZ *= 0.95D;
            if (this.onGround) { this.motionX *= 0.7D; this.motionZ *= 0.7D; }
        }

        @Override
        public int getFXLayer() {
            return 1; // 强制 Item 层
        }
    }
}