package com.family.finance.websocket;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class WebSocketMessage implements Serializable {

    private String type;
    private Object data;
    private Long timestamp;

    public static WebSocketMessage connected(String message) {
        WebSocketMessage msg = new WebSocketMessage();
        msg.setType("connected");
        msg.setData(Map.of("message", message));
        msg.setTimestamp(System.currentTimeMillis());
        return msg;
    }

    public static WebSocketMessage pong() {
        WebSocketMessage msg = new WebSocketMessage();
        msg.setType("pong");
        msg.setTimestamp(System.currentTimeMillis());
        return msg;
    }

    public static WebSocketMessage transactionUpdate(Object data) {
        WebSocketMessage msg = new WebSocketMessage();
        msg.setType("transaction_update");
        msg.setData(data);
        msg.setTimestamp(System.currentTimeMillis());
        return msg;
    }

    public static WebSocketMessage budgetAlert(Object data) {
        WebSocketMessage msg = new WebSocketMessage();
        msg.setType("budget_alert");
        msg.setData(data);
        msg.setTimestamp(System.currentTimeMillis());
        return msg;
    }

    public static WebSocketMessage memberJoin(Object data) {
        WebSocketMessage msg = new WebSocketMessage();
        msg.setType("member_join");
        msg.setData(data);
        msg.setTimestamp(System.currentTimeMillis());
        return msg;
    }
}
