package com.cs309.exp1.model;

public final class Role {

    public static final String Admin = "Admin";
    public static final String Leader = "Leader";
    public static final String Student = "student";

    private Role(){

    }

    public static boolean isValid(String role){
        return role.equals(Admin) || role.equals(Leader) || role.equals(Student);
    }

    public static boolean canManage(String role){
        return role.equals(Admin) || role.equals(Leader);
    }
}
