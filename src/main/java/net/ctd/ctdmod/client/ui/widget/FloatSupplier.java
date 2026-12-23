package net.ctd.ctdmod.client.ui.widget;

/** Supplies a float without boxing, read every frame by the widgets. */
@FunctionalInterface
public interface FloatSupplier {
    float get();
}
