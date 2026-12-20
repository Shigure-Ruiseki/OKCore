package ruiseki.okcore.energy.capability;

import cofh.api.energy.IEnergyStorage;
import ruiseki.okcore.capabilities.Capability;
import ruiseki.okcore.capabilities.CapabilityInject;

public class CapabilityEnergy {

    @CapabilityInject(IEnergyStorage.class)
    @SuppressWarnings("NullAway.Init")
    public static Capability<IEnergyStorage> ENERGY = null;
}
