package com.lifesystem.controllers;

/** Remembers who is logged in while the program is running. */
public class Session {

    private static String username = "";
    private static String fullName = "";

    public static void start(String user, String name) {
        username = user;
        fullName = (name == null || name.isEmpty()) ? user : name;
    }

    public static void clear() { username = ""; fullName = ""; }
    public static String getUsername() { return username; }
    public static String getFullName() { return fullName; }
}
