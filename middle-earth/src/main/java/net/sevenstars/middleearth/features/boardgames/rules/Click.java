package net.sevenstars.middleearth.features.boardgames.rules;

/**
 * The outcome of one click on a board: what happened, how many pieces it took, and for a refusal the reason's
 * translation key suffix (shown on the action bar).
 */
public record Click(Kind kind, int captured, String reason) {
    public enum Kind { SELECT, DESELECT, MOVE, PLACE, REMOVE, SOW, REFUSED }

    public static Click of(Kind kind) {
        return new Click(kind, 0, "");
    }

    public static Click moved(Kind kind, int captured) {
        return new Click(kind, captured, "");
    }

    public static Click refused(String reason) {
        return new Click(Kind.REFUSED, 0, reason);
    }

    public boolean changed() {
        return kind != Kind.REFUSED;
    }
}
