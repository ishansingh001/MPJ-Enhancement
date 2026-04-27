package com.facetrack;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class FaceTrackApp {
    public static void main(String[] args) {
        SpringApplication.run(FaceTrackApp.class, args);
    }
}