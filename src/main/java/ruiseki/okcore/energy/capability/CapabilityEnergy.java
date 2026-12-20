package ruiseki.okcore.energy.capability;

import cofh.api.energy.IEnergyStorage;
import ruiseki.okcore.capabilities.Capability;
import ruiseki.okcore.capabilities.CapabilityInject;

public class CapabilityEnergy {

    @CapabilityInject(IEnergyStorage.class)
    @SuppressWarnings("NullAway") // Initialized dynamically by Forge through reflection.
    public static Capability<IEnergyStorage> ENERGY = null;
}
