package net.sevenstars.middleearth.item.utils.armor;

public enum AttachmentDye {
    NONE,
    WHOLE,
    // Dyed underneath an undyed _overlay texture
    WITH_OVERLAY;

    public boolean isDyeable() {
        return this != NONE;
    }

    public boolean hasOverlay() {
        return this == WITH_OVERLAY;
    }
}
