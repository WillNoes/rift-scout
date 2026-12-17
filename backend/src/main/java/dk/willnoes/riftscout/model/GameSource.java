package dk.willnoes.riftscout.model;

/** Where a champion game came from. SOLO and FLEX are pulled from the Riot API; SCRIM is entered by hand. */
public enum GameSource {
    SOLO(420), FLEX(440), SCRIM(-1);

    private final int queueId;

    GameSource(int queueId) {
        this.queueId = queueId;
    }

    public int queueId() {
        return queueId;
    }

    public static GameSource fromQueueId(int queueId) {
        for (GameSource s : values()) {
            if (s.queueId == queueId) return s;
        }
        return null;
    }
}
