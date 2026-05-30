package models;

// holds profile fields for one person and derives a simple starting energy integer whenever chronotype changes
public class User {

    // hidden identity name rhythm label and cached starting energy percent
    private String userId;
    private String name;
    private String chronotype;
    private int    startingEnergy;

    // fixed percents used when mapping chronotype string to the cached energy field
    private static final int EARLY_BIRD_ENERGY = 100;
    private static final int NIGHT_OWL_ENERGY  = 80;

    // stores ids and name then delegates chronotype normalization to setter so energy stays aligned with label
    public User(String userId, String name, String chronotype) {
        this.userId = userId;
        this.name   = name;
        setChronotype(chronotype);
    }

    // simple accessors for all stored fields
    public String getUserId()         { return userId; }
    public String getName()           { return name; }
    public String getChronotype()     { return chronotype; }
    public int    getStartingEnergy() { return startingEnergy; }

    // rejects empty name strings and prints a warning instead of mutating when invalid
    public void setName(String name) {
        if (name == null || name.trim().isEmpty()) {
            System.out.println("Warning: Name cannot be empty.");
            return;
        }
        this.name = name;
    }

    // null chronotype resets to early bird with full energy and known strings map to fixed percents while unknown strings fall back with a console warning
    public void setChronotype(String chronotype) {
        if (chronotype == null) {
            this.chronotype    = "EARLY_BIRD";
            this.startingEnergy = EARLY_BIRD_ENERGY;
            return;
        }
        switch (chronotype.toUpperCase()) {
            case "EARLY_BIRD":
                this.chronotype     = "EARLY_BIRD";
                this.startingEnergy  = EARLY_BIRD_ENERGY;
                break;
            case "NIGHT_OWL":
                this.chronotype     = "NIGHT_OWL";
                this.startingEnergy  = NIGHT_OWL_ENERGY;
                break;
            default:
                System.out.println("Warning: Unknown chronotype. Defaulting to EARLY_BIRD.");
                this.chronotype     = "EARLY_BIRD";
                this.startingEnergy  = EARLY_BIRD_ENERGY;
        }
    }

    // formats a multi line text block for quick console inspection of the profile
    public String getProfile() {
        return "=== User Profile ===\n" +
               "  ID          : " + userId         + "\n" +
               "  Name        : " + name            + "\n" +
               "  Chronotype  : " + chronotype      + "\n" +
               "  Start Energy: " + startingEnergy  + "%";
    }

    @Override
    public String toString() {
        return "User{id='" + userId + "', name='" + name +
               "', chronotype='" + chronotype + "', startEnergy=" + startingEnergy + "}";
    }
}
