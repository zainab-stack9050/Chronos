package battery;

import models.Task;
import models.User;
import utils.Constants;
import java.time.LocalTime;
import java.util.List;

// central place for turning tasks and users into integer energy deltas and for replaying a whole list against a battery instance
public class BatteryCalculator {

    // scales deep work drain inside the hour times intensity formula so long hard blocks cost more points than short soft ones
    private static final double MULTIPLIER_DEEP_WORK = 20.0;
    // scales routine drain with the same hour and intensity structure but at half the steepness of deep work
    private static final double MULTIPLIER_ROUTINE = 10.0;
    // points of recovery added per hour of rest duration before rounding and sign flip
    private static final double REST_RECOVERY_PER_HOUR = 15.0;

    // rest branch multiplies minutes over sixty by rest recovery per hour then negates so callers treat recharge as opposite of drain
    // non rest branch picks multiplier by category then multiplies hour fraction intensity fraction and multiplier then rounds to int
    public static int calculateEnergyDrain(Task task, User user) {
        int duration = task.getDuration();
        int intensity = task.getIntensity();
        String category = task.getCategory();
        
        if (category.equalsIgnoreCase("REST")) {
            double recovery = (duration / 60.0) * REST_RECOVERY_PER_HOUR;
            return -(int) Math.round(recovery);
        }

        double multiplier = category.equalsIgnoreCase("DEEP_WORK")
                ? MULTIPLIER_DEEP_WORK
                : category.equalsIgnoreCase("ROUTINE")
                    ? MULTIPLIER_ROUTINE
                    : 0.0;
        double drain = (duration / 60.0) * (intensity / 5.0) * multiplier;
        return (int) Math.round(drain);
    }
    
    // null user means neutral factor one and early bird pays double after eight pm while night owl pays double before four pm local time otherwise factor stays at one
    public static double calculateChronoPenalty(User user) {
        if (user == null) return 1.0;
        
        LocalTime now = LocalTime.now();
        String chronotype = user.getChronotype();
        
        if ("EARLY_BIRD".equalsIgnoreCase(chronotype)) {
            // late evening window triggers the higher drain multiplier for morning people
            if (now.isAfter(LocalTime.of(20, 0))) {
                return 2.0;
            }
        } else if ("NIGHT_OWL".equalsIgnoreCase(chronotype)) {
            // early afternoon window triggers the same multiplier idea for night oriented users
            if (now.isBefore(LocalTime.of(16, 0))) {
                return 2.0;
            }
        }
        
        return 1.0;
    }

    // resets battery to chronotype baseline then walks every task in order applying signed energy impact through drain or recharge helpers so the final pools equal sum of contributions
    public static void updateBatteryFromTasks(Battery battery, List<Task> tasks, User user) {
        // fresh baseline before replay so partial edits do not stack on stale totals
        battery.resetBattery();
        
        // each pass recomputes impact from the task row then routes deep to drain deep routine to drain routine and rest to recharge all pools with absolute value of negative impact
        for (Task task : tasks) {
            int energyImpact = calculateEnergyDrain(task, user);
            String category = task.getCategory();
            
            if (category.equalsIgnoreCase("DEEP_WORK")) {
                battery.drainDeepWork(energyImpact);
                
            } else if (category.equalsIgnoreCase("ROUTINE")) {
                battery.drainRoutine(energyImpact);
                
            } else if (category.equalsIgnoreCase("REST")) {
                int restoreAmount = Math.abs(energyImpact);
                battery.rechargeFromRest(restoreAmount);
            }
        }
    }

    // forwards to full method with null user so chronotype multiplier stays at default one when caller has no profile handy
    public static void updateBatteryFromTasks(Battery battery, List<Task> tasks) {
        updateBatteryFromTasks(battery, tasks, null);
    }

    // sums positive drains for every deep work row using the same energy helper as the replay path
    public static int calculateDeepWorkUsage(List<Task> tasks, User user) {
        int totalUsage = 0;
        for (Task task : tasks) {
            if (task.getCategory().equalsIgnoreCase("DEEP_WORK")) {
                totalUsage += calculateEnergyDrain(task, user);
            }
        }
        return totalUsage;
    }

    // overload that passes null user for neutral chronotype scaling during the sum
    public static int calculateDeepWorkUsage(List<Task> tasks) {
        return calculateDeepWorkUsage(tasks, null);
    }

    // sums drains for routine rows only with identical helper calls as deep version
    public static int calculateRoutineUsage(List<Task> tasks, User user) {
        int totalUsage = 0;
        for (Task task : tasks) {
            if (task.getCategory().equalsIgnoreCase("ROUTINE")) {
                totalUsage += calculateEnergyDrain(task, user);
            }
        }
        return totalUsage;
    }

    // overload with null user for callers without a user instance
    public static int calculateRoutineUsage(List<Task> tasks) {
        return calculateRoutineUsage(tasks, null);
    }

    // sums absolute recovery for rest rows because rest helper returns negative numbers but statistics want positive totals
    public static int calculateRestUsage(List<Task> tasks, User user) {
        int totalRestore = 0;
        for (Task task : tasks) {
            if (task.getCategory().equalsIgnoreCase("REST")) {
                totalRestore += Math.abs(calculateEnergyDrain(task, user));
            }
        }
        return totalRestore;
    }

    // overload with null user for rest sums without profile
    public static int calculateRestUsage(List<Task> tasks) {
        return calculateRestUsage(tasks, null);
    }

    // thin wrapper delegating burnout detection to battery own risk method
    public static boolean checkBurnoutRisk(Battery battery) {
        return battery.hasBurnoutRisk();
    }

    // when two consecutive deep work tasks appear multiply second impact by context switch constant and round otherwise return zero penalty
    public static int applyContextSwitchPenalty(Task task1, Task task2) {
        int penalty = 0;
        
        if (task1.getCategory().equalsIgnoreCase("DEEP_WORK") && 
            task2.getCategory().equalsIgnoreCase("DEEP_WORK")) {
            
            penalty = (int) Math.round(task2.calculateEnergyImpact() * 
                      Constants.CONTEXT_SWITCH_PENALTY);
        }
        
        return penalty;
    }
}
