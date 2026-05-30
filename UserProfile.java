package models;

import java.io.*;
import java.util.Properties;

// reads and writes the user record to a small properties file so the rest of the app can treat persistence as two method calls
public class UserProfile {

    // file name sitting next to the working directory and keys used inside the properties map
    private static final String PROFILE_FILE = "user_profile.properties";
    private static final String KEY_ID        = "user.id";
    private static final String KEY_NAME      = "user.name";
    private static final String KEY_CHRON     = "user.chronotype";

    // remembers the on disk file handle for repeated save load checks
    private final File profileFile;

    // points profile operations at the standard file path in the current working folder
    public UserProfile() {
        this.profileFile = new File(PROFILE_FILE);
    }

    // true only when the file exists and is non empty so we never parse blank files as profiles
    public boolean exists() {
        return profileFile.exists() && profileFile.length() > 0;
    }

    // writes id name and chronotype strings into a properties object then stores to disk with a short header comment inside the file format
    public void save(User user) {
        Properties props = new Properties();
        props.setProperty(KEY_ID,    user.getUserId());
        props.setProperty(KEY_NAME,  user.getName());
        props.setProperty(KEY_CHRON, user.getChronotype());

        try (FileOutputStream fos = new FileOutputStream(profileFile)) {
            props.store(fos, "Chronos User Profile");
        } catch (IOException e) {
            System.err.println("[UserProfile] Failed to save profile: " + e.getMessage());
        }
    }

    // loads keys through an input stream builds a user with defaults when keys are missing and returns null when io fails entirely
    public User load() {
        if (!exists()) return null;

        Properties props = new Properties();
        try (FileInputStream fis = new FileInputStream(profileFile)) {
            props.load(fis);
            String id    = props.getProperty(KEY_ID,    "u001");
            String name  = props.getProperty(KEY_NAME,  "User");
            String chron = props.getProperty(KEY_CHRON, "EARLY_BIRD");
            return new User(id, name, chron);
        } catch (IOException e) {
            System.err.println("[UserProfile] Failed to load profile: " + e.getMessage());
            return null;
        }
    }

    // removes the backing file if it exists so the next launch behaves like first run
    public void delete() {
        if (profileFile.exists()) {
            profileFile.delete();
        }
    }
}
