package ruiseki.okcore.capabilities;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

import net.minecraftforge.common.util.EnumHelper;

import org.objectweb.asm.Type;

import com.google.common.collect.Lists;

import cpw.mods.fml.common.FMLLog;
import cpw.mods.fml.common.discovery.ASMDataTable;

public enum CapabilityManager {

    INSTANCE;

    /**
     * Registers a capability to be consumed by others.
     * APIs who define the capability should call this.
     * To retrieve the Capability instance, use the @CapabilityInject annotation.
     *
     * @param type The Interface to be registered
     */
    public <T> void register(Class<T> type) {
        String name = type.getName();

        Capability<?> cap = providers.computeIfAbsent(name, k -> new Capability<T>(name));

        List<Consumer<Capability<?>>> list = callbacks.remove(name);
        if (list != null) {
            for (Consumer<Capability<?>> func : list) {
                func.accept(cap);
            }
        }
        cap.onRegister();
    }

    // INTERNAL
    private final ConcurrentHashMap<String, Capability<?>> providers = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, List<Consumer<Capability<?>>>> callbacks = new ConcurrentHashMap<>();

    public void injectCapabilities(ASMDataTable data) {
        for (ASMDataTable.ASMData entry : data.getAll(CapabilityInject.class.getName())) {
            final String targetClass = entry.getClassName();
            final String targetName = entry.getObjectName();
            Type type = (Type) entry.getAnnotationInfo()
                .get("value");
            if (type == null) {
                FMLLog.getLogger()
                    .warn("Unable to inject capability at {}.{} (Invalid Annotation)", targetClass, targetName);
                continue;
            }
            final String capabilityName = type.getInternalName()
                .replace('/', '.')
                .intern();

            List<Consumer<Capability<?>>> list = callbacks
                .computeIfAbsent(capabilityName, k -> Lists.newArrayList());

            if (entry.getObjectName()
                .indexOf('(') > 0) {
                list.add(input -> {
                    try {
                        for (Method mtd : Class.forName(targetClass)
                            .getDeclaredMethods()) {
                            if (targetName.equals(mtd.getName() + Type.getMethodDescriptor(mtd))) {
                                if ((mtd.getModifiers() & Modifier.STATIC) != Modifier.STATIC) {
                                    FMLLog.getLogger()
                                        .warn(
                                            "Unable to inject capability {} at {}.{} (Non-Static)",
                                            capabilityName,
                                            targetClass,
                                            targetName);
                                    return;
                                }

                                mtd.setAccessible(true);
                                mtd.invoke(null, input);
                                return;
                            }
                        }
                        FMLLog.getLogger()
                            .warn(
                                "Unable to inject capability {} at {}.{} (Method Not Found)",
                                capabilityName,
                                targetClass,
                                targetName);
                    } catch (Exception e) {
                        FMLLog.getLogger()
                            .warn(
                                "Unable to inject capability {} at {}.{}",
                                capabilityName,
                                targetClass,
                                targetName,
                                e);
                    }
                });
            } else {
                list.add(input -> {
                    try {
                        Field field = Class.forName(targetClass)
                            .getDeclaredField(targetName);
                        if ((field.getModifiers() & Modifier.STATIC) != Modifier.STATIC) {
                            FMLLog.getLogger()
                                .warn(
                                    "Unable to inject capability {} at {}.{} (Non-Static)",
                                    capabilityName,
                                    targetClass,
                                    targetName);
                            return;
                        }
                        EnumHelper.setFailsafeFieldValue(field, null, input);
                    } catch (Exception e) {
                        FMLLog.getLogger()
                            .warn(
                                "Unable to inject capability {} at {}.{}",
                                capabilityName,
                                targetClass,
                                targetName,
                                e);
                    }
                });
            }
        }
    }
}
