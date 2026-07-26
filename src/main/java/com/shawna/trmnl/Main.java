package com.shawna.trmnl;

import com.shawna.trmnl.config.AppConfig;
import com.shawna.trmnl.discord.DiscordClient;
import com.shawna.trmnl.litterrobot.LitterRobotClient;
import com.shawna.trmnl.litterrobot.LitterRobotModels;

import java.nio.file.Path;

public final class Main {

    public static void main(String[] args) {
        AppConfig config = AppConfig.fromEnvironment();

        Path projectRoot = Path.of("").toAbsolutePath();

        LitterRobotClient litterRobotClient = new LitterRobotClient(
                projectRoot.resolve("python"),
                null
        );

        DiscordClient discordClient = new DiscordClient(
                config.cosmicOwlWebhook()
        );

        LitterRobotModels.Status status =
                litterRobotClient.fetchStatus();

        String message = formatMessage(status);

        discordClient.sendMessage(message);
    }

    private static String formatMessage(
            LitterRobotModels.Status status
    ) {
        LitterRobotModels.Robot robot = status.robot();
        LitterRobotModels.Pet pet = status.pet();

        return """
                🦉 **Cosmic Owl Report on Sweet P**

                **%s**
                Drawer level: %s

                **%s**
                24-hour median weight: %s
                7-day average weight: %s
                Visits in the last 24 hours: %d
                Average visits per day: %.1f

                Observed: %s
                """.formatted(
                robot.name(),
                formatPercent(robot.drawerLevelPercent()),
                pet.name(),
                formatWeight(pet.weight24HourMedianLb()),
                formatWeight(pet.weight7DayAverageLb()),
                pet.readings24Hours(),
                pet.averageVisitsPerDay7Days(),
                status.observedAt()
        );
    }

    private static String formatWeight(Double weight) {
        return weight == null
                ? "Unavailable"
                : "%.2f lb".formatted(weight);
    }

    private static String formatPercent(Double percentage) {
        return percentage == null
                ? "Unavailable"
                : "%.0f%%".formatted(percentage);
    }
}