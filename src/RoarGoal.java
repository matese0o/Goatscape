/** Survive the Mountain Roar, counted across all runs. */
public class RoarGoal extends CountGoal {

    public RoarGoal(int roars) {
        super(roars);
    }

    @Override
    protected int current(Save save) {
        return save.roarsSurvived();
    }

    @Override
    public String describe() {
        return getTarget() == 1 ? "SURVIVE A MOUNTAIN ROAR" : "SURVIVE " + getTarget() + " ROARS";
    }
}
