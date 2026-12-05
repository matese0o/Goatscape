/** Play a number of runs. */
public class RunsGoal extends CountGoal {

    public RunsGoal(int runs) {
        super(runs);
    }

    @Override
    protected int current(Save save) {
        return save.runs();
    }

    @Override
    public String describe() {
        return "PLAY " + getTarget() + " RUNS";
    }
}
