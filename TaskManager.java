package scheduler;

import models.Task;
import models.DeepWorkTask;
import models.RoutineTask;
import models.RestTask;
import java.util.*;

// owns the in memory task list id counters and optional context tax hooks used when the gui adds deep work after other categories
public class TaskManager {

    // backing list plus simple counters for readable ids and a flag that blocks edits after lock plus last category for tax logic
    private List<Task> taskList;
    private int deepWorkIdCounter;
    private int routineIdCounter;
    private int restIdCounter;
    private String     lastTaskCategory;
    private boolean isLockedForToday;
    // reserved fraction for future automatic tax math on context switches
    private static final double CONTEXT_SWITCH_TAX = 0.10;
    // flat point chunk removed from pools when tax fires and half chunk also comes from routine side in the current implementation
    private static final int BATTERY_TAX_AMOUNT = 10;
    
    // prepares empty list resets counters clears tracking fields and leaves lock false until another layer toggles it
    public TaskManager() {
        this.taskList  = new ArrayList<>();
        this.deepWorkIdCounter = 1;
        this.routineIdCounter = 1;
        this.restIdCounter = 1;
        this.lastTaskCategory = null;
        this.isLockedForToday = false;
    }
    
    // exposes last recorded category for diagnostics or gui hints
    public String getLastTaskCategory() {
        return lastTaskCategory;
    }
    
    // returns false unless new work is deep and previous category existed and was not deep then drains fixed deep points and half that from routine when battery reference is present
    public boolean applyContextSwitchTax(String newCategory, battery.Battery battery) {
        if (!"DEEP_WORK".equalsIgnoreCase(newCategory)) {
            return false;
        }
        
        if (lastTaskCategory == null || "DEEP_WORK".equalsIgnoreCase(lastTaskCategory)) {
            return false;
        }
        
        if (battery != null) {
            battery.drainDeepWork(BATTERY_TAX_AMOUNT);
            battery.drainRoutine(BATTERY_TAX_AMOUNT / 2);
            System.out.println("Context-switching tax applied: -" + BATTERY_TAX_AMOUNT + " energy points");
            return true;
        }
        
        return false;
    }
    
    // writes through the last category field whenever a new task is appended
    private void updateLastTaskCategory(String category) {
        this.lastTaskCategory = category;
    }

    // builds a deep task with generated id validates inputs respects lock then records category and prints a trace line
    public Task createDeepWorkTask(String name, String description,
                           int duration, int intensity) {
if (isLockedForToday) return null;
if (!isValidInput(name, duration, intensity)) return null;

String id   = generateId("DW");
Task   task = new DeepWorkTask(id, name, description, duration, intensity, new Date(), false);
taskList.add(task);
updateLastTaskCategory("DEEP_WORK");
System.out.println("Task created: " + task.getTaskSummary());
return task;
}
    // same pattern as deep creation but uses routine id prefix and routine class
    public Task createRoutineTask(String name, String description,
                              int duration, int intensity) {
    if (isLockedForToday) return null;
    if (!isValidInput(name, duration, intensity)) return null;

    String id   = generateId("RT");
    Task   task = new RoutineTask(id, name, description, duration, intensity, new Date(), false);
    taskList.add(task);
    updateLastTaskCategory("ROUTINE");
    System.out.println("Task created: " + task.getTaskSummary());
    return task;
}
    // same pattern for rest with rest prefix and rest class
    public Task createRestTask(String name, String description,
                           int duration, int intensity) {
    if (isLockedForToday) return null;
    if (!isValidInput(name, duration, intensity)) return null;

    String id   = generateId("RS");
    Task   task = new RestTask(id, name, description, duration, intensity, new Date(), false);
    taskList.add(task);
    updateLastTaskCategory("REST");
    System.out.println("Task created: " + task.getTaskSummary());
    return task;
}

    // legacy hook kept for compatibility and only prints a message because removal logic lives elsewhere now
    public void activateEmergencyMode() {
        System.out.println("Emergency Mode hook called (no automatic task removal).");
    }

