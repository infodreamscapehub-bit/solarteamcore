package ro.solarstudios.flowcity.egk.utility.medical;

import io.netty.handler.codec.DecoderException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.stream.Stream;
import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.utility.client.ClientMedicalHandler;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalCare;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalOperations;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalRoster;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalService;
import ro.solarstudios.flowcity.egk.utility.medical.client.MedicalScreen;

public final class MedicalPackets {

    public record SaveRespawnTimings(int withMedicsMinutes, int withoutMedicsMinutes, int earlyWindowMinutes) {
        public SaveRespawnTimings(FriendlyByteBuf buf) {
            this(buf.readInt(), buf.readInt(), buf.readInt());
            if (buf.isReadable()) {
                throw new DecoderException("Trailing respawn timings save");
            }
        }

        public void encode(FriendlyByteBuf buf) {
            buf.writeInt(this.withMedicsMinutes);
            buf.writeInt(this.withoutMedicsMinutes);
            buf.writeInt(this.earlyWindowMinutes);
        }

        public void handle(Supplier<NetworkEvent.Context> context) {
            NetworkEvent.Context ctx = context.get();
            ServerPlayer sender = ctx.getSender();
            if (ctx.getDirection() == NetworkDirection.PLAY_TO_SERVER && sender != null) {
                if (!MedicalOperations.operator(sender)) {
                    sender.displayClientMessage((Component)Component.literal((String)"Nu ai permisiunea sa modifici timpii medicali.").withStyle(ChatFormatting.RED), false);
                } else {
                    try {
                        MedicalCare.setRespawnTimings(this.withMedicsMinutes, this.withoutMedicsMinutes, this.earlyWindowMinutes);
                        sender.displayClientMessage((Component)Component.literal((String)("Timpii medicali salvati: " + this.withMedicsMinutes + " min (cu medici), " + this.withoutMedicsMinutes + " min (fara medici), " + this.earlyWindowMinutes + " min (fereastra [E]).")).withStyle(ChatFormatting.GREEN), false);
                    }
                    catch (IllegalArgumentException e) {
                        sender.displayClientMessage((Component)Component.literal((String)"Valori invalide: 1-60 min pentru timpi, 0-30 min pentru fereastra [E].").withStyle(ChatFormatting.RED), false);
                    }
                }
            }
            ctx.setPacketHandled(true);
        }
    }

    public record RespawnAdminState(int withMedicsMinutes, int withoutMedicsMinutes, int earlyWindowMinutes) {
        public RespawnAdminState(FriendlyByteBuf buf) {
            this(buf.readInt(), buf.readInt(), buf.readInt());
            if (buf.isReadable()) {
                throw new DecoderException("Trailing respawn admin state");
            }
        }

        public void encode(FriendlyByteBuf buf) {
            buf.writeInt(this.withMedicsMinutes);
            buf.writeInt(this.withoutMedicsMinutes);
            buf.writeInt(this.earlyWindowMinutes);
        }

        public void handle(Supplier<NetworkEvent.Context> context) {
            NetworkEvent.Context ctx = context.get();
            if (ctx.getDirection() == NetworkDirection.PLAY_TO_CLIENT) {
                DistExecutor.unsafeRunWhenOn((Dist)Dist.CLIENT, () -> () -> ClientMedicalHandler.openRespawnAdminGui(this.withMedicsMinutes, this.withoutMedicsMinutes, this.earlyWindowMinutes));
            }
            ctx.setPacketHandled(true);
        }
    }

    public record State(boolean open, String view) {
        public State(FriendlyByteBuf buf) {
            this(buf.readBoolean(), buf.readUtf(Short.MAX_VALUE));
            if (buf.isReadable()) {
                throw new DecoderException("Trailing medical view");
            }
        }

        public void encode(FriendlyByteBuf buf) {
            buf.writeBoolean(this.open);
            buf.writeUtf(this.view, Short.MAX_VALUE);
        }

        public void handle(Supplier<NetworkEvent.Context> context) {
            DistExecutor.unsafeRunWhenOn((Dist)Dist.CLIENT, () -> () -> MedicalScreen.receive(this));
            context.get().setPacketHandled(true);
        }
    }

    public record Request(long token, String action, String input) {
        public Request(FriendlyByteBuf buf) {
            this(buf.readLong(), buf.readUtf(100), buf.readUtf(96));
            if (buf.isReadable()) {
                throw new DecoderException("Trailing medical request");
            }
        }

        public void encode(FriendlyByteBuf buf) {
            buf.writeLong(this.token);
            buf.writeUtf(this.action, 100);
            buf.writeUtf(this.input, 96);
        }

        public void handle(Supplier<NetworkEvent.Context> context) {
            if (context.get().getSender() != null) {
                MedicalService.request(context.get().getSender(), this);
            }
            context.get().setPacketHandled(true);
        }
    }

    public static class View {
        public long token;
        public Page page;
        public String title = "";
        public String hint = "";
        public String message = "";
        public String selected = "";
        public List<String> lines = new ArrayList<String>();
        public Map<String, DirectoryCard> cards = new LinkedHashMap<String, DirectoryCard>();
        public List<DirectoryCard> crewMembers = new ArrayList<DirectoryCard>();
        public Incident incident;
        public RankForm rankForm;
        public MapPoint hospital;
        public String thresholds = "";
        public String dispatchFilter = "all";
        public int waiting;
        public int assigned;
        public int closed;
        public int fleetSize;
        public List<Choice> tabs = new ArrayList<Choice>();
        public List<Choice> subpages = new ArrayList<Choice>();
        public List<Choice> rows = new ArrayList<Choice>();
        public List<Choice> buttons = new ArrayList<Choice>();

        boolean offers(String key) {
            return Stream.of(this.tabs, this.subpages, this.buttons, this.rows).flatMap(Collection::stream).anyMatch(choice -> choice.key().equals(key));
        }

        void row(String key, String label) {
            this.rows.add(new Choice(key, label));
        }

        void button(String key, String label) {
            if (this.buttons.size() < 96) {
                this.buttons.add(new Choice(key, label));
            }
        }
    }

    public record MapPoint(String dimension, int x, int y, int z) {
    }

    public record RankForm(String name, int level, int rate, int hours, int bonus, Set<MedicalRoster.Right> rights) {
    }

    public record Incident(String number, String caller, String status, String category, String time, String date, String priority, MapPoint location, String description, String crew, int victims, int witnesses) {
    }

    public record DirectoryCard(UUID portrait, String name, String detail, String status) {
    }

    public record Choice(String key, String label) {
    }

    public static enum Page {
        SHIFT,
        STAFF,
        WEEK,
        PAY,
        RANKS,
        DISPATCH,
        CREWS,
        CONTROL,
        FLEET,
        HOSPITALS;

    }
}
