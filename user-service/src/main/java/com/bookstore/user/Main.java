package com.bookstore.user;

import com.bookstore.user.http.AuthController;
import com.bookstore.user.http.Endpoint;
import com.bookstore.user.repository.Database;
import com.bookstore.user.repository.SessionRepository;
import com.bookstore.user.repository.UserRepository;
import com.bookstore.user.service.AuthService;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.concurrent.Executors;

public class Main {

    public static void main(String[] args) throws IOException {
        Config config = Config.fromEnv();

        Database db = new Database(config.dbUrl(), config.dbUser(), config.dbPassword());
        AuthService authService = new AuthService(new UserRepository(db), new SessionRepository(db));
        AuthController auth = new AuthController(authService);

        HttpServer server = HttpServer.create(new InetSocketAddress(config.port()), 0);
        server.createContext("/api/auth/register", new Endpoint("POST", auth::register));
        server.createContext("/api/auth/login",    new Endpoint("POST", auth::login));
        server.createContext("/api/auth/logout",   new Endpoint("POST", auth::logout));
        server.createContext("/api/auth/me",       new Endpoint("GET",  auth::me));

        //virtual threads so one slow request doesn't hold up the rest
        server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        server.start();
        System.out.println("User service listening on port " + config.port());
    }
}
