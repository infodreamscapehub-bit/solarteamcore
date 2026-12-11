package ro.solarstudios.flowcity.egk.utility.items.armor.ghiozdan;

import java.util.function.Consumer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BundleItem;
import net.minecraft.world.item.DyeableLeatherItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EnderChestBlock;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.registries.ForgeRegistries;
import ro.solarstudios.flowcity.egk.core.init.ModSounds;
import ro.solarstudios.flowcity.egk.utility.items.armor.ghiozdan.GhiozdanArmorRenderer;
import ro.solarstudios.flowcity.egk.utility.items.armor.ghiozdan.GhiozdanItemRenderer;
import ro.solarstudios.flowcity.egk.utility.items.armor.ghiozdan.GhiozdanMenu;
import ro.solarstudios.flowcity.egk.utility.items.armor.ghiozdan.GhiozdanTier;
import org.jetbrains.annotations.NotNull;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

public class GhiozdanItem
extends Item
implements GeoItem,
DyeableLeatherItem {
    private static final ResourceLocation DEFAULT_TEXTURE = new ResourceLocation("egk", "textures/armor/ghiozdan.png");
    private static final RawAnimation ANIM_OPEN = RawAnimation.begin().thenPlayAndHold("animation");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache((GeoAnimatable)this);
    private final GhiozdanTier tier;
    private final ResourceLocation textureLocation;
    private final boolean dyeable;

    public GhiozdanItem(Item.Properties properties, GhiozdanTier tier, ResourceLocation textureLocation, boolean dyeable) {
        super(properties);
        this.tier = tier;
        this.textureLocation = textureLocation != null ? textureLocation : DEFAULT_TEXTURE;
        this.dyeable = dyeable;
    }

    public GhiozdanItem(Item.Properties properties, GhiozdanTier tier, ResourceLocation textureLocation) {
        this(properties, tier, textureLocation, true);
    }

    public GhiozdanItem(Item.Properties properties, GhiozdanTier tier) {
        this(properties, tier, DEFAULT_TEXTURE, true);
    }

    public GhiozdanItem(Item.Properties properties) {
        this(properties, GhiozdanTier.LARGE, DEFAULT_TEXTURE, true);
    }

    public GhiozdanItem(ArmorMaterial material, Item.Properties properties) {
        this(properties, GhiozdanTier.LARGE, DEFAULT_TEXTURE, true);
    }

    public GhiozdanTier getTier() {
        return this.tier != null ? this.tier : GhiozdanTier.LARGE;
    }

    public ResourceLocation getTextureLocation() {
        return this.textureLocation != null ? this.textureLocation : DEFAULT_TEXTURE;
    }

    public boolean isDyeable() {
        return this.dyeable;
    }

    public boolean hasCustomColor(ItemStack stack) {
        if (!this.dyeable) {
            return false;
        }
        CompoundTag compoundtag = stack.getTagElement("display");
        return compoundtag != null && compoundtag.contains("color", 99);
    }

    public int getColor(ItemStack stack) {
        if (!this.dyeable) {
            return 0xFFFFFF;
        }
        CompoundTag compoundtag = stack.getTagElement("display");
        return compoundtag != null && compoundtag.contains("color", 99) ? compoundtag.getInt("color") & 0xFFFFFF : 0xFFFFFF;
    }

    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean isSelected) {
        super.inventoryTick(stack, level, entity, slot, isSelected);
        if (!level.isClientSide && entity instanceof Player) {
            int oldestSlot;
            CompoundTag tag;
            Player player = (Player)entity;
            if (stack.getCount() > 1) {
                ItemStack extra = stack.split(stack.getCount() - 1);
                player.drop(extra, false, true);
            }
            if (!(tag = stack.getOrCreateTag()).contains("invAcquired", 4)) {
                tag.putLong("invAcquired", System.currentTimeMillis());
            }
            if ((oldestSlot = GhiozdanItem.getOldestBackpackSlot(player)) != -1 && oldestSlot != slot) {
                ItemStack dropStack = stack.copy();
                stack.setCount(0);
                player.getInventory().setItem(slot, ItemStack.EMPTY);
                player.drop(dropStack, false, true);
            }
        }
    }

    public static boolean isGhiozdan(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof GhiozdanItem;
    }

    public static boolean hasAnyBackpack(Player player) {
        if (player == null || player.getInventory() == null) {
            return false;
        }
        int i = 0;
        while (i < player.getInventory().getContainerSize()) {
            ItemStack s = player.getInventory().getItem(i);
            if (!s.isEmpty() && GhiozdanItem.isGhiozdan(s)) {
                return true;
            }
            ++i;
        }
        return false;
    }

    public static int getOldestBackpackSlot(Player player) {
        if (player == null || player.getInventory() == null) {
            return -1;
        }
        int oldestSlot = -1;
        long oldestTime = Long.MAX_VALUE;
        int i = 0;
        while (i < player.getInventory().getContainerSize()) {
            ItemStack s = player.getInventory().getItem(i);
            if (!s.isEmpty() && GhiozdanItem.isGhiozdan(s)) {
                long time = Long.MAX_VALUE;
                if (s.hasTag() && s.getTag().contains("invAcquired", 4)) {
                    time = s.getTag().getLong("invAcquired");
                }
                if (time < oldestTime) {
                    oldestTime = time;
                    oldestSlot = i;
                }
            }
            ++i;
        }
        return oldestSlot;
    }

    public static int getFirstBackpackSlot(Player player) {
        return GhiozdanItem.getOldestBackpackSlot(player);
    }

    public static ItemStack getFirstBackpack(Player player) {
        int slot = GhiozdanItem.getFirstBackpackSlot(player);
        if (slot != -1) {
            return player.getInventory().getItem(slot);
        }
        return ItemStack.EMPTY;
    }

    public static void playPlayerSound(ServerPlayer serverPlayer, SoundEvent sound) {
        if (sound != null && serverPlayer.level() != null) {
            serverPlayer.level().playSound(null, serverPlayer.getX(), serverPlayer.getY(), serverPlayer.getZ(), sound, SoundSource.PLAYERS, 1.0f, 1.0f);
        }
    }

    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND || stack.getCount() != 1) {
            return InteractionResultHolder.pass(stack);
        }
        if (!level.isClientSide && player instanceof ServerPlayer) {
            ServerPlayer serverPlayer = (ServerPlayer)player;
            long animId = GeoItem.getOrAssignId((ItemStack)stack, (ServerLevel)((ServerLevel)level));
            this.triggerAnim((Entity)serverPlayer, animId, "controller", "animation");
            GhiozdanItem.playPlayerSound(serverPlayer, (SoundEvent)ModSounds.GHIOZDAN_OPEN.get());
            GhiozdanItem.openBackpack(serverPlayer, stack);
        }
        return InteractionResultHolder.sidedSuccess(stack, (boolean)level.isClientSide());
    }

    public static boolean isBackpack(ItemStack stack) {
        String path;
        BlockItem blockItem;
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        if (stack.getItem() instanceof GhiozdanItem) {
            return true;
        }
        if (stack.getItem() instanceof BundleItem) {
            return true;
        }
        Item item = stack.getItem();
        if (item instanceof BlockItem && ((blockItem = (BlockItem)item).getBlock() instanceof ShulkerBoxBlock || blockItem.getBlock() instanceof EnderChestBlock)) {
            return true;
        }
        if (stack.getCapability(ForgeCapabilities.ITEM_HANDLER).isPresent()) {
            return true;
        }
        ResourceLocation loc = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (loc != null && ((path = loc.toString().toLowerCase()).endsWith("backpack") || path.endsWith("ghiozdan") || path.endsWith("shulker_box") || path.endsWith("_bag") || path.endsWith("_sack") || path.endsWith("_pouch") || path.endsWith("_wallet") || path.endsWith("bundle") || path.endsWith("ender_chest"))) {
            return true;
        }
        CompoundTag tag = stack.getTag();
        return tag != null && (tag.contains("Inventory", 9) || tag.contains("Items", 9) || tag.contains("BlockEntityTag", 10) || tag.contains("Storage", 10));
    }

    public static void openBackpack(ServerPlayer player, ItemStack backpackStack) {
        Item item;
        if (backpackStack != null && !backpackStack.isEmpty() && backpackStack.getCount() == 1 && (item = backpackStack.getItem()) instanceof GhiozdanItem) {
            GhiozdanItem ghiozdanItem = (GhiozdanItem)item;
            backpackStack.getOrCreateTag().putBoolean("isOpen", true);
            GhiozdanTier tier = ghiozdanItem.getTier();
            SimpleContainer container = new SimpleContainer(tier.totalContainerSlots){

                public boolean canPlaceItem(int slot, ItemStack stack) {
                    if (GhiozdanItem.isBackpack(stack)) {
                        return false;
                    }
                    return super.canPlaceItem(slot, stack);
                }
            };
            GhiozdanItem.loadContainerFromNBT(backpackStack, (Container)container);
            int selectedSlot = player.getInventory().selected;
            NetworkHooks.openScreen((ServerPlayer)player, (MenuProvider)new SimpleMenuProvider((windowId, playerInv, p) -> new GhiozdanMenu(windowId, playerInv, (Container)container, backpackStack, tier), (Component)Component.translatable((String)"item.egk.ghiozdan")), buf -> {
                buf.writeVarInt(tier.ordinal());
                buf.writeVarInt(selectedSlot);
            });
            return;
        }
    }

    public static void loadContainerFromNBT(ItemStack stack, Container container) {
        if (stack == null || stack.isEmpty()) {
            return;
        }
        CompoundTag tag = stack.getTag();
        if (tag != null && tag.contains("Inventory", 9)) {
            ListTag list = tag.getList("Inventory", 10);
            for (int i = 0; i < list.size(); ++i) {
                CompoundTag itemTag = list.getCompound(i);
                int slot = itemTag.getByte("Slot") & 0xFF;
                if (slot >= container.getContainerSize()) continue;
                container.setItem(slot, ItemStack.of((CompoundTag)itemTag));
            }
        }
    }

    public static void saveContainerToNBT(ItemStack stack, Container container) {
        if (stack == null || stack.isEmpty()) {
            return;
        }
        ListTag list = new ListTag();
        int i = 0;
        while (true) {
            if (i >= container.getContainerSize()) {
                stack.getOrCreateTag().put("Inventory", (Tag)list);
                return;
            }
            ItemStack slotStack = container.getItem(i);
            if (!slotStack.isEmpty()) {
                CompoundTag itemTag = new CompoundTag();
                itemTag.putByte("Slot", (byte)i);
                slotStack.save(itemTag);
                list.add(itemTag);
            }
            ++i;
        }
    }

    private PlayState predicate(AnimationState<GhiozdanItem> animationState) {
        ItemStack stack = (ItemStack)animationState.getData(DataTickets.ITEMSTACK);
        if (stack != null && stack.hasTag() && stack.getTag().getBoolean("isOpen")) {
            animationState.getController().setAnimation(ANIM_OPEN);
            return PlayState.CONTINUE;
        }
        animationState.getController().stop();
        animationState.getController().forceAnimationReset();
        return PlayState.STOP;
    }

    public void registerControllers(AnimatableManager.ControllerRegistrar controllerRegistrar) {
        controllerRegistrar.add(new AnimationController[]{new AnimationController((GeoAnimatable)this, "controller", 0, this::predicate).triggerableAnim("animation", ANIM_OPEN)});
    }

    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions(){
            private GhiozdanArmorRenderer armorRenderer;
            private BlockEntityWithoutLevelRenderer itemRenderer;

            @NotNull
            public HumanoidModel<?> getHumanoidArmorModel(LivingEntity livingEntity, ItemStack itemStack, EquipmentSlot equipmentSlot, HumanoidModel<?> original) {
                if (this.armorRenderer == null) {
                    this.armorRenderer = new GhiozdanArmorRenderer();
                }
                this.armorRenderer.prepForRender((Entity)livingEntity, itemStack, equipmentSlot, original);
                return this.armorRenderer;
            }

            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (this.itemRenderer == null) {
                    this.itemRenderer = new GhiozdanItemRenderer();
                }
                return this.itemRenderer;
            }
        });
    }

    public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
        return this.getTextureLocation().toString();
    }

    @Mod.EventBusSubscriber(modid="flowcitycore")
    public static class Events {
        @SubscribeEvent
        public static void onItemPickup(EntityItemPickupEvent event) {
            Player player = event.getEntity();
            if (player == null || player.level().isClientSide()) {
                return;
            }
            ItemStack stackOnGround = event.getItem().getItem();
            if (GhiozdanItem.isGhiozdan(stackOnGround) && GhiozdanItem.hasAnyBackpack(player)) {
                event.setCanceled(true);
            }
        }
    }
}
