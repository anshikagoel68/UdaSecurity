module com.udacity.catpoint.image {
    // Export the image package so security-service can use ImageService interface
    exports com.udacity.catpoint.image;

    // AWS SDK requirements
    requires software.amazon.awssdk.services.rekognition;
    requires software.amazon.awssdk.auth;
    requires software.amazon.awssdk.regions;
    requires software.amazon.awssdk.core;
    requires software.amazon.awssdk.awscore;

    // Logging
    requires org.slf4j;

    requires java.desktop;
}
