package com.dispatch.service;

import com.dispatch.common.BusinessException;
import com.dispatch.config.WxProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

@Service
@RequiredArgsConstructor
public class WeChatService {

    private final WxProperties wxProperties;
    private final ObjectMapper objectMapper;

    private final AtomicReference<String> cachedAccessToken = new AtomicReference<>();
    private volatile long accessTokenExpireAt = 0L;

    public boolean isConfigured() {
        return wxProperties.getAppId() != null && !wxProperties.getAppId().isBlank()
                && !"your-wx-appid".equals(wxProperties.getAppId())
                && wxProperties.getAppSecret() != null && !wxProperties.getAppSecret().isBlank()
                && !"your-wx-secret".equals(wxProperties.getAppSecret());
    }

    public String getPhoneNumber(String phoneCode) {
        if (phoneCode == null || phoneCode.isBlank()) {
            throw new BusinessException("手机号授权失败，请重试");
        }
        if (!isConfigured()) {
            throw new BusinessException("微信手机号服务未配置");
        }
        try {
            String accessToken = getAccessToken();
            HttpURLConnection conn = (HttpURLConnection) URI.create(
                    "https://api.weixin.qq.com/wxa/business/getuserphonenumber?access_token=" + accessToken
            ).toURL().openConnection();
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json");
            byte[] body = objectMapper.writeValueAsBytes(java.util.Map.of("code", phoneCode));
            try (OutputStream os = conn.getOutputStream()) {
                os.write(body);
            }
            JsonNode root = objectMapper.readTree(readStream(conn));
            if (root.path("errcode").asInt(0) != 0) {
                throw new BusinessException("获取手机号失败：" + root.path("errmsg").asText());
            }
            String phone = root.path("phone_info").path("phoneNumber").asText(null);
            if (phone == null || phone.isBlank()) {
                throw new BusinessException("未获取到手机号");
            }
            return phone;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException("获取手机号失败：" + e.getMessage());
        }
    }

    private String getAccessToken() throws Exception {
        long now = System.currentTimeMillis();
        if (cachedAccessToken.get() != null && now < accessTokenExpireAt) {
            return cachedAccessToken.get();
        }
        String url = "https://api.weixin.qq.com/cgi-bin/token?grant_type=client_credential"
                + "&appid=" + URLEncoder.encode(wxProperties.getAppId(), StandardCharsets.UTF_8)
                + "&secret=" + URLEncoder.encode(wxProperties.getAppSecret(), StandardCharsets.UTF_8);
        HttpURLConnection conn = (HttpURLConnection) URI.create(url).toURL().openConnection();
        conn.setRequestMethod("GET");
        JsonNode root = objectMapper.readTree(readStream(conn));
        if (root.has("errcode") && root.path("errcode").asInt(0) != 0) {
            throw new BusinessException("获取 access_token 失败：" + root.path("errmsg").asText());
        }
        String token = root.path("access_token").asText();
        int expiresIn = root.path("expires_in").asInt(7200);
        cachedAccessToken.set(token);
        accessTokenExpireAt = now + (expiresIn - 300L) * 1000L;
        return token;
    }

    private InputStream readStream(HttpURLConnection conn) throws Exception {
        int code = conn.getResponseCode();
        InputStream stream = code >= 400 ? conn.getErrorStream() : conn.getInputStream();
        if (stream == null) {
            throw new BusinessException("微信接口无响应");
        }
        return stream;
    }
}
