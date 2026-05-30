package models;

import java.util.Date;

public class TaskFactory {
    public static Task buildTask(String taskId, String name, String description,
                                int duration, int intensity, String category,
                                Date dueDate, boolean isRecurring) {
        switch (category.toUpperCase()) {
            case "DEEP":
                return new DeepWorkTask(taskId, name, description, duration, intensity, new Date(), false);
            case "REST":
                return new RestTask(taskId, name, description,
                        duration, intensity, dueDate, isRecurring);
            // any label that is not deep or rest becomes a routine task so callers can pass routine or unknown routine spellings safely
            default:
                return new RoutineTask(taskId, name, description,
                        duration, intensity, dueDate, isRecurring);
        }
    }
}
