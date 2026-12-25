package org.cat.express.wyspiaexpress.config;

import java.lang.annotation.*;

/**
 * Shows a number or on/off setting in the operator Live settings menu. Its comment, range and type are reused there.
 * On a nested config object this only names the object's group.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface LiveSetting {
    /** Label. Derived from the field name when empty. */
    String name() default "";
    /** Heading above the setting. Uses the containing config object when empty. */
    String group() default "";
    /** Sidebar entry. Uses the config file name when empty. */
    String category() default "";
    /** Shows a 0 to 1 fraction as a percentage. */
    boolean percent() default false;
    /** Puts an on/off setting on the group heading, hiding the rest of the group while off. */
    boolean groupSwitch() default false;
}
