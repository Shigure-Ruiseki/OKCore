package ruiseki.okcore.block.property;

/**
 * Legacy interface for registering block properties through a provider component.
 *
 * @deprecated Use the native blockstate property registration API instead.
 */
@Deprecated
public interface IBlockPropertyProvider {

    void registerProperties();
}
