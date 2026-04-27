package com.facetrack.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class WebController {

    @GetMapping("/")
    public String index() {
        return "redirect:/login.html";
    }

    @GetMapping("/login")
    public String login() {
        return "redirect:/login.html";
    }

    @GetMapping("/admin")
    public String admin() {
        return "redirect:/admin.html";
    }

    @GetMapping("/teacher")
    public String teacher() {
        return "redirect:/teacher.html";
    }

    @GetMapping("/student")
    public String student() {
        return "redirect:/student.html";
    }
}