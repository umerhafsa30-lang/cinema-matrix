module MyJavaFXApp {
    requires javafx.controls;
    requires javafx.graphics;
    requires java.desktop; // 👈 Yeh line sound/desktop packages unlock karegi!

    exports APP;
}