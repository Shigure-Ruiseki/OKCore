package ruiseki.okcore.nbt.path.parse;

/**
 * A handler that handles boolean expressions in the form of " &le; 10".
 */
public class NbtPathExpressionParseHandlerBooleanRelationalLessThanOrEqual
    extends NbtPathExpressionParseHandlerBooleanRelationalAdapter {

    public NbtPathExpressionParseHandlerBooleanRelationalLessThanOrEqual() {
        super("<=");
    }

    @Override
    protected boolean getRelationalValue(double left, double right) {
        return left <= right;
    }
}
