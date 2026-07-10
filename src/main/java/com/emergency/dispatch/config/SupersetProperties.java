package com.emergency.dispatch.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "superset")
public class SupersetProperties {

    private String url = "http://localhost:8088";
    private String username = "admin";
    private String password = "admin";
    private String dashboardId = "";
}
