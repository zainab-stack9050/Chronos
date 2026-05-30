package scheduler;

import models.Task;
import models.DeepWorkTask;
import models.RoutineTask;
import models.RestTask;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

// stores recurring templates and materializes fresh task instances per day so completion on one day never mutates another days row
public class RecurringTaskHandler {

    // immutable style data holder for template fields plus skip list for iso date strings
    public static class RecurringTemplate {
        private final String templateId;
        private final String name;
        private final String description;
        private final int duration;
        private final int intensity;
        private final String category;
        private final String frequency;
        private final List<String> skippedDates;

        public RecurringTemplate(String name, String description,
                                  int duration, int intensity,
                                  String category, String frequency) {
            this.templateId   = UUID.randomUUID().toString().substring(0, 8);
            this.name         = name;
            this.description  = description;
            this.duration     = duration;
            this.intensity    = intensity;
            this.category     = category;
            this.frequency    = frequency;
            this.skippedDates = new ArrayList<>();
        }

        public String getTemplateId()  { return templateId; }
        public String getName()        { return name; }
        public String getDescription() { return description; }
        public int    getDuration()    { return duration; }
        public int    getIntensity()   { return intensity; }
        public String getCategory()    { return category; }
        public String getFrequency()   { return frequency; }

        public void   addSkippedDate(String isoDate) { skippedDates.add(isoDate); }
        public boolean isSkippedOn(String isoDate)   { return skippedDates.contains(isoDate); }

        @Override
        public String toString() {
            return String.format("[%s] %s | %s | every %s | %d min | intensity %d",
                    templateId, name, category, frequency, duration, intensity);
        }
    }

    // hash map from template id to live template object
    private final Map<String, RecurringTemplate> templates;

    // optional manager reference reserved for future registration paths
    private final TaskManager taskManager;

    public RecurringTaskHandler(TaskManager taskManager) {
        this.taskManager = taskManager;
        this.templates   = new HashMap<>();
    }

    // wraps constructor for template then stores in map keyed by generated id and logs creation
    public String createRecurringTask(String name, String description,
                                       int duration, int intensity,
                                       String category, String frequency) {
        RecurringTemplate template = new RecurringTemplate(
                name, description, duration, intensity, category, frequency);
        templates.put(template.getTemplateId(), template);
        System.out.println("[RecurringTaskHandler] Created recurring template: " + template);
        return template.getTemplateId();
    }

    // loops templates checks skip list consults frequency helper then builds concrete tasks with ids tied to todays iso string
    public List<Task> generateTasksForToday() {
        List<Task> todayTasks = new ArrayList<>();
        String todayISO = getTodayISO();
        int dayOfWeek   = getDayOfWeek();

        for (RecurringTemplate tmpl : templates.values()) {
            if (tmpl.isSkippedOn(todayISO)) {
                System.out.println("[RecurringTaskHandler] Skipping '" + tmpl.getName()
                        + "' – exception for " + todayISO);
                continue;
            }

            if (shouldRunToday(tmpl.getFrequency(), dayOfWeek)) {
                Task instance = instantiateTask(tmpl);
                todayTasks.add(instance);
                System.out.println("[RecurringTaskHandler] Generated instance: "
                        + instance.getName() + " [" + instance.getTaskId() + "]");
            }
        }

        return todayTasks;
    }

    // records iso skip token on matching template when id exists
    public boolean markRecurrenceException(String templateId, String isoDate) {
        RecurringTemplate tmpl = templates.get(templateId);
        if (tmpl == null) {
            System.out.println("[RecurringTaskHandler] Template not found: " + templateId);
            return false;
        }
        tmpl.addSkippedDate(isoDate);
        System.out.println("[RecurringTaskHandler] Exception added for '"
                + tmpl.getName() + "' on " + isoDate);
        return true;
    }

    // rebuilds template with selective overrides then copies skip strings onto new object and replaces map entry under same id
    public boolean updateRecurringTask(String templateId,
                                        String newName,
                                        int newDuration,
                                        int newIntensity,
                                        String newFrequency) {
        RecurringTemplate old = templates.get(templateId);
        if (old == null) {
            System.out.println("[RecurringTaskHandler] Update failed – template not found: "
                    + templateId);
            return false;
        }

        RecurringTemplate updated = new RecurringTemplate(
                newName      != null ? newName      : old.getName(),
                old.getDescription(),
                newDuration  != -1   ? newDuration  : old.getDuration(),
                newIntensity != -1   ? newIntensity : old.getIntensity(),
                old.getCategory(),
                newFrequency != null ? newFrequency : old.getFrequency()
        );

        for (String skipped : old.skippedDates) {
            updated.addSkippedDate(skipped);
        }

        templates.put(templateId, updated);
        System.out.println("[RecurringTaskHandler] Template updated: " + updated);
        return true;
    }

    // removes template from map when present and logs either success or miss
    public boolean deleteRecurringTask(String templateId) {
        if (templates.remove(templateId) != null) {
            System.out.println("[RecurringTaskHandler] Template deleted: " + templateId);
            return true;
        }
        System.out.println("[RecurringTaskHandler] Delete failed – not found: " + templateId);
        return false;
    }

    // copies values collection into a new list so callers cannot mutate internal map through returned reference alone
    public List<RecurringTemplate> getRecurringTasks() {
        return new ArrayList<>(templates.values());
    }

    // chooses concrete java task class from template category and gives each instance a unique id suffix using todays iso token
    private Task instantiateTask(RecurringTemplate tmpl) {
        String uniqueId = tmpl.getTemplateId() + "-" + getTodayISO();
        switch (tmpl.getCategory().toUpperCase()) {
            case "DEEP":
                return new DeepWorkTask(
                        uniqueId,
                        tmpl.getName() + " (recurring)",
                        tmpl.getDescription(),
                        tmpl.getDuration(),
                        tmpl.getIntensity(),
                        new Date(),
                        true
                );
            case "REST":
                return new RestTask(
                        uniqueId,
                        tmpl.getName() + " (recurring)",
                        tmpl.getDescription(),
                        tmpl.getDuration(),
                        tmpl.getIntensity(),
                        new Date(),
                        true
                );
            default:
                return new RoutineTask(
                        uniqueId,
                        tmpl.getName() + " (recurring)",
                        tmpl.getDescription(),
                        tmpl.getDuration(),
                        tmpl.getIntensity(),
                        new Date(),
                        true
                );
        }
    }

    // maps textual frequency to simple weekday integer rules where weekdays are one through five and weekend means six or seven
    private boolean shouldRunToday(String frequency, int dayOfWeek) {
        switch (frequency.toUpperCase()) {
            case "DAILY":    return true;
            case "WEEKDAYS": return dayOfWeek <= 5;
            case "WEEKENDS": return dayOfWeek >= 6;
            default:
                System.out.println("[RecurringTaskHandler] Unknown frequency: " + frequency
                        + " — defaulting to DAILY.");
                return true;
        }
    }

    // reads deprecated day field where zero means sunday and six means saturday then converts to iso style monday equals one through sunday equals seven
    @SuppressWarnings("deprecation")
    private int getDayOfWeek() {
        int raw = new Date().getDay();
        return (raw == 0) ? 7 : raw;
    }

    // builds yyyy mm dd text from deprecated date getters used here for lightweight formatting without java time migration
    @SuppressWarnings("deprecation")
    private String getTodayISO() {
        Date now = new Date();
        return String.format("%04d-%02d-%02d",
                1900 + now.getYear(),
                1 + now.getMonth(),
                now.getDate());
    }
}
