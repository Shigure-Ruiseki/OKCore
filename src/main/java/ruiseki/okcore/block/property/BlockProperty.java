package ruiseki.okcore.block.property;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks legacy block property fields for {@link BlockPropertyProviderComponent}.
 *
 * @deprecated Use the native blockstate property registration API instead.
 */
@Deprecated
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface BlockProperty {

    boolean allowBlock() default true;

    boolean allowItem() default true;
}
