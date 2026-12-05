/** Collect edelweiss, counted across all runs. */
public class EdelweissGoal extends CountGoal {

    public EdelweissGoal(int flowers) {
        super(flowers);
    }

    @Override
    protected int current(Save save) {
        return save.totalEdelweiss();
    }

    @Override
    public String describe() {
        return "COLLECT " + getTarget() + " EDELWEISS";
    }
}
