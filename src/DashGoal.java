/** Dash a number of times, counted across all runs. */
public class DashGoal extends CountGoal {

    public DashGoal(int dashes) {
        super(dashes);
    }

    @Override
    protected int current(Save save) {
        return save.totalDashes();
    }

    @Override
    public String describe() {
        return "DASH " + getTarget() + " TIMES";
    }
}
