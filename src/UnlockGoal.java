/** What a player has to do to unlock a goat skin. */
public interface UnlockGoal {

    boolean isMet(Save save);

    /** 0 when nothing is done yet, 1 when the goal is met. */
    double progress(Save save);

    /** Short text for the home screen, such as "REACH 250 m". */
    String describe();

    /** Progress as text, such as "12 / 25", or empty if there is nothing to count. */
    default String progressText(Save save) {
        return "";
    }
}
