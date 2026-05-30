package models;
import java.util.*;
// rest variant reports negative impact so battery code can treat sign as direction while absolute value feeds recharge totals
public class RestTask extends Task {

    // negative weight turns intensity into a restorative magnitude before rounding
    private static final double MULTIPLIER = -1.0;

    // wires rest category into the parent constructor
    public RestTask(String taskId, String name, String description,
                int duration, int intensity, Date dueDate, boolean isRecurring) {
    super(taskId, name, description, duration, intensity, "REST", dueDate, isRecurring);
}

    // multiplies intensity by negative one then rounds so callers subtract less drain or add energy depending on how they interpret sign
    @Override
    public int calculateEnergyImpact() {
        return (int) Math.round(getIntensity() * MULTIPLIER);
    }

    // exposes negative multiplier for symmetry with other task types
    public double getMultiplier() { return MULTIPLIER; }

    @Override
    public String toString() {
        return "RestTask{name='" + getName() +
               "', intensity=" + getIntensity() +
               ", restores=" + Math.abs(calculateEnergyImpact()) + "pts}";
    }
}
