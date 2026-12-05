/** Reach an altitude in a single run. */
public class AltitudeGoal extends CountGoal {

    public AltitudeGoal(int metres) {
        super(metres);
    }

    @Override
    protected int current(Save save) {
        return save.bestAltitude();
    }

    @Override
    public String describe() {
        return "REACH " + getTarget() + " m";
    }

    @Override
    public String progressText(Save save) {
        return "BEST " + save.bestAltitude() + " m";
    }
}
