package com.emergency.dispatch;

import com.emergency.dispatch.config.SupersetProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(SupersetProperties.class)
public class VolunteerDispatchApplication {

    public static void main(String[] args) {
        SpringApplication.run(VolunteerDispatchApplication.class, args);
    }
}
