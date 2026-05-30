package utils;

public class Constants {

    // fraction of the next tasks impact we add when two deep work blocks sit next to each other in the penalty helper
    public static final double CONTEXT_SWITCH_PENALTY = 0.15;

    // small fraction that scales how much of yesterdays shortfall becomes tomorrows written debt number in the fatigue math
    public static final double BRAIN_DEBT_PENALTY = 0.05;

    // highest percent any pool or reserve can show after clamping so drains and recharges never leave the model above full
    public static final int MAX_BATTERY_ENERGY = 100;

    // starting percent for night owl users before brain debt from debt dot txt is subtracted so their day begins lower than early bird by design
    public static final int NIGHT_OWL_START_LEVEL = 70;

    // used amount on either focus or routine pool that counts as burnout risk because it means most of that pool is already spent
    public static final int BURNOUT_THRESHOLD = 85;

    // total reserve percent boundary where emergency rules kick in because little combined energy remains
    public static final int EMERGENCY_BATTERY_LEVEL = 15;

    private Constants() {
    }
}
