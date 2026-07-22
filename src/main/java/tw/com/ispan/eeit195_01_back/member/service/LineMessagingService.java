package tw.com.ispan.eeit195_01_back.member.service;

import java.io.IOException;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.ObjectMapper;

// 收斂 LINE Messaging API 的推播邏輯到單一入口，原本 LineBindingController 自己刻一份
// HttpURLConnection，之後每個要發 LINE 通知的功能（訂房、綁定...）都共用這裡，不重複實作。
@Service
public class LineMessagingService {

    @Value("${line.messaging.channel-token}")
    private String channelToken;

    private static final String PUSH_API_URL = "https://api.line.me/v2/bot/message/push";
    private final ObjectMapper objectMapper = new ObjectMapper();

    public void pushText(String lineUserId, String text) throws IOException {
        push(lineUserId, List.of(Map.of(
                "type", "text",
                "text", text)));
    }

    // altText 是 Flex Message 必填欄位：通知列表、不支援 Flex 的裝置都靠這行字顯示
    public void pushFlex(String lineUserId, String altText, Map<String, Object> bubble) throws IOException {
        push(lineUserId, List.of(Map.of(
                "type", "flex",
                "altText", altText,
                "contents", bubble)));
    }

    private void push(String lineUserId, List<Map<String, Object>> messages) throws IOException {
        Map<String, Object> body = Map.of(
                "to", lineUserId,
                "messages", messages);

        HttpURLConnection connection = (HttpURLConnection) new URL(PUSH_API_URL).openConnection();
        connection.setRequestMethod("POST");
        connection.setRequestProperty("Authorization", "Bearer " + channelToken);
        connection.setRequestProperty("Content-Type", "application/json");
        connection.setDoOutput(true);

        try (OutputStream os = connection.getOutputStream()) {
            os.write(objectMapper.writeValueAsBytes(body));
        }

        int responseCode = connection.getResponseCode();
        if (responseCode != 200) {
            throw new IOException("LINE push 失敗，狀態碼：" + responseCode);
        }
    }
}
