package com.octaaware.model;

public class Model_Menu {

    public enum MenuType {
        MENU,
        TITLE,
        EMPTY
    }

    private final String icon;
    private final String name;
    private final MenuType type;

    public Model_Menu(String icon, String name, MenuType type) {
        this.icon = icon;
        this.name = name;
        this.type = type;
    }

    public String getIcon() {
        return icon;
    }

    public String getName() {
        return name;
    }

    public MenuType getType() {
        return type;
    }
}
