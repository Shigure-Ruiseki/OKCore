package ruiseki.okcore.config;

import java.lang.reflect.Field;
import java.util.List;

import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.common.config.Property;

import org.apache.logging.log4j.Level;

import com.google.common.base.Splitter;

import ruiseki.okcore.init.ModBase;

/**
 * A holder class for properties that go inside the config file.
 * Used inside the {@link ConfigHandler} for configuring the settings
 *
 * @author rubensworks
 *
 */
public final class ConfigProperty {

    private final ModBase mod;
    private String category;
    private String name;
    private Object value;
    private String comment;
    private ConfigPropertyCallback callback;
    private boolean isCommandable;
    private Field field;
    private boolean requiresWorldRestart;
    private boolean requiresMcRestart;
    private boolean showInGui;
    private int minValue;
    private int maxValue;
    private ConfigLocation location;
    private Object clientLocalValue;

    /**
     * Define a new configurable property.
     *
     * @param mod           The owner mod.
     * @param category      Category.
     * @param name          Name of the property.
     * @param value         Value of the property.
     * @param comment       Comment of the property for in the config file.
     * @param callback      Callback object for when this property is configured.
     * @param isCommandable If this property should be able to be changed at runtime via commands.
     * @param field         The field of the {@link ruiseki.okcore.config.extendedconfig.ExtendedConfig} this property
     *                      refers to.
     */
    public ConfigProperty(ModBase mod, String category, String name, Object value, String comment,
        ConfigPropertyCallback callback, boolean isCommandable, ConfigLocation location, Field field) {
        this.mod = mod;
        this.category = category;
        this.name = name;
        this.value = value;
        this.comment = comment;
        this.callback = callback;
        this.isCommandable = isCommandable;
        this.location = location;
        this.field = field;
        callback.setConfigProperty(this);
    }

    /**
     * Define a new configurable property without a comment.
     *
     * @param mod           The owner mod.
     * @param category      Category.
     * @param name          Name of the property.
     * @param value         Value of the property.
     * @param callback      Callback object for when this property is configured.
     * @param isCommandable If this property should be able to be changed at runtime via commands.
     * @param field         The field of the {@link ruiseki.okcore.config.extendedconfig.ExtendedConfig} this property
     *                      refers to.
     */
    public ConfigProperty(ModBase mod, String category, String name, Object value, ConfigPropertyCallback callback,
        boolean isCommandable, ConfigLocation location, Field field) {
        this(mod, category, name, value, null, callback, isCommandable, location, field);
    }

    /**
     * Get the category.
     *
     * @return The category.
     */
    public String getCategory() {
        return category;
    }

    /**
     * Set the category.
     *
     * @param category The category to set.
     */
    public void setCategory(String category) {
        this.category = category;
    }

    /**
     * Get the name.
     *
     * @return The name.
     */
    public String getName() {
        return name;
    }

    /**
     * Set the name.
     *
     * @param name The name to be set.
     */
    public void setName(String name) {
        this.name = name;
    }

    /**
     * Get the value.
     *
     * @return The value.
     */
    public Object getValue() {
        return value;
    }

    /**
     * Set the value.
     *
     * @param value The value to be set.
     */
    public void setValue(Object value) {
        this.value = value;
        try {
            field.set(null, this.value);
        } catch (IllegalArgumentException | IllegalAccessException e) {
            throw new IllegalStateException("Failed to set config field: " + field.getName(), e);
        }
    }

    /**
     * Get the comment.
     *
     * @return The comment.
     */
    public String getComment() {
        return comment;
    }

    /**
     * Set the comment.
     *
     * @param comment The comment to be set.
     */
    public void setComment(String comment) {
        this.comment = comment;
    }

    /**
     * Get the callback.
     *
     * @return The callback.
     */
    public ConfigPropertyCallback getCallback() {
        return callback;
    }

    /**
     * Set the calback.
     *
     * @param callback The callback to be set.
     */
    public void setCallback(ConfigPropertyCallback callback) {
        this.callback = callback;
    }

    /**
     * If this property can be configured with commands.
     *
     * @return Is this commandable.
     */
    public boolean isCommandable() {
        return isCommandable;
    }

    /**
     * Set if this property can be configured with commands.
     *
     * @param isCommandable True if this property can be configured with commands.
     */
    public void setCommandable(boolean isCommandable) {
        this.isCommandable = isCommandable;
    }

    public ConfigLocation getLocation() {
        return location;
    }

    public void setLocation(ConfigLocation location) {
        this.location = location;
    }

    public void save(Configuration config) {
        save(config, false);
    }

