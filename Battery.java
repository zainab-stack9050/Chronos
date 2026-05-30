package battery;
import models.User;
import utils.Constants;
import java.io.File;
import java.io.PrintWriter;
import java.util.Scanner;

public class Battery {
    
    // remaining points in the deep work pool from zero up to max battery energy
    private int deepWorkPool;
    // remaining points in the routine pool on the same zero to max scale
    private int routinePool;
    // mirror of overall day energy that tracks how much total reserve is left
    private int reservedBuffer;
    // remembers early bird or night owl so reset and base energy pick the right branch
    private String chronotype;
    
    // builds pools from chronotype base then subtracts optional overnight debt read from disk without changing how debt numbers are parsed
    public Battery(User user) {

        // copy chronotype from the user object or fall back to early bird when the reference is missing so later math never sees a null label
        if (user != null) {
            this.chronotype = user.getChronotype();
        } else {
            this.chronotype = "EARLY_BIRD";
        }

        int baseEnergy;
        if (this.chronotype.equalsIgnoreCase("NIGHT_OWL")) {
            baseEnergy = Constants.NIGHT_OWL_START_LEVEL;
        } else {
            baseEnergy = Constants.MAX_BATTERY_ENERGY;
        }
        int startingPercent = baseEnergy;
        try {
            File debtFile = new File("debt.txt");
            if (debtFile.exists()) {
                Scanner scanner = new Scanner(debtFile);
                if (scanner.hasNextInt()) {
                    int debtValue = scanner.nextInt();
                    startingPercent = baseEnergy - debtValue;
                }
                scanner.close();
                // after we read the stored debt we remove the file so the next launch starts clean and if delete fails we blank the file instead
                boolean wasDeleted = debtFile.delete();

                if (wasDeleted == false) {
                // clear file contents when delete fails so the old debt value cannot be applied twice
                    try (PrintWriter resetWriter = new PrintWriter(debtFile)) {
                        resetWriter.print("");
                    }
                }
            }
        } catch (Exception e) {
            System.out.println("File Error");
        }

        initializePools(startingPercent);
    }
    
    // same as user constructor but fixes chronotype to early bird and starts every pool at max battery energy
    public Battery() {
        this.chronotype = "EARLY_BIRD";
        initializePools(Constants.MAX_BATTERY_ENERGY);
    }

    // forces any percent into the legal band from zero through max battery energy so arithmetic never leaves corrupt values in the pools
    private int clampPercent(int value) {
            if (value < 0) {
                return 0;
            } 
            if (value > Constants.MAX_BATTERY_ENERGY) {
                return Constants.MAX_BATTERY_ENERGY;
            }
        return value;
    }
    // copies one percent value into all three pools after clamping so deep routine and reserve stay aligned at day start
    private void initializePools(int percent) {
        int clamped = clampPercent(percent);
        this.deepWorkPool = clamped;
        this.routinePool = clamped;
        this.reservedBuffer = clamped;
    }
    
    // exposes deep work pool for user interface checks
    public int getFocusPool() {
        return deepWorkPool;
    }
    
    // exposes routine pool remaining for user interface checks
    public int getRoutineRemaining() {
        return routinePool;
    }
    
    // returns the reserve buffer which is treated as overall battery percent for the day
    public int getBatteryPercent() {
        return reservedBuffer;
    }
    
    // subtracts remaining deep work from max battery energy so the caller sees how many points were spent not how many remain
    public int getDeepWorkUsed() {
        return Constants.MAX_BATTERY_ENERGY - deepWorkPool;
    }
    
    // same subtraction idea for routine so used energy is max minus what routine pool still holds
    public int getRoutineUsed() {
        return Constants.MAX_BATTERY_ENERGY - routinePool;
    }
    
    // subtracts amount from deep work then subtracts the same amount from reserve and each subtraction passes through clamp to stay inside range
    public void drainDeepWork(int amount) {
        this.deepWorkPool = clampPercent(this.deepWorkPool - amount);
        this.reservedBuffer = clampPercent(this.reservedBuffer - amount);
    }
    
