/** The skin every goat starts with. */
public class FreeGoal implements UnlockGoal {

    @Override
    public boolean isMet(Save save) {
        return true;
    }

    @Override
    public double progress(Save save) {
        return 1;
    }

    @Override
    public String describe() {
        return "UNLOCKED FROM THE START";
    }
}
