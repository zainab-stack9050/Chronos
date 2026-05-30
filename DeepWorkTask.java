package models;
import java.util.*;
// deep work variant of task uses full one times intensity rounding rule for quick energy previews
public class DeepWorkTask extends Task {

    // multiplier keeps the formula parallel to other task types even though value is one
    private static final double MULTIPLIER = 1.0;

    // passes the fixed deep work category label up to the abstract task constructor with caller supplied scheduling data
    public DeepWorkTask(String taskId, String name, String description,
                    int duration, int intensity, Date dueDate, boolean isRecurring) {
    super(taskId, name, description, duration, intensity, "DEEP_WORK", dueDate, isRecurring);
}

    // multiplies intensity by multiplier then rounds to int so longer planning views can show a simple point cost
    @Override
    public int calculateEnergyImpact() {
        return (int) Math.round(getIntensity() * MULTIPLIER);
    }

    // exposes the multiplier constant for teaching demos or tests
    public double getMultiplier() { return MULTIPLIER; }

    @Override
    public String toString() {
        return "DeepWorkTask{name='" + getName() +
               "', intensity=" + getIntensity() +
               ", drain=" + calculateEnergyImpact() + "pts}";
    }
}
