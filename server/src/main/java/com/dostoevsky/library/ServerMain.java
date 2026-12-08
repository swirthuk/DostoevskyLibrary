package com.dostoevsky.library;

import com.dostoevsky.library.config.AppConfig;
import com.dostoevsky.library.config.DatabaseConfig;
import com.dostoevsky.library.config.SessionService;
import com.dostoevsky.library.config.WebConfig;
import org.apache.catalina.Context;
import org.apache.catalina.LifecycleException;
import org.apache.catalina.startup.Tomcat;

import java.io.File;

/**
 * Точка входа сервера.
 *
 * <p>Поднимает встроенный Apache Tomcat: контейнер сервлетов работает
 * в том же процессе, что и приложение, поэтому сервер запускается одной
 * командой и не требует отдельной установки. Сервлеты, фильтр и формат
 * запросов — обычные, из спецификации Jakarta Servlet, так что этот же код
 * можно развернуть и на «большом» Tomcat.</p>
 */
public final class ServerMain {

    private ServerMain() {
    }

    public static void main(String[] args) throws Exception {
        int port = AppConfig.port();
        SessionService sessions = new SessionService(AppConfig.sessionsFile(), AppConfig.sessionDays());

        Tomcat tomcat = new Tomcat();
        tomcat.setBaseDir("build/tomcat");
        tomcat.setPort(port);
        tomcat.setSilent(false);
        tomcat.getConnector().setProperty("address", "127.0.0.1");
        tomcat.getConnector().setProperty("URIEncoding", "UTF-8");

        Context context = tomcat.addContext("", new File(".").getAbsolutePath());
        WebConfig.register(tomcat, context, sessions);

        try {
            tomcat.start();
        } catch (LifecycleException e) {
            System.err.println();
            System.err.println("Не удалось запустить сервер на порту " + port + ".");
            System.err.println("Скорее всего, порт уже занят другим процессом.");
            System.err.println("Измените порт в server/src/main/resources/application.properties");
            System.err.println("(параметр server.port) или запустите: -Dserver.port=8081");
            System.exit(1);
        }

        printBanner(port);
        tomcat.getServer().await();
    }

    private static void printBanner(int port) {
        System.out.println();
        System.out.println("  Dostoevsky Library — сервер запущен");
        System.out.println("  ------------------------------------------------");
        System.out.println("  API:      http://localhost:" + port + "/api");
        System.out.println("  Проверка: http://localhost:" + port + "/api/auth/me");
        System.out.println("  БД:       " + DatabaseConfig.getUrl());
        System.out.println("  Обложки:  " + AppConfig.coversDir().toAbsolutePath());
        System.out.println("  Сессии:   " + AppConfig.sessionsFile().toAbsolutePath());
        System.out.println("  Остановка: Ctrl+C");
        System.out.println();
    }
}
