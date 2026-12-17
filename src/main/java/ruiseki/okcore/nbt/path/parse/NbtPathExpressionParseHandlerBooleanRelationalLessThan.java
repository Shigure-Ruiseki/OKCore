package ruiseki.okcore.nbt.path.parse;

/**
 * A handler that handles boolean expressions in the form of " &lt; 10".
 */
public class NbtPathExpressionParseHandlerBooleanRelationalLessThan
    extends NbtPathExpressionParseHandlerBooleanRelationalAdapter {

    public NbtPathExpressionParseHandlerBooleanRelationalLessThan() {
        super("<");
    }

    @Override
    protected boolean getRelationalValue(double left, double right) {
        return left < right;
    }
}
