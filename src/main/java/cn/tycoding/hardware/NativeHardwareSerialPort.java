package cn.tycoding.hardware;

import com.fazecast.jSerialComm.SerialPort;
import org.springframework.stereotype.Component;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class NativeHardwareSerialPort implements HardwareSerialPort {
    private SerialPort port;

    @Override
    public List<Map<String, Object>> listPorts() {
        List<Map<String, Object>> result = new ArrayList<>();
        for (SerialPort candidate : SerialPort.getCommPorts()) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("name", candidate.getSystemPortName());
            row.put("description", candidate.getDescriptivePortName());
            result.add(row);
        }
        return result;
    }

    @Override
    public boolean open(String portName, int baudRate) {
        close();
        port = SerialPort.getCommPort(portName);
        port.setComPortParameters(baudRate, 8, SerialPort.ONE_STOP_BIT, SerialPort.NO_PARITY);
        port.setFlowControl(SerialPort.FLOW_CONTROL_DISABLED);
        port.setComPortTimeouts(SerialPort.TIMEOUT_NONBLOCKING, 0, 0);
        port.clearDTR();
        port.clearRTS();
        if (!port.openPort()) { port = null; return false; }
        port.flushIOBuffers();
        return true;
    }

    @Override public boolean isOpen() { return port != null && port.isOpen(); }

    @Override
    public String readAvailable() {
        int available = port.bytesAvailable();
        if (available < 0) throw new IllegalStateException("串口已断开");
        if (available == 0) return "";
        byte[] bytes = new byte[Math.min(4096, available)];
        int read = port.readBytes(bytes, bytes.length);
        if (read < 0) throw new IllegalStateException("串口读取失败");
        return new String(bytes, 0, read, StandardCharsets.UTF_8);
    }

    @Override
    public void close() {
        if (port != null) { port.closePort(); port = null; }
    }
}
