package com.shawna.trmnl.config;

public record AppConfig(
        String cosmicOwlWebhook,
        String litterRobotAccount,
        String litterRobotPassword) {
    public static AppConfig fromEnvironment() {
        return new AppConfig(
                requireEnv("COSMIC_OWL_WEBHOOK"),
                requireEnv("LITTER_ROBOT_ACCOUNT"),
                requireEnv("LITTER_ROBOT_PASSWORD"));
    }

    private static String requireEnv(String name) {
        String value = System.getenv(name);

        if (value == null || value.isBlank()) {
            throw new IllegalStateException(
                    "Missing required environment variable: " + name);
        }

        return value;
    }
}