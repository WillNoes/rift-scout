package dk.willnoes.riftscout.model;

public enum Side {
    BLUE, RED;

    public Side opposite() {
        return this == BLUE ? RED : BLUE;
    }
}
