package cn.tycoding.hardware;

/** Dedicated single-collector settings; identity and enabled are server-owned. */
public class HardwareSettings {
    public Long deviceId;
    public String deviceName = "ESP32真实温度探头";
    public String portName = "COM3";
    public int baudRate = 115200;
    public double temperatureLimit = 30;
    public int triggerCount = 3;
    public int recoveryCount = 3;
    public double hysteresis = 0.5;
    public int staleSeconds = 8;
    public boolean autoConnect = true;
    public boolean enabled;

    public void validate() {
        if (deviceName == null || deviceName.trim().isEmpty() || deviceName.trim().length() > 80) {
            throw new IllegalArgumentException("设备名称需为1至80个字符");
        }
        if (portName == null || !portName.matches("(?i)COM[1-9][0-9]{0,3}|/dev/tty[A-Za-z0-9._-]+|/dev/cu\\.[A-Za-z0-9._-]+")) {
            throw new IllegalArgumentException("请选择有效串口，例如COM3");
        }
        if (baudRate != 115200) {
            throw new IllegalArgumentException("当前探头程序使用115200波特率");
        }
        if (!Double.isFinite(temperatureLimit) || temperatureLimit < -55 || temperatureLimit > 125
                || !Double.isFinite(hysteresis) || hysteresis < 0 || hysteresis > 10
                || temperatureLimit - hysteresis < -55) {
            throw new IllegalArgumentException("温度范围为-55至125°C，恢复温差为0至10°C，恢复点不能低于-55°C");
        }
        if (triggerCount < 1 || triggerCount > 10 || recoveryCount < 1 || recoveryCount > 10
                || staleSeconds < 5 || staleSeconds > 60) {
            throw new IllegalArgumentException("连续次数应为1至10，离线判定应为5至60秒");
        }
        deviceName = deviceName.trim();
        portName = portName.trim();
    }
}
