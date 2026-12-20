package ruiseki.okcore.energy.capability;

import org.jspecify.annotations.Nullable;

import cofh.api.energy.IEnergyStorage;
import ruiseki.okcore.capabilities.Capability;
import ruiseki.okcore.capabilities.CapabilityInject;

public class CapabilityEnergy {

    @CapabilityInject(IEnergyStorage.class)
    public static @Nullable Capability<IEnergyStorage> ENERGY = null;
}
