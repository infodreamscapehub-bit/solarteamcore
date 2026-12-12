package ro.solarstudios.flowcity.fvehicle.common.data;

import com.mrcrayfish.framework.api.sync.IDataSerializer;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;

public class Serializers {
    public static final IDataSerializer<Optional<BlockPos>> OPTIONAL_BLOCK_POS = new IDataSerializer<Optional<BlockPos>>(){

        public void write(FriendlyByteBuf buffer, Optional<BlockPos> optional) {
            buffer.writeBoolean(optional.isPresent());
            optional.ifPresent(arg_0 -> ((FriendlyByteBuf)buffer).writeBlockPos(arg_0));
        }

        public Optional<BlockPos> read(FriendlyByteBuf buffer) {
            if (buffer.readBoolean()) {
                return Optional.of(buffer.readBlockPos());
            }
            return Optional.empty();
        }

        public Tag write(Optional<BlockPos> value) {
            CompoundTag compound = new CompoundTag();
            compound.putBoolean("Present", value.isPresent());
            value.ifPresent(blockPos -> compound.putLong("BlockPos", ((BlockPos)value.get()).asLong()));
            return compound;
        }

        public Optional<BlockPos> read(Tag nbt) {
            CompoundTag compound = (CompoundTag)nbt;
            if (compound.getBoolean("Present")) {
                BlockPos pos = BlockPos.of((long)compound.getLong("BlockPos"));
                return Optional.of(pos);
            }
            return Optional.empty();
        }
    };
}
