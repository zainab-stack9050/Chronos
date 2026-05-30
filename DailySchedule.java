package scheduler;

import models.Task;
import battery.Battery;
import battery.BatteryCalculator;
import scheduler.TaskManager;
import scheduler.RecurringTaskHandler;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

// bundles one calendar date with the shared battery and task manager so add remove and edit paths can all trigger the same replay based battery sync
public class DailySchedule {

    // calendar day this wrapper represents plus the live battery reference injected at construction
    private Date date;
    private Battery currentBattery;

    // collaborators used for recurring expansion and list mutations without constructing new managers here
    private TaskManager taskManager;
    private RecurringTaskHandler recurringTaskHandler;

    // stores collaborators loads recurring instances for the same date object then recalculates battery if anything was injected
    public DailySchedule(Date date, Battery battery,
                         TaskManager taskManager,
                         RecurringTaskHandler recurringTaskHandler) {
        this.date = date;
        this.currentBattery = battery;
        this.taskManager = taskManager;
        this.recurringTaskHandler = recurringTaskHandler;

        loadRecurringTasksForToday();
    }

    // checks can add against live energy impact then pushes into manager list and replays calculator so pools match entire schedule
    public boolean addTask(Task task) {
        if (!currentBattery.canAddTask(task.getCategory(), task.calculateEnergyImpact())) {
            System.out.println("[DailySchedule] Cannot add task '" + task.getName()
                    + "': insufficient battery capacity.");
            return false;
        }

        taskManager.getAllTasks().add(task);
        recalculateBattery();

        System.out.println("[DailySchedule] Task added: " + task.getName());
        return true;
    }

    // finds id forwards delete to manager then replays battery so removal restores energy correctly
    public boolean removeTask(String taskId) {
        Task target = findTaskById(taskId);

        if (target == null) {
            System.out.println("[DailySchedule] Task not found with ID: " + taskId);
            return false;
        }

        taskManager.deleteTask(taskId);
        recalculateBattery();

        System.out.println("[DailySchedule] Task removed: " + target.getName());
        return true;
    }

    // updates scalar fields on the stored object then replays battery when update path returns true
    public boolean editTask(String taskId, Task newTask) {
        boolean updated = taskManager.updateTask(taskId, newTask.getName(), newTask.getDescription(),
                newTask.getDuration(), newTask.getIntensity());
        
        if (updated) {
            recalculateBattery();
            System.out.println("[DailySchedule] Task updated: " + newTask.getName());
            return true;
        } else {
            System.out.println("[DailySchedule] Edit failed – task not found: " + taskId);
            return false;
        }
    }

    // delegates filtering straight to the manager copy method
    public List<Task> getTasksByCategory(String category) {
        return taskManager.getTasksByCategory(category);
    }

    // builds ascii table layout with task rows then appends a battery used line computed as max scale minus remaining reserve percent
    public String getScheduleForDisplay() {
        List<Task> tasks = taskManager.getAllTasks();
        if (tasks.isEmpty()) {
            return "No tasks scheduled for today.";
        }

        StringBuilder sb = new StringBuilder();
        sb.append("=== Schedule for ").append(date.toString()).append(" ===\n");
        sb.append(String.format("%-5s %-30s %-12s %-10s %-12s%n",
                "#", "Task Name", "Category", "Duration", "Intensity"));
        sb.append("-".repeat(72)).append("\n");

        for (int i = 0; i < tasks.size(); i++) {
            Task t = tasks.get(i);
            sb.append(String.format("%-5d %-30s %-12s %-10d %-12d%n",
                    i + 1,
                    t.getName(),
                    t.getCategory(),
                    t.getDuration(),
                    t.getIntensity()));
        }

        sb.append("-".repeat(72)).append("\n");
        sb.append("Total tasks: ").append(tasks.size()).append("\n");
        sb.append("Battery used: ")
          .append(100 - currentBattery.getBatteryPercent())
          .append("%\n");

        return sb.toString();
    }

    // exposes live list handle for callers that mutate under the same contract as this class
    public List<Task> getAllTasks() {
        return taskManager.getAllTasks();
    }

    public Date getDate() {
        return date;
    }

    public Battery getCurrentBattery() {
        return currentBattery;
    }

    // calls battery calculator replay with every task currently stored so any structural change can refresh pools from a clean reset inside that helper
    void recalculateBattery() {
        BatteryCalculator.updateBatteryFromTasks(currentBattery, taskManager.getAllTasks());
    }

    // pulls generated recurring rows into the manager then triggers replay only when list was not empty
    private void loadRecurringTasksForToday() {
        List<Task> recurringToday = recurringTaskHandler.generateTasksForToday();
        for (Task t : recurringToday) {
            taskManager.getAllTasks().add(t);
        }
        if (!recurringToday.isEmpty()) {
            recalculateBattery();
        }
    }

    // simple id lookup through manager indirection
    private Task findTaskById(String taskId) {
        return taskManager.getTaskById(taskId);
    }

    // scans array list index for matching id string and returns negative one when nothing matches
    private int findTaskIndexById(String taskId) {
        List<Task> tasks = taskManager.getAllTasks();
        for (int i = 0; i < tasks.size(); i++) {
            if (tasks.get(i).getTaskId().equals(taskId)) {
                return i;
            }
        }
        return -1;
    }
}
