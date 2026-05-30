package models;
import java.util.*;
// routine variant scales intensity down before rounding so each routine block costs half the point preview of a same intensity deep block
public class RoutineTask extends Task {

    // fractional weight applied to intensity in the impact line below
    private static final double MULTIPLIER = 0.5;

    // registers routine category with the parent task storage
    public RoutineTask(String taskId, String name, String description,
                   int duration, int intensity, Date dueDate, boolean isRecurring) {
    super(taskId, name, description, duration, intensity, "ROUTINE", dueDate, isRecurring);
}

    // rounds intensity times zero point five so low intensity admin work shows small whole numbers
    @Override
    public int calculateEnergyImpact() {
        return (int) Math.round(getIntensity() * MULTIPLIER);
    }

    // returns the half weight constant for inspection
    public double getMultiplier() { return MULTIPLIER; }

    @Override
    public String toString() {
        return "RoutineTask{name='" + getName() +
               "', intensity=" + getIntensity() +
               ", drain=" + calculateEnergyImpact() + "pts}";
    }
}
