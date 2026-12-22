package com.crowsofwar.avatar.bending.bending.earth;

import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.bending.bending.BendingAi;
import com.crowsofwar.avatar.util.data.Bender;
import com.crowsofwar.avatar.util.data.StatusControl;
import com.crowsofwar.avatar.util.data.StatusControlController;
import java.util.List;
import net.minecraft.world.entity.Mob;

public class AiEarthspikes extends BendingAi {
    public AiEarthspikes(Ability ability, Mob entity, Bender bender) {
        super(ability, entity, bender);
    }

    @Override
    protected List<StatusControl> getStatusControls() {
        return List.of(StatusControlController.CHARGE_EARTH_SPIKE, StatusControlController.RELEASE_EARTH_SPIKE);
    }
}
