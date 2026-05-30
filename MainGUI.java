import battery.Battery;
import models.User;
import models.UserProfile;
import scheduler.TaskManager;
import ui.ChronosGUI;
import ui.UserSetupDialog;

import javax.swing.*;

// application entry class that wires look and feel loads the user file builds battery and task manager then shows the main window
public class MainGUI {

    public static void main(String[] args) {

        // selects swing cross platform skin so layout matches across operating systems before any widgets appear
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception e) {
            e.printStackTrace();
        }

        SwingUtilities.invokeLater(() -> {

            // load disk profile when present otherwise collect a new user through the modal wizard
            UserProfile userProfile = new UserProfile();
            User user;

            if (userProfile.exists()) {
                user = userProfile.load();
                if (user == null) {
                    user = promptNewUser(userProfile);
                }
            } else {
                user = promptNewUser(userProfile);
            }

            // stop quietly when the dialog ends with no user so we never open a window with null state
            if (user == null) {
                System.exit(0);
            }

            // battery reads chronotype from the user so pools start with correct baseline percents
            Battery battery = new Battery(user);

            // task manager owns the mutable list for the session
            TaskManager taskManager = new TaskManager();

            // capture user reference for the lambda then construct the main frame with all collaborators
            final User finalUser = user;
            ChronosGUI gui = new ChronosGUI(finalUser, taskManager, battery);
            gui.setVisible(true);
        });
    }

    // blocks in the modal dialog until the user submits or cancels then returns the constructed user or null when cancelled
    private static User promptNewUser(UserProfile userProfile) {
        UserSetupDialog dialog = new UserSetupDialog(null, userProfile);
        dialog.setVisible(true);
        return dialog.getCreatedUser();
    }
}
