package ro.solarstudios.flowcity.egk.jobs.core.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import ro.solarstudios.flowcity.maps.util.PermissionHelper;
import ro.solarstudios.flowcity.egk.core.util.PlaytimeBridge;
import ro.solarstudios.flowcity.egk.jobs.EJobs;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;
import ro.solarstudios.flowcity.egk.jobs.core.logic.JobConfigManager;
import ro.solarstudios.flowcity.egk.jobs.core.model.Job;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.network.packet.PacketOpenJobsScreen;

@Mod.EventBusSubscriber(modid="flowcitycore")
public class JobsCommand {
    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher dispatcher = event.getDispatcher();
        dispatcher.register((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal((String)"jobs").then(Commands.literal((String)"open").then(((RequiredArgumentBuilder)Commands.argument((String)"player", (ArgumentType)EntityArgument.player()).requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).executes(context -> {
            ServerPlayer player = EntityArgument.getPlayer((CommandContext)context, (String)"player");
            JobsCommand.openJobsScreenForPlayerEx(player, false);
            return 1;
        })))).then(Commands.literal((String)"admin").then(((RequiredArgumentBuilder)Commands.argument((String)"player", (ArgumentType)EntityArgument.player()).requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).executes(context -> {
            ServerPlayer player = EntityArgument.getPlayer((CommandContext)context, (String)"player");
            JobsCommand.openJobsScreenForPlayerEx(player, true);
            return 1;
        })))).then(((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal((String)"gps").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).then(Commands.literal((String)"set").then(Commands.argument((String)"job", (ArgumentType)StringArgumentType.word()).suggests((context, builder) -> {
            List<String> jobIds = JobConfigManager.getJobs().stream().map(j -> j.id).toList();
            return SharedSuggestionProvider.suggest(jobIds, (SuggestionsBuilder)builder);
        }).executes(context -> {
            ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayerOrException();
            String jobId = StringArgumentType.getString((CommandContext)context, (String)"job");
            Job job = JobConfigManager.getJob(jobId);
            if (job == null) {
                ((CommandSourceStack)context.getSource()).sendFailure((Component)Component.literal((String)("Job-ul " + jobId + " nu exista!")));
                return 0;
            }
            Vec3 pos = player.position();
            job.hasCustomGps = true;
            job.gpsX = pos.x;
            job.gpsY = pos.y;
            job.gpsZ = pos.z;
            job.gpsWorld = player.level().dimension().location().toString();
            JobConfigManager.updateJob(job);
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("GPS setat cu succes pentru " + job.title + " la: " + String.format("%.1f, %.1f, %.1f", pos.x, pos.y, pos.z))), true);
            return 1;
        })))).then(Commands.literal((String)"delete").then(Commands.argument((String)"job", (ArgumentType)StringArgumentType.word()).suggests((context, builder) -> {
            List<String> jobIds = JobConfigManager.getJobs().stream().filter(j -> j.hasCustomGps).map(j -> j.id).toList();
            return SharedSuggestionProvider.suggest(jobIds, (SuggestionsBuilder)builder);
        }).executes(context -> {
            String jobId = StringArgumentType.getString((CommandContext)context, (String)"job");
            Job job = JobConfigManager.getJob(jobId);
            if (job == null) {
                ((CommandSourceStack)context.getSource()).sendFailure((Component)Component.literal((String)("Job-ul " + jobId + " nu exista!")));
                return 0;
            }
            job.hasCustomGps = false;
            job.gpsX = 0.0;
            job.gpsY = 0.0;
            job.gpsZ = 0.0;
            job.gpsWorld = "";
            JobConfigManager.updateJob(job);
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("GPS-ul personalizat pentru " + job.title + " a fost sters. Se va folosi locatia implicita.")), true);
            return 1;
        })))));
    }

    public static void openJobsScreenForPlayer(ServerPlayer player) {
        JobsCommand.openJobsScreenForPlayerEx(player, false);
    }

    public static void openJobsScreenForPlayerEx(ServerPlayer player, boolean adminMode) {
        UUID uuid = player.getUUID();
        int playtimeMinutes = PlaytimeBridge.getMinutes(uuid);
        int playtimeHours = playtimeMinutes / 60;
        int playerId = -1;
        try {
            Class<?> idStorageClass = Class.forName("ro.solarstudios.flowcity.egk.utility.id.IdStorage");
            Method getIdMethod = idStorageClass.getMethod("getId", UUID.class);
            Object res = getIdMethod.invoke(null, uuid);
            if (res instanceof Integer) {
                playerId = (Integer)res;
            }
        }
        catch (Exception e) {
            EJobs.LOGGER.warn("Failed to retrieve player ID via reflection: " + e.getMessage());
        }
        int finalPlayerId = playerId;
        JobDatabase.getActiveJob(uuid).thenAccept(activeJobId -> player.getServer().execute(() -> {
            List<Job> allJobs = JobConfigManager.getJobs();
            ArrayList<Job> visibleJobs = new ArrayList<Job>();
            for (Job j : allJobs) {
                boolean isActiveJob;
                isActiveJob = activeJobId != null && activeJobId.equals(j.id);
                if (!adminMode && !isActiveJob && j.requiredLicense != null && !j.requiredLicense.isEmpty() && !PermissionHelper.checkPermission(player, j.requiredLicense)) continue;
                visibleJobs.add(j);
            }
            ModNetwork.sendToPlayer(new PacketOpenJobsScreen(playtimeHours, finalPlayerId, (String)activeJobId, adminMode, (List<Job>)visibleJobs), player);
        }));
    }
}
