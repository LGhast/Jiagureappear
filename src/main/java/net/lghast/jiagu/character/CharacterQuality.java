package net.lghast.jiagu.character;

public enum CharacterQuality {
    STONE(2),
    IRON(5),
    GOLD(10),
    DIAMOND(15),
    COPPER(2),
    RUST(15);

    private final int comparatorSignal;

    CharacterQuality(int comparatorSignal) {
        this.comparatorSignal = comparatorSignal;
    }

    public int comparatorSignal() {
        return comparatorSignal;
    }
}
