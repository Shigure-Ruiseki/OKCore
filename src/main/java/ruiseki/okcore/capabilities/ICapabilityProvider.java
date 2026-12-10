/*
 * Minecraft Forge
 * Copyright (c) 2016-2020.
 * This library is free software; you can redistribute it and/or
 * modify it under the terms of the GNU Lesser General Public
 * License as published by the Free Software Foundation version 2.1
 * of the License.
 * This library is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU
 * Lesser General Public License for more details.
 * You should have received a copy of the GNU Lesser General Public
 * License along with this library; if not, write to the Free Software
 * Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston, MA 02110-1301 USA
 */

package ruiseki.okcore.capabilities;

import net.minecraftforge.common.util.ForgeDirection;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import com.gtnewhorizon.gtnhlib.capability.CapabilityProvider;
import com.gtnewhorizon.gtnhlib.capability.item.ItemSink;
import com.gtnewhorizon.gtnhlib.capability.item.ItemSource;

import ruiseki.okcore.datastructure.LazyOptional;
import ruiseki.okcore.item.capability.CapabilityItemHandler;
import ruiseki.okcore.item.handler.ItemHandlerItemIO;

public interface ICapabilityProvider extends CapabilityProvider {

    ICapabilityProvider EMPTY = new ICapabilityProvider() {

        @Override
        public @NotNull <T> LazyOptional<T> okcore$getCapability(@NotNull Capability<T> cap,
            @Nullable ForgeDirection side) {
            return LazyOptional.empty();
        }
    };

    /**
     * Retrieves the Optional handler for the capability requested on the specific side.
     * The return value <strong>CAN</strong> be the same for multiple faces.
     * Modders are encouraged to cache this value, using the listener capabilities of the Optional to
     * be notified if the requested capability get lost.
     *
     * @param cap  The capability to check
     * @param side The Side to check from,
     *             <strong>CAN BE NULL</strong>. Null is defined to represent 'internal' or 'self'
     * @return The requested an optional holding the requested capability.
     */
    @NotNull
    <T> LazyOptional<T> okcore$getCapability(@NotNull final Capability<T> cap, final @Nullable ForgeDirection side);

    /**
     * Purely added as a bouncer to sided version, to make modders stop complaining about calling with a null value.
     * This should never be OVERRIDDEN, modders should only ever implement the sided version.
     */
    @NotNull
    default <T> LazyOptional<T> okcore$getCapability(@NotNull final Capability<T> cap) {
        return okcore$getCapability(cap, null);
    }

    @Override
    default @Nullable <T> T getCapability(@NotNull Class<T> capability, @NotNull ForgeDirection side) {
        if (capability == ItemSource.class || capability == ItemSink.class) {
            return this.okcore$getCapability(CapabilityItemHandler.ITEM_HANDLER, side)
                .map(handler -> capability.cast(new ItemHandlerItemIO(handler)))
                .orElse(null);
        }
        return null;
    }
}
