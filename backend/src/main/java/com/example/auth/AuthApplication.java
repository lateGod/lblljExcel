package com.example.auth;

import java.awt.Desktop;
import java.net.URI;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;

@SpringBootApplication
public class AuthApplication {

    public static void main(String[] args) {
        SpringApplication.run(AuthApplication.class, args);
    }

    @EventListener(ApplicationReadyEvent.class)
    public void openBrowser() {
        String url = "http://localhost:8080/";
        try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                System.out.println("正在自动打开浏览器: " + url);
                Desktop.getDesktop().browse(new URI(url));
                return;
            }
        } catch (Exception e) {
            System.err.println("Desktop 打开浏览器失败，尝试备用方案: " + e.getMessage());
        }

        // 备用方案：Windows 原生命令
        try {
            String os = System.getProperty("os.name").toLowerCase();
            if (os.contains("win")) {
                System.out.println("正在通过系统命令打开浏览器: " + url);
                Runtime.getRuntime().exec(new String[]{"cmd", "/c", "start", url});
            } else {
                System.err.println("当前环境不支持自动打开浏览器，请手动访问: " + url);
            }
        } catch (Exception e) {
            System.err.println("自动打开浏览器失败: " + e.getMessage());
        }
    }
}
