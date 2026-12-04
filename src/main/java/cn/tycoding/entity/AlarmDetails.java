package cn.tycoding.entity;

/** The alarm and the related records displayed together in the alert center. */
public class AlarmDetails extends Alarm {
    private Device device;
    private AnomalyRecord anomaly;
    private int statusCode;

    public Device getDevice() {
        return device;
    }

    public void setDevice(Device device) {
        this.device = device;
    }

    public AnomalyRecord getAnomaly() {
        return anomaly;
    }

    public void setAnomaly(AnomalyRecord anomaly) {
        this.anomaly = anomaly;
    }

    public int getStatusCode() {
        return statusCode;
    }

    public void setStatusCode(int statusCode) {
        this.statusCode = statusCode;
    }
}
