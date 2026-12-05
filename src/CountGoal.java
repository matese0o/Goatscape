/**
 * A goal met by reaching a number: an altitude, a count of runs, and so on.
 * Each subclass only says which saved number it counts and how to describe it.
 */
public abstract class CountGoal implements UnlockGoal {
    private final int target;

    protected CountGoal(int target) {
        this.target = target;
    }

    public int getTarget() {
        return target;
    }

    /** The player's number for this goal so far. */
    protected abstract int current(Save save);

    @Override
    public boolean isMet(Save save) {
        return current(save) >= target;
    }

    @Override
    public double progress(Save save) {
        return Math.min(1, current(save) / (double) target);
    }

    @Override
    public String progressText(Save save) {
        return Math.min(current(save), target) + " / " + target;
    }
}
