package ruiseki.okcore.client.renderer.block.model.unbaked;

import java.lang.reflect.Type;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.gtnewhorizon.gtnhlib.client.model.loading.ModelDeserializer;
import com.gtnewhorizon.gtnhlib.client.model.unbaked.JSONModel;

public class BuiltinModelDeserializer extends ModelDeserializer {

    @Override
    public JSONModel deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context)
        throws JsonParseException {
        return new BuiltinModel(super.deserialize(json, typeOfT, context));
    }
}