    /**
     * Save this property in the given config file.
     *
     * @param config      The config file to save to.
     * @param forceUpdate If the value in the config file has to be overwritten.
     */
    public void save(Configuration config, boolean forceUpdate) {
        String category = getCategory();
        String name = getName();
        Object value = getValue();
        String comment = getComment();

        Property additionalProperty = null;
        switch (value) {
            case Integer i -> {
                additionalProperty = config.get(category, name, i, comment);
                if (forceUpdate) {
                    additionalProperty.setValue(i);
                }
                additionalProperty.comment = getComment();
                if (forceUpdate) {
                    getCallback().run(i);
                } else {
                    getCallback().run(additionalProperty.getInt());
                }
            }
            case Boolean b -> {
                additionalProperty = config.get(category, name, b, comment);
                if (forceUpdate) {
                    additionalProperty.setValue(b);
                }
                additionalProperty.comment = getComment();
                if (forceUpdate) {
                    getCallback().run(b);
                } else {
                    getCallback().run(additionalProperty.getBoolean(b));
                }
            }
            case Double v -> {
                additionalProperty = config.get(category, name, v, comment);
                if (forceUpdate) {
                    additionalProperty.setValue(v);
                }
                additionalProperty.comment = getComment();
                if (forceUpdate) {
                    getCallback().run(v);
                } else {
                    getCallback().run(additionalProperty.getDouble(v));
                }
            }
            case String s -> {
                additionalProperty = config.get(category, name, s, comment);
                if (forceUpdate) {
                    additionalProperty.setValue(s);
                }
                additionalProperty.comment = getComment();
                if (forceUpdate) {
                    getCallback().run(s);
                } else {
                    getCallback().run(additionalProperty.getString());
                }
            }
            case String[] strings -> {
                additionalProperty = config.get(category, name, strings, comment);
                if (forceUpdate) {
                    additionalProperty.setValues(strings);
                }
                additionalProperty.comment = getComment();
                if (forceUpdate) {
                    getCallback().run(strings);
                } else {
                    getCallback().run(additionalProperty.getStringList());
                }
            }
            case int[] ints -> {
                additionalProperty = config.get(category, name, ints, comment);
                if (forceUpdate) {
                    additionalProperty.setValues(ints);
                }
                additionalProperty.comment = getComment();
                if (forceUpdate) {
                    getCallback().run(ints);
                } else {
                    getCallback().run(additionalProperty.getIntList());
                }
            }
            case null, default ->
                mod.log(Level.ERROR, "Invalid config property class. No match found for '" + name + "': '" + value + "'");
        }
        if (additionalProperty != null) {
            additionalProperty.setRequiresWorldRestart(isRequiresWorldRestart());
            additionalProperty.setRequiresMcRestart(isRequiresMcRestart());

            if (value instanceof Integer || value instanceof Double) {
                additionalProperty.setMinValue(getMinValue());
                additionalProperty.setMaxValue(getMaxValue());
            }

            additionalProperty.setShowInGui(showInGui());
        }
    }

    public void setSyncedValue(String stringValue) {
        if (this.clientLocalValue == null) {
            this.clientLocalValue = this.value;
        }

        if (value instanceof Integer) {
            setValue(Integer.parseInt(stringValue));
        } else if (value instanceof Boolean) {
            setValue(Boolean.parseBoolean(stringValue));
        } else if (value instanceof Double) {
            setValue(Double.parseDouble(stringValue));
        } else if (value instanceof String) {
            setValue(stringValue);
        } else if (value instanceof String[]) {
            setValue(stringValue.isEmpty() ? new String[0] : stringValue.split(";"));
        } else if (value instanceof int[]) {
            if (stringValue.isEmpty()) {
                setValue(new int[0]);
            } else {
                List<String> parts = Splitter.on(';')
                    .splitToList(stringValue);
                int[] arr = new int[parts.size()];
                for (int i = 0; i < parts.size(); i++) {
                    arr[i] = Integer.parseInt(parts.get(i));
                }
                setValue(arr);
            }
        }
    }

    public void restoreLocalValue() {
        if (this.clientLocalValue != null) {
            setValue(this.clientLocalValue);
            this.clientLocalValue = null;
        }
    }

    public boolean isRequiresWorldRestart() {
        return requiresWorldRestart;
    }

    /**
     * @param requiresWorldRestart the requiresWorldRestart to set
     */
    public void setRequiresWorldRestart(boolean requiresWorldRestart) {
        this.requiresWorldRestart = requiresWorldRestart;
    }

    /**
     * @return the requiresMcRestart
     */
    public boolean isRequiresMcRestart() {
        return requiresMcRestart;
    }

    /**
     * @param requiresMcRestart the requiresMcRestart to set
     */
    public void setRequiresMcRestart(boolean requiresMcRestart) {
        this.requiresMcRestart = requiresMcRestart;
    }

    /**
     * @param showInGui the showInGui to set
     */
    public void setShowInGui(boolean showInGui) {
        this.showInGui = showInGui;
    }

    /**
     * @return if item is shown in config GUI
     */
    public boolean showInGui() {
        return showInGui;
    }

    /**
     * @return the minValue
     */
    public int getMinValue() {
        return minValue;
    }

    /**
     * @param minValue minimal value of parameter
     */
    public void setMinValue(int minValue) {
        this.minValue = minValue;
    }

    /**
     * @return the maxValue
     */
    public int getMaxValue() {
        return maxValue;
    }

    /**
     * @param maxValue maximal value of parameter
     */
    public void setMaxValue(int maxValue) {
        this.maxValue = maxValue;
    }
}
