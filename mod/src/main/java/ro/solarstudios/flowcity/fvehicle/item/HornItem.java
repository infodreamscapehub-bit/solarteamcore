package ro.solarstudios.flowcity.fvehicle.item;

import java.util.function.Supplier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.Item;

public class HornItem
extends Item {
    private final Supplier<SoundEvent> soundEvent;

    public HornItem(Supplier<SoundEvent> soundEvent, Item.Properties properties) {
        super(properties);
        this.soundEvent = soundEvent;
    }

    public SoundEvent getSound() {
        return this.soundEvent.get();
    }
}
