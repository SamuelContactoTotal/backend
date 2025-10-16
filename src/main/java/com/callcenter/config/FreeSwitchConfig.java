package com.callcenter.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "freeswitch")
@Getter
@Setter
public class FreeSwitchConfig {

    private Esl esl = new Esl();
    private Verto verto = new Verto();

    @Getter
    @Setter
    public static class Esl {
        private String host = "localhost";
        private int port = 8021;
        private String password = "ClueCon";
    }

    @Getter
    @Setter
    public static class Verto {
        private String websocketUrl = "ws://localhost:8081";
    }
}
