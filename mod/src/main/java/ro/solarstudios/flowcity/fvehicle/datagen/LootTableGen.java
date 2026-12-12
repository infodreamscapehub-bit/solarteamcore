package ro.solarstudios.flowcity.fvehicle.datagen;

import ro.solarstudios.flowcity.fvehicle.init.ModBlocks;
import ro.solarstudios.flowcity.fvehicle.world.storage.loot.functions.CopyFluidTanks;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.data.loot.BlockLootSubProvider;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;
import net.minecraft.world.level.storage.loot.functions.CopyNbtFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.predicates.ConditionUserBuilder;
import net.minecraft.world.level.storage.loot.providers.nbt.ContextNbtProvider;
import net.minecraft.world.level.storage.loot.providers.nbt.NbtProvider;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.NumberProvider;
import net.minecraftforge.registries.ForgeRegistries;

public class LootTableGen
extends BlockLootSubProvider {
    public LootTableGen() {
        super(Set.of(), FeatureFlags.DEFAULT_FLAGS);
    }

    protected void generate() {
        this.add((Block)ModBlocks.FLUID_EXTRACTOR.get(), this::createFluidTankDrop);
        this.add((Block)ModBlocks.FLUID_MIXER.get(), this::createFluidTankDrop);
        this.add((Block)ModBlocks.FUEL_DRUM.get(), this::createFluidTankDrop);
        this.add((Block)ModBlocks.INDUSTRIAL_FUEL_DRUM.get(), this::createFluidTankDrop);
        this.dropSelf((Block)ModBlocks.FLUID_PIPE.get());
        this.dropSelf((Block)ModBlocks.FLUID_PUMP.get());
        this.dropSelf((Block)ModBlocks.GAS_PUMP.get());
        this.dropSelf((Block)ModBlocks.TRAFFIC_CONE.get());
        this.dropSelf((Block)ModBlocks.WORKSTATION.get());
        this.dropSelf((Block)ModBlocks.WORKSTATION.get());
        this.dropSelf((Block)ModBlocks.JACK.get());
        this.dropSelf((Block)ModBlocks.JACK_HEAD.get());
        this.dropSelf((Block)ModBlocks.HONDA_CBR_PAINTING.get());
        this.dropSelf((Block)ModBlocks.DUCATI_PANIGALE_PAINTING.get());
        this.dropSelf((Block)ModBlocks.YAMAHA_R1_PAINTING.get());
        this.dropSelf((Block)ModBlocks.EGK_MOTORSPORT_SIGN.get());
        ModBlocks.HONDA_CBR_STATUES.values().forEach(block -> this.dropSelf((Block)block.get()));
        this.add((Block)ModBlocks.VEHICLE_CRATE.get(), this::createVehicleCrateDrop);
    }

    protected Iterable<Block> getKnownBlocks() {
        return ForgeRegistries.BLOCKS.getValues().stream().filter(block -> ForgeRegistries.BLOCKS.getKey(block) != null && "fvehicle".equals(ForgeRegistries.BLOCKS.getKey(block).getNamespace())).collect(Collectors.toSet());
    }

    protected LootTable.Builder createFluidTankDrop(Block block) {
        return LootTable.lootTable().withPool((LootPool.Builder)this.applyExplosionCondition((ItemLike)block, (ConditionUserBuilder)LootPool.lootPool().setRolls((NumberProvider)ConstantValue.exactly((float)1.0f)).add((LootPoolEntryContainer.Builder)LootItem.lootTableItem((ItemLike)block).apply((LootItemFunction.Builder)CopyFluidTanks.copyFluidTanks()))));
    }

    protected LootTable.Builder createVehicleCrateDrop(Block block) {
        return LootTable.lootTable().withPool((LootPool.Builder)this.applyExplosionCondition((ItemLike)block, (ConditionUserBuilder)LootPool.lootPool().setRolls((NumberProvider)ConstantValue.exactly((float)1.0f)).add((LootPoolEntryContainer.Builder)LootItem.lootTableItem((ItemLike)block).apply((LootItemFunction.Builder)CopyNbtFunction.copyData((NbtProvider)ContextNbtProvider.BLOCK_ENTITY).copy("Vehicle", "BlockEntityTag.Vehicle").copy("Color", "BlockEntityTag.Color").copy("EngineStack", "BlockEntityTag.EngineStack").copy("Creative", "BlockEntityTag.Creative").copy("WheelStack", "BlockEntityTag.WheelStack")))));
    }
}
