package dk.willnoes.riftscout.model;

public enum Role {
    TOP, JUNGLE, MID, BOT, SUPPORT;

    /** Maps Riot's match-v5 teamPosition ("TOP", "JUNGLE", "MIDDLE", "BOTTOM", "UTILITY") to a role. */
    public static Role fromRiot(String teamPosition) {
        if (teamPosition == null) return null;
        return switch (teamPosition.toUpperCase()) {
            case "TOP" -> TOP;
            case "JUNGLE" -> JUNGLE;
            case "MIDDLE", "MID" -> MID;
            case "BOTTOM", "BOT", "ADC" -> BOT;
            case "UTILITY", "SUPPORT" -> SUPPORT;
            default -> null;
        };
    }
}
