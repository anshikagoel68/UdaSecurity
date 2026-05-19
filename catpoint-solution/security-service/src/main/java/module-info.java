module com.udacity.catpoint.security {
    // Require image service interface
    requires com.udacity.catpoint.image;

    // Guava for ComparisonChain in Sensor
    requires com.google.common;

    // Gson for PretendDatabaseSecurityRepositoryImpl serialization
    requires com.google.gson;

    // MigLayout is an automatic module (non-modular jar) - accessed via classpath

    // Logging
    requires org.slf4j;

    // Java desktop (Swing/AWT)
    requires java.desktop;

    // Java preferences API
    requires java.prefs;

    // Open data package to Gson for reflection-based serialization
    opens com.udacity.catpoint.security.data to com.google.gson;

    // Export packages needed internally
    exports com.udacity.catpoint.security.application;
    exports com.udacity.catpoint.security.data;
    exports com.udacity.catpoint.security.service;
}
