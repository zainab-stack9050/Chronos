package models;
import java.util.Date;
// shared task shell that hides fields behind accessors and forces each concrete task type to supply its own energy math
public abstract class Task {

    // internal identity and text fields plus scheduling numbers hidden from direct outside writes
    private String  taskId;
    private String  name;
    private String  description;
    // length of the block measured in minutes for later hour fraction math
    private int     duration;
    // effort score from one through ten used inside subclass energy formulas
    private int     intensity;
    // label that picks deep work routine or rest behavior in factories and calculators
    private String  category;
    private boolean isRecurring;
    private boolean isCompleted;

    // calendar target for the task when the app tracks deadlines
    private Date dueDate;

    public Task(String taskId, String name, String description,
            int duration, int intensity, String category,
            Date dueDate, boolean isRecurring) {
            this.taskId      = taskId;
            this.name        = name;
            this.description = description;
            this.duration    = duration;
             setIntensity(intensity);
            this.category    = category;
            this.dueDate     = dueDate;
            this.isRecurring = isRecurring;
             this.isCompleted = false;
}

    // exposes the due date reference for views that sort or filter by deadline
    public Date getDueDate() { return dueDate; }

    // each concrete class implements its own energy rule so deep routine and rest stay polymorphic behind one call site
    public abstract int calculateEnergyImpact();

    // read only accessors for core fields used across gui and scheduler layers
    public String  getTaskId()      { return taskId; }
    public String  getName()        { return name; }
    public String  getDescription() { return description; }
    public int     getDuration()    { return duration; }
    public int     getIntensity()   { return intensity; }
    public String  getCategory()    { return category; }
    public boolean isRecurring()    { return isRecurring; }
    public boolean isCompleted()    { return isCompleted; }

    // controlled mutators that respect validation rules where needed
    public void setName(String name)               { this.name        = name; }
    public void setDescription(String description) { this.description = description; }
    public void setDuration(int duration)          { this.duration    = duration; }
    public void setRecurring(boolean recurring)    { this.isRecurring = recurring; }

    public void setIntensity(int intensity) {
        if (intensity < 1 || intensity > 10) {
            // out of range values snap to five so energy math always sees a sane midpoint
            System.out.println("Warning: Intensity must be 1-10. Setting to 5.");
            this.intensity = 5;
        } else {
            this.intensity = intensity;
        }
    }

    // marks completion flag and prints a console trace for quick manual testing
    public void markComplete() {
        this.isCompleted = true;
        System.out.println("Task '" + name + "' marked as completed.");
    }

    // builds a single line human readable summary pulling live energy impact from the subclass implementation
    public String getTaskSummary() {
        return "[" + category + "] " + name +
               " | Duration: " + duration + " min" +
               " | Intensity: " + intensity + "/10" +
               " | Energy Impact: " + calculateEnergyImpact() + "pts" +
               " | Done: " + isCompleted;
    }

    @Override
    public String toString() {
        return "Task{id='" + taskId + "', name='" + name +
               "', category='" + category + "', intensity=" + intensity + "}";
    }
}
