package ro.solarstudios.flowcity.egk.ecase.core.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Iterator;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import ro.solarstudios.flowcity.egk.ecase.core.Crate;
import ro.solarstudios.flowcity.egk.ecase.core.CrateManager;
import ro.solarstudios.flowcity.egk.ecase.core.CrateReward;
import ro.solarstudios.flowcity.egk.ecase.core.SavedItem;
import ro.solarstudios.flowcity.egk.ecase.core.block.ModBlocks;
import ro.solarstudios.flowcity.egk.ecase.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.ecase.core.network.packet.PacketOpenCrateAdminGui;
import ro.solarstudios.flowcity.egk.ecase.core.network.packet.PacketOpenCratesGui;

@Mod.EventBusSubscriber(modid="flowcitycore")
public class ECaseCommand {
    private static final SuggestionProvider<CommandSourceStack> SUGGEST_CRATE_IDS = (context, builder) -> SharedSuggestionProvider.suggest(CrateManager.getCrates().stream().map(Crate::getId).toList(), (SuggestionsBuilder)builder);

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher dispatcher = event.getDispatcher();
        dispatcher.register((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal((String)"flowcitycore").then(Commands.literal((String)"open").then(Commands.argument((String)"crateId", (ArgumentType)StringArgumentType.word()).suggests(SUGGEST_CRATE_IDS).executes(context -> {
            ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayerOrException();
            String crateId = StringArgumentType.getString((CommandContext)context, (String)"crateId");
            Crate crate = CrateManager.getCrate(crateId);
            if (crate == null) {
                ((CommandSourceStack)context.getSource()).sendFailure((Component)Component.literal((String)("\u00a7cCutia '" + crateId + "' nu exista!")));
                return 0;
            }
            if (!crate.isEnabled() && !player.hasPermissions(2)) {
                ((CommandSourceStack)context.getSource()).sendFailure((Component)Component.literal((String)"\u00a7cAceasta cutie este dezactivata temporar!"));
                return 0;
            }
            ModNetwork.sendToPlayer(new PacketOpenCratesGui(CrateManager.getVisibleCratesFor(player), crateId, player.hasPermissions(2)), player);
            return 1;
        })))).then(((LiteralArgumentBuilder)Commands.literal((String)"admin").requires(source -> source.hasPermission(2))).executes(context -> {
            ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayerOrException();
            ModNetwork.sendToPlayer(new PacketOpenCrateAdminGui(new ArrayList<Crate>(CrateManager.getCrates()), new ArrayList<SavedItem>(CrateManager.getSavedItems())), player);
            return 1;
        }))).then(((LiteralArgumentBuilder)Commands.literal((String)"create").requires(source -> source.hasPermission(2))).then(Commands.argument((String)"id", (ArgumentType)StringArgumentType.word()).then(Commands.argument((String)"name", (ArgumentType)StringArgumentType.string()).then(Commands.argument((String)"keyItem", (ArgumentType)StringArgumentType.string()).suggests((context, builder) -> SharedSuggestionProvider.suggestResource((Iterable)ForgeRegistries.ITEMS.getKeys(), (SuggestionsBuilder)builder)).executes(context -> {
            String id = StringArgumentType.getString((CommandContext)context, (String)"id");
            String name = StringArgumentType.getString((CommandContext)context, (String)"name");
            String key = StringArgumentType.getString((CommandContext)context, (String)"keyItem");
            Crate crate = new Crate(id, name, key, "FLAME");
            CrateManager.registerCrate(crate);
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("\u00a7aCrate-ul '" + name + "' (" + id + ") a fost creat! Foloseste '/ecase addreward' pentru a adauga iteme.")), true);
            return 1;
        })))))).then(((LiteralArgumentBuilder)Commands.literal((String)"addreward").requires(source -> source.hasPermission(2))).then(Commands.argument((String)"crateId", (ArgumentType)StringArgumentType.word()).suggests(SUGGEST_CRATE_IDS).then(Commands.argument((String)"weight", (ArgumentType)DoubleArgumentType.doubleArg((double)0.01)).then(Commands.argument((String)"rarity", (ArgumentType)StringArgumentType.string()).suggests((context, builder) -> SharedSuggestionProvider.suggest(Arrays.asList("COMMON", "UNCOMMON", "RARE", "EPIC", "LEGENDARY"), (SuggestionsBuilder)builder)).executes(context -> {
            ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayerOrException();
            String crateId = StringArgumentType.getString((CommandContext)context, (String)"crateId");
            double weight = DoubleArgumentType.getDouble((CommandContext)context, (String)"weight");
            String rarity = StringArgumentType.getString((CommandContext)context, (String)"rarity").toUpperCase();
            Crate crate = CrateManager.getCrate(crateId);
            if (crate == null) {
                ((CommandSourceStack)context.getSource()).sendFailure((Component)Component.literal((String)"\u00a7cCutia nu exista!"));
                return 0;
            }
            ItemStack handStack = player.getMainHandItem();
            if (handStack.isEmpty()) {
                ((CommandSourceStack)context.getSource()).sendFailure((Component)Component.literal((String)"\u00a7cTrebuie sa tii un item in mana!"));
                return 0;
            }
            int nextId = crate.getRewards().size() + 1;
            CrateReward reward = new CrateReward(nextId, handStack.copy(), weight, rarity);
            crate.addReward(reward);
            CrateManager.registerCrate(crate);
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("\u00a7aAdaugat " + handStack.getHoverName().getString() + " la crate-ul " + crateId + "!")), true);
            return 1;
        })))))).then(((LiteralArgumentBuilder)Commands.literal((String)"getblock").requires(source -> source.hasPermission(2))).then(Commands.argument((String)"crateId", (ArgumentType)StringArgumentType.word()).suggests(SUGGEST_CRATE_IDS).executes(context -> {
            ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayerOrException();
            String crateId = StringArgumentType.getString((CommandContext)context, (String)"crateId");
            Crate crate = CrateManager.getCrate(crateId);
            if (crate == null) {
                ((CommandSourceStack)context.getSource()).sendFailure((Component)Component.literal((String)("\u00a7cCutia '" + crateId + "' nu exista!")));
                return 0;
            }
            ItemStack blockStack = new ItemStack((ItemLike)ModBlocks.CRATE_BLOCK_ITEM.get());
            CompoundTag blockEntityTag = new CompoundTag();
            blockEntityTag.putString("CrateId", crateId);
            CompoundTag itemNbt = new CompoundTag();
            itemNbt.put("BlockEntityTag", (Tag)blockEntityTag);
            CompoundTag displayTag = new CompoundTag();
            displayTag.putString("Name", Component.Serializer.toJson((Component)Component.literal((String)("\u00a7bCrate: " + crate.getDisplayName()))));
            itemNbt.put("display", (Tag)displayTag);
            blockStack.setTag(itemNbt);
            if (!player.getInventory().add(blockStack)) {
                player.drop(blockStack, false);
            }
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("\u00a7aAi primit blocul pentru crate-ul '" + crate.getDisplayName() + "'! Plaseaza-l in lume.")), true);
            return 1;
        })))).then(Commands.literal((String)"list").executes(context -> {
            Collection<Crate> crates = CrateManager.getCrates();
            if (crates.isEmpty()) {
                ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)"\u00a7cNu exista nicio cutie inregistrata."), false);
                return 1;
            }
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("\u00a76=== Liste Crate-uri (" + crates.size() + ") ===")), false);
            Iterator<Crate> iterator = crates.iterator();
            while (iterator.hasNext()) {
                Crate crate = iterator.next();
                ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("\u00a7eID: \u00a7f" + crate.getId() + " \u00a77| \u00a7eNume: \u00a7f" + crate.getDisplayName() + " \u00a77| \u00a7eCheie: \u00a77" + crate.getKeyItem())), false);
            }
            return 1;
        }))).then(((LiteralArgumentBuilder)Commands.literal((String)"delete").requires(source -> source.hasPermission(2))).then(Commands.argument((String)"crateId", (ArgumentType)StringArgumentType.word()).suggests(SUGGEST_CRATE_IDS).executes(context -> {
            String crateId = StringArgumentType.getString((CommandContext)context, (String)"crateId");
            Crate crate = CrateManager.getCrate(crateId);
            if (crate == null) {
                ((CommandSourceStack)context.getSource()).sendFailure((Component)Component.literal((String)("\u00a7cCutia '" + crateId + "' nu exista!")));
                return 0;
            }
            CrateManager.removeCrate(crateId);
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("\u00a7aCutia '" + crateId + "' a fost stearsa cu succes!")), true);
            return 1;
        }))));
    }
}
