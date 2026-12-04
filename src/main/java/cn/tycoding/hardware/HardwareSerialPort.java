package cn.tycoding.hardware;

import java.util.List;
import java.util.Map;

public interface HardwareSerialPort {
    List<Map<String, Object>> listPorts();
    boolean open(String portName, int baudRate);
    boolean isOpen();
    String readAvailable();
    void close();
}
