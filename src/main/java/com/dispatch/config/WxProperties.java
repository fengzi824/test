package com.dispatch.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "dispatch.wx")
public class WxProperties {
    private String appId;
    private String appSecret;
    /** 开发环境：微信手机号 API 不可用时，允许已绑定 openId 兜底登录 */
    private boolean devSkipPhoneApi = true;
}
