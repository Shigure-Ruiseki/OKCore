package ruiseki.okcore.energy.component;

import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;

import org.jetbrains.annotations.NotNull;

import cofh.api.energy.IEnergyHandler;
import cofh.api.energy.IEnergyStorage;
import ruiseki.okcore.datastructure.LazyOptional;
import ruiseki.okcore.energy.capability.CapabilityEnergy;
import ruiseki.okcore.helper.CapabilityHelpers;

public class EnergyHandlerComponent implements IEnergyHandler {

    @NotNull
    private final TileEntity tile;

    public EnergyHandlerComponent(@NotNull TileEntity tile) {
        this.tile = tile;
    }

    protected LazyOptional<IEnergyStorage> getCapability(ForgeDirection side) {
        return CapabilityEnergy.ENERGY != null
            ? CapabilityHelpers.getCapability(this.tile, CapabilityEnergy.ENERGY, side)
            : LazyOptional.empty();
    }

    @Override
    public int receiveEnergy(ForgeDirection from, int maxReceive, boolean simulate) {
        return getCapability(from).map(handler -> handler.receiveEnergy(maxReceive, simulate))
            .orElse(0);
    }

    @Override
    public int extractEnergy(ForgeDirection from, int maxExtract, boolean simulate) {
        return getCapability(from).map(handler -> handler.extractEnergy(maxExtract, simulate))
            .orElse(0);
    }

    @Override
    public int getEnergyStored(ForgeDirection from) {
        return getCapability(from).map(IEnergyStorage::getEnergyStored)
            .orElse(0);
    }

    @Override
    public int getMaxEnergyStored(ForgeDirection from) {
        return getCapability(from).map(IEnergyStorage::getMaxEnergyStored)
            .orElse(0);
    }

    @Override
    public boolean canConnectEnergy(ForgeDirection from) {
        return getCapability(from).isPresent();
    }
}