    // prints deactivation trace so logs mirror activation side
    public void deactivateEmergencyMode() {
        System.out.println("Emergency Mode deactivated.");
    }

    // scans ids linearly and returns first match or null after logging miss
    public Task getTaskById(String taskId) {
        for (Task t : taskList) {
            if (t.getTaskId().equals(taskId)) {
                return t;
            }
        }
        System.out.println("Task not found: " + taskId);
        return null;
    }

    // wraps internal list in a new array list so callers cannot remove items without going through api methods
    public List<Task> getAllTasks() {
        return new ArrayList<>(taskList);
    }

    // filters by case insensitive category match into a fresh list
    public List<Task> getTasksByCategory(String category) {
        List<Task> filtered = new ArrayList<>();
        for (Task t : taskList) {
            if (t.getCategory().equalsIgnoreCase(category)) {
                filtered.add(t);
            }
        }
        return filtered;
    }

    // collects tasks whose completion flag is still false
    public List<Task> getPendingTasks() {
        List<Task> pending = new ArrayList<>();
        for (Task t : taskList) {
            if (!t.isCompleted()) {
                pending.add(t);
            }
        }
        return pending;
    }

    // finds task then mutates allowed scalar fields and prints updated summary when any setter runs
    public boolean updateTask(String taskId, String newName, String newDescription,
                              int newDuration, int newIntensity) {
        Task task = getTaskById(taskId);
        if (task == null) return false;

        if (newName != null && !newName.trim().isEmpty())      task.setName(newName);
        if (newDescription != null)                            task.setDescription(newDescription);
        if (newDuration > 0)                                   task.setDuration(newDuration);
        if (newIntensity >= 1 && newIntensity <= 10)           task.setIntensity(newIntensity);

        System.out.println("Task updated: " + task.getTaskSummary());
        return true;
    }

    // locates task then calls mark complete on the model object
    public boolean markTaskComplete(String taskId) {
        Task task = getTaskById(taskId);
        if (task == null) return false;
        task.markComplete();
        return true;
    }

    // removes by object identity after lookup and prints confirmation
    public boolean deleteTask(String taskId) {
        Task task = getTaskById(taskId);
        if (task == null) return false;
        taskList.remove(task);
        System.out.println("Task deleted: '" + task.getName() + "' (ID: " + taskId + ")");
        return true;
    }

    // empties internal list and logs the reset
    public void clearAllTasks() {
        taskList.clear();
        System.out.println("All tasks cleared.");
    }

    // prints numbered summaries for every task or a friendly empty message
    public void displayAllTasks() {
        if (taskList.isEmpty()) {
            System.out.println("No tasks in the list.");
            return;
        }
        System.out.println("\n=== Task List (" + taskList.size() + " tasks) ===");
        for (Task t : taskList) {
            System.out.println("  " + t.getTaskSummary());
        }
        System.out.println();
    }

    // returns list size for quick stats
    public int getTaskCount() { return taskList.size(); }

    public void setLockedForToday(boolean lockedForToday) {
        this.isLockedForToday = lockedForToday;
    }

    public boolean isLockedForToday() {
        return isLockedForToday;
    }

    // formats ids with prefix and zero padded counters that increment per type
    private String generateId(String prefix) {
        switch (prefix) {
            case "DW":
                return prefix + String.format("%02d", deepWorkIdCounter++);
            case "RT":
                return prefix + String.format("%02d", routineIdCounter++);
            case "RS":
                return prefix + String.format("%02d", restIdCounter++);
            default:
                return prefix + String.format("%02d", deepWorkIdCounter + routineIdCounter + restIdCounter);
        }
    }

    // validates name non empty duration positive intensity inside inclusive one to ten window
    private boolean isValidInput(String name, int duration, int intensity) {
        if (name == null || name.trim().isEmpty()) {
            System.out.println("Error: Task name cannot be empty.");
            return false;
        }
        if (duration <= 0) {
            System.out.println("Error: Duration must be positive.");
            return false;
        }
        if (intensity < 1 || intensity > 10) {
            System.out.println("Error: Intensity must be between 1 and 10.");
            return false;
        }
        return true;
    }
}
