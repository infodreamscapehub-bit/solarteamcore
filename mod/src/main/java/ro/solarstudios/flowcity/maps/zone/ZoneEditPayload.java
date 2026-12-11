package ro.solarstudios.flowcity.maps.zone;

import java.util.Map;
import ro.solarstudios.flowcity.maps.zone.ZoneSnapshot;

public record ZoneEditPayload(long baseRevision, Map<Integer, ZoneSnapshot.ZoneType> types, Map<Integer, ZoneSnapshot.ZoneArea> areas, Map<Integer, short[]> changedTiles) {
}
