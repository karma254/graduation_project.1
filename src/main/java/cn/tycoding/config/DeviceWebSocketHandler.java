package cn.tycoding.config;

import cn.tycoding.entity.DeviceData;
import cn.tycoding.entity.Alert;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.util.concurrent.CopyOnWriteArrayList;

public class DeviceWebSocketHandler extends TextWebSocketHandler {

    // 存储所有活跃的WebSocket会话
    private static CopyOnWriteArrayList<WebSocketSession> sessions = new CopyOnWriteArrayList<>();

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        // 连接建立时添加会话
        sessions.add(session);
        System.out.println("WebSocket连接建立，当前连接数：" + sessions.size());
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
        // 连接关闭时移除会话
        sessions.remove(session);
        System.out.println("WebSocket连接关闭，当前连接数：" + sessions.size());
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        // 处理客户端发送的消息
        System.out.println("收到客户端消息：" + message.getPayload());
    }

    /**
     * 向所有客户端推送设备数据
     * @param deviceData 设备数据
     */
    public static void broadcastDeviceData(DeviceData deviceData) {
        ObjectMapper mapper = new ObjectMapper();
        try {
            // 创建消息对象，包含类型和数据
            java.util.Map<String, Object> message = new java.util.HashMap<>();
            message.put("type", "deviceStatus");
            message.put("data", deviceData);
            
            String jsonData = mapper.writeValueAsString(message);
            TextMessage textMessage = new TextMessage(jsonData);
            for (WebSocketSession session : sessions) {
                if (session.isOpen()) {
                    session.sendMessage(textMessage);
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    /**
     * 向指定设备的客户端推送数据
     * @param deviceId 设备ID
     * @param deviceData 设备数据
     */
    public static void sendDeviceData(Long deviceId, DeviceData deviceData) {
        ObjectMapper mapper = new ObjectMapper();
        try {
            // 在实际应用中，可以根据session的属性或参数判断是否为指定设备的客户端
            // 这里简化处理，向所有客户端推送
            broadcastDeviceData(deviceData);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * 向所有客户端推送告警信息
     * @param alert 告警信息
     */
    public static void broadcastAlert(Alert alert) {
        ObjectMapper mapper = new ObjectMapper();
        try {
            // 创建告警消息对象，包含告警类型和数据
            java.util.Map<String, Object> message = new java.util.HashMap<>();
            message.put("type", "alert");
            message.put("data", alert);
            
            String jsonData = mapper.writeValueAsString(message);
            TextMessage textMessage = new TextMessage(jsonData);
            for (WebSocketSession session : sessions) {
                if (session.isOpen()) {
                    session.sendMessage(textMessage);
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    /**
     * 向指定设备的客户端推送告警信息
     * @param deviceId 设备ID
     * @param alert 告警信息
     */
    public static void sendAlert(Long deviceId, Alert alert) {
        ObjectMapper mapper = new ObjectMapper();
        try {
            // 创建告警消息对象，包含告警类型和数据
            java.util.Map<String, Object> message = new java.util.HashMap<>();
            message.put("type", "alert");
            message.put("deviceId", deviceId);
            message.put("data", alert);
            
            String jsonData = mapper.writeValueAsString(message);
            TextMessage textMessage = new TextMessage(jsonData);
            for (WebSocketSession session : sessions) {
                if (session.isOpen()) {
                    // 在实际应用中，可以根据session的属性或参数判断是否为指定设备的客户端
                    // 这里简化处理，向所有客户端推送
                    session.sendMessage(textMessage);
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}