package battery;

import utils.Constants;

// tracks how tired the user was at yesterday close and what that implies for todays starting percent before the live battery runs
public class BrainDebtTracker {

    // stores last recorded end of day percent for penalty formulas
    private int yesterdayEndingBattery;
    // stores derived start percent for display after tier logic runs in the constructor helper
    private int todayStartingBattery;
    // scales how strong the linear penalty grows when yesterday ended low
    private double fatigueMultiplier;

    // copies yesterday ending value seeds today start at max then runs tier helper and keeps brain debt penalty factor from shared constants
    public BrainDebtTracker(int yesterdayEnding) {
        this.yesterdayEndingBattery = yesterdayEnding;
        this.todayStartingBattery = Constants.MAX_BATTERY_ENERGY;
        this.fatigueMultiplier = Constants.BRAIN_DEBT_PENALTY;
        
        // recomputes today starting tier from yesterday ending so the object always reflects the ladder before any other code reads getters
        calculateTodayStartingBattery();
    }


    // returns zero when ending battery stayed at thirty or above because we treat that as healthy and otherwise multiplies headroom by the fatigue multiplier then caps at fifty
    public int calculateFatiguePenalty(int endingBattery) {
        // good endings skip debt entirely so the product stays at zero fatigue points
        if (endingBattery >= 30) {
            return 0;
        }
        
        // headroom is max minus ending and we multiply by fatigue fraction then round to integer for whole percent deductions
        int fatigue = (int) Math.round((Constants.MAX_BATTERY_ENERGY - endingBattery) * fatigueMultiplier);
        // hard cap stops a single bad night from wiping more than half the model in one jump
        return Math.min(fatigue, 50);
    }

    // asks fatigue helper for a percent then if positive forwards that number into battery apply brain debt so pools shrink before scheduling
    public void applyBrainDebtToday(Battery battery) {
        int penalty = calculateFatiguePenalty(yesterdayEndingBattery);
        if (penalty > 0) {
            battery.applyBrainDebt(penalty);
        }
    }

    // overwrites yesterday ending with the value passed in so the next construction or penalty call sees fresh history
    public void recordEndOfDay(int finalBattery) {
        this.yesterdayEndingBattery = finalBattery;
    }

    // simple getter for the tier result computed at construction time
    public int getTodayStartingBattery() {
        return todayStartingBattery;
    }

    // exposes yesterday percent for debugging or labels elsewhere
    public int getYesterdayEndingBattery() {
        return yesterdayEndingBattery;
    }

    // compares yesterday ending to thirty percent to decide if meaningful debt existed for messaging
    public boolean hasBrainDebt() {
        return yesterdayEndingBattery < 30;
    }

    // private helper section for tier math

    // walks ordered thresholds on yesterday ending and assigns today starting stair steps so better nights give higher starting pools and worse nights step down through ninety five eighty five seventy five and sixty
    private void calculateTodayStartingBattery() {
        if (yesterdayEndingBattery >= 80) {
            // strong recovery path sets start back to max battery energy
            this.todayStartingBattery = Constants.MAX_BATTERY_ENERGY;
        } else if (yesterdayEndingBattery >= 50) {
            // medium fatigue still leaves ninety five on the dial
            this.todayStartingBattery = 95;
        } else if (yesterdayEndingBattery >= 30) {
            // heavier fatigue maps to eighty five start
            this.todayStartingBattery = 85;
        } else if (yesterdayEndingBattery >= 15) {
            // very low yesterday maps to seventy five start
            this.todayStartingBattery = 75;
        } else {
            // worst bucket floors today at sixty
            this.todayStartingBattery = 60;
        }
    }

    @Override
    public String toString() {
        return "BrainDebtTracker{" +
                "yesterdayEnding=" + yesterdayEndingBattery + "%" +
                ", todayStarting=" + todayStartingBattery + "%" +
                ", hasBrainDebt=" + hasBrainDebt() +
                '}';
    }
}
