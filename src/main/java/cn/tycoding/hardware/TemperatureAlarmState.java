package cn.tycoding.hardware;

/** A decision is committed only after the database transaction succeeds. */
public class TemperatureAlarmState {
    public enum Decision { NONE, TRIGGER, RECOVER }
    private boolean active;
    private int highCount;
    private int normalCount;

    public TemperatureAlarmState(boolean active) { this.active = active; }

    public Decision evaluate(double temperature, HardwareSettings settings) {
        if (!active) {
            highCount = temperature >= settings.temperatureLimit ? highCount + 1 : 0;
            normalCount = 0;
            return highCount >= settings.triggerCount ? Decision.TRIGGER : Decision.NONE;
        }
        boolean recovered = temperature < settings.temperatureLimit
                && temperature <= settings.temperatureLimit - settings.hysteresis;
        normalCount = recovered ? normalCount + 1 : 0;
        highCount = 0;
        return normalCount >= settings.recoveryCount ? Decision.RECOVER : Decision.NONE;
    }

    public void commit(Decision decision) {
        if (decision == Decision.TRIGGER) active = true;
        if (decision == Decision.RECOVER) active = false;
        if (decision != Decision.NONE) resetConsecutive();
    }

    public void resetConsecutive() { highCount = 0; normalCount = 0; }
    public boolean isActive() { return active; }
    public int getHighCount() { return highCount; }
    public int getNormalCount() { return normalCount; }
}
