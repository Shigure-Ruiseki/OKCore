package ruiseki.okcore.block.property;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.LinkedList;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;

import com.gtnewhorizon.gtnhlib.blockstate.core.BlockPropertyTrait;
import com.gtnewhorizon.gtnhlib.blockstate.registry.BlockPropertyRegistry;

import ruiseki.okcore.block.state.property.IProperty;

/**
 * Legacy reflection-based property registration component.
 *
 * @deprecated Use the native blockstate property registration API instead.
 */
@Deprecated
public class BlockPropertyProviderComponent implements IBlockPropertyProvider {

    private final Block block;
    private final List<Field> autoFields;

    public BlockPropertyProviderComponent(Block block) {
        this.block = block;
        this.autoFields = generateAutoPropertyFields(block.getClass());
    }

    private List<Field> generateAutoPropertyFields(Class<?> clazz) {
        List<Field> fields = new LinkedList<>();

        for (Class<?> current = clazz; current != null && current != Object.class; current = current.getSuperclass()) {
            for (Field field : current.getDeclaredFields()) {
                if (!field.isAnnotationPresent(BlockProperty.class)) {
                    continue;
                }
                field.setAccessible(true);
                fields.add(field);
            }
        }

        return fields;
    }

    @Override
    public void registerProperties() {
        for (Field field : autoFields) {
            try {
                BlockProperty annotation = field.getAnnotation(BlockProperty.class);
                if (annotation == null) continue;

                boolean isStatic = Modifier.isStatic(field.getModifiers());
                Object value = field.get(isStatic ? null : block);
                if (value == null) continue;

                if (value instanceof IProperty<?> property) {
                    register(property, annotation);
                } else if (value instanceof IProperty<?>[] array) {
                    for (IProperty<?> property : array) {
                        if (property != null) {
                            register(property, annotation);
                        }
                    }
                }

            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }
    }

    private void register(IProperty<?> property, BlockProperty annotation) {
        if (annotation.allowBlock()) {
            BlockPropertyRegistry.registerProperty(block, property);
        }

        if (annotation.allowItem()) {
            Item item = Item.getItemFromBlock(block);
            if (item instanceof ItemBlock && property.hasTrait(BlockPropertyTrait.SupportsStacks)) {
                BlockPropertyRegistry.registerProperty(item, property);
            }
        }
    }
}
