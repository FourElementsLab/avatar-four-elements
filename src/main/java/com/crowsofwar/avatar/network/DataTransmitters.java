package com.crowsofwar.avatar.network;

import com.crowsofwar.avatar.AvatarLog;
import com.crowsofwar.avatar.bending.bending.BattlePerformanceScore;
import com.crowsofwar.avatar.util.AvatarByteBufUtils;
import com.crowsofwar.avatar.util.data.AbilityData;
import com.crowsofwar.avatar.util.data.BendingData;
import com.crowsofwar.avatar.util.data.Chi;
import com.crowsofwar.avatar.util.data.DataCategory;
import com.crowsofwar.avatar.util.data.MiscData;
import com.crowsofwar.avatar.util.data.StatusControl;
import com.crowsofwar.avatar.util.data.StatusControlController;
import com.crowsofwar.avatar.util.data.TickHandler;
import com.crowsofwar.avatar.util.data.TickHandlerController;
import com.crowsofwar.avatar.util.data.Vision;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;

public final class DataTransmitters {
    private DataTransmitters() {
    }

    public static void writeCategory(FriendlyByteBuf buf, DataCategory category, BendingData data) {
        switch (category) {
            case BENDING_LIST -> AvatarByteBufUtils.writeList(buf, data.getAllBendingIds(), (b, id) -> b.writeUUID(id));
            case STATUS_CONTROLS -> {
                List<StatusControl> controls = data.getAllStatusControls();
                buf.writeVarInt(controls.size());
                for (StatusControl control : controls) {
                    buf.writeVarInt(control.id());
                }
            }
            case ABILITY_DATA -> {
                Map<String, AbilityData> map = data.getAbilityDataMap();
                buf.writeVarInt(map.size());
                for (AbilityData abilityData : map.values()) {
                    abilityData.toBytes(buf);
                }
            }
            case CHI -> data.chi().toBytes(buf);
            case MISC_DATA -> data.getMiscData().toBytes(buf);
            case TICK_HANDLERS -> {
                List<TickHandler> handlers = data.getAllTickHandlers();
                buf.writeVarInt(handlers.size());
                for (TickHandler handler : handlers) {
                    buf.writeVarInt(handler != null ? handler.id() : -1);
                }
            }
            case ACTIVE_BENDING -> AvatarByteBufUtils.writeNullableUuid(buf, data.getActiveBendingId());
            case VISION -> {
                Vision vision = data.getVision();
                buf.writeBoolean(vision != null);
                if (vision != null) {
                    buf.writeEnum(vision);
                }
            }
            case PERFORMANCE -> buf.writeDouble(data.getPerformance().getScore());
        }
    }

    public static void readCategory(FriendlyByteBuf buf, DataCategory category, BendingData data) {
        switch (category) {
            case BENDING_LIST -> {
                List<UUID> ids = AvatarByteBufUtils.readList(buf, b -> b.readUUID());
                data.setAllBendingIds(ids);
            }
            case STATUS_CONTROLS -> {
                int size = buf.readVarInt();
                List<StatusControl> out = new ArrayList<>(size);
                for (int i = 0; i < size; i++) {
                    StatusControl sc = StatusControlController.lookup(buf.readVarInt());
                    if (sc == null) {
                        AvatarLog.warn(AvatarLog.WarningType.WEIRD_PACKET, "Invalid status control id received");
                    } else {
                        out.add(sc);
                    }
                }
                data.setAllStatusControls(out);
            }
            case ABILITY_DATA -> {
                int size = buf.readVarInt();
                Map<String, AbilityData> out = new HashMap<>(size);
                for (int i = 0; i < size; i++) {
                    AbilityData abilityData = AbilityData.createFromBytes(buf, data);
                    out.put(abilityData.getAbilityName(), abilityData);
                }
                data.setAbilityDataMap(out);
            }
            case CHI -> {
                Chi chi = new Chi(data);
                chi.fromBytes(buf);
                data.setChi(chi);
            }
            case MISC_DATA -> {
                MiscData misc = new MiscData(() -> data.save(DataCategory.MISC_DATA));
                misc.fromBytes(buf);
                data.setMiscData(misc);
            }
            case TICK_HANDLERS -> {
                int size = buf.readVarInt();
                List<TickHandler> out = new ArrayList<>(size);
                for (int i = 0; i < size; i++) {
                    int id = buf.readVarInt();
                    TickHandler handler = TickHandlerController.fromId(id);
                    if (handler == null && id >= 0) {
                        AvatarLog.warn(AvatarLog.WarningType.WEIRD_PACKET, "Invalid tick handler id received: " + id);
                    } else if (handler != null) {
                        out.add(handler);
                    }
                }
                data.setAllTickHandlers(out);
            }
            case ACTIVE_BENDING -> {
                UUID active = AvatarByteBufUtils.readNullableUuid(buf);
                data.setActiveBendingId(active);
            }
            case VISION -> {
                Vision vision = buf.readBoolean() ? buf.readEnum(Vision.class) : null;
                data.setVision(vision);
            }
            case PERFORMANCE -> {
                double score = buf.readDouble();
                data.setPerformance(new BattlePerformanceScore(data, score));
            }
        }
    }
}