    // subtracts amount from routine pool and from reserve with the same clamp safety as deep work drain
    public void drainRoutine(int amount) {
        this.routinePool = clampPercent(this.routinePool - amount);
        this.reservedBuffer = clampPercent(this.reservedBuffer - amount);
    }
    
    // adds amount to deep work only inside clamp limits so partial recovery never overshoots max
    public void rechargeDeepWork(int amount) {
        this.deepWorkPool = clampPercent(this.deepWorkPool + amount);
    }
    
    // adds amount to routine pool with the same clamp rule as deep recharge
    public void rechargeRoutine(int amount) {
        this.routinePool = clampPercent(this.routinePool + amount);
    }

    // adds rest recovery to both pools then adds the same amount to reserve so all three numbers move together after a rest block
    public void rechargeFromRest(int amount) {
        rechargeDeepWork(amount);
        rechargeRoutine(amount);
        this.reservedBuffer = clampPercent(this.reservedBuffer + amount);
    }
    
    // compares remaining pool minus planned cost to zero for deep and routine while rest always returns true because rest never spends pools
    public boolean canAddTask(String taskCategory, int energyCost) {
        if (taskCategory.equalsIgnoreCase("DEEP_WORK")) {  
            return (deepWorkPool - energyCost) >= 0;
        } else if (taskCategory.equalsIgnoreCase("ROUTINE")) {  
            return (routinePool - energyCost) >= 0;
        } else if (taskCategory.equalsIgnoreCase("REST")) { 
            return true;
        }
        return false;
    }
    
public void resetBattery() {
    int resetValue;
    
    if (this.chronotype.equalsIgnoreCase("NIGHT_OWL")) {
        resetValue = Constants.NIGHT_OWL_START_LEVEL;
    } else {
        resetValue = Constants.MAX_BATTERY_ENERGY;
    }

    initializePools(resetValue);
}
    
    // walks fatigue percentage through deep pool then routine then reserve using min so we never take more than each slice holds and clamp keeps totals legal
    public void applyBrainDebt(int fatiguePercentage) {
        int deduction = Math.max(0, fatiguePercentage);
        int deepDeduction = Math.min(deepWorkPool, deduction);
        deepWorkPool = clampPercent(deepWorkPool - deepDeduction);
        deduction -= deepDeduction;

        int routineDeduction = Math.min(routinePool, deduction);
        routinePool = clampPercent(routinePool - routineDeduction);
        deduction -= routineDeduction;

        reservedBuffer = clampPercent(reservedBuffer - deduction);
    }
    
    // compares total reserve percent to emergency level constant so the user interface can lock heavy work when almost empty
    public boolean isEmergencyMode() {
        return getBatteryPercent() < Constants.EMERGENCY_BATTERY_LEVEL;
    }
    
    // uses the same threshold as emergency mode because critical and emergency share one low reserve definition in this build
    public boolean isCritical() {
        return getBatteryPercent() < Constants.EMERGENCY_BATTERY_LEVEL;
    }
    
    // reads used portions via getters then flags burnout when either used value reaches burnout threshold meaning that pool is mostly depleted
    public boolean hasBurnoutRisk() {
        int deepWorkUsed = getDeepWorkUsed();
        int routineUsed = getRoutineUsed();
        
        if (deepWorkUsed >= Constants.BURNOUT_THRESHOLD) {
            return true;
        }
        if (routineUsed >= Constants.BURNOUT_THRESHOLD) {
            return true;
        }
        return false;
    }
    
    // builds a readable dump of all pool fields for debugging without changing any stored numbers
    @Override
    public String toString() {
        return "Battery{" +
                "deepWorkPool=" + deepWorkPool +
                ", routinePool=" + routinePool +
                ", reservedBuffer=" + reservedBuffer +
                ", totalBattery=" + getBatteryPercent() +
                '}';
    }
}
