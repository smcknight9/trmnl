package com.shawna.trmnl.litterrobot;

import java.time.Instant;

public final class LitterRobotModels {
    private LitterRobotModels() {

    }

    public record Status (
        Instant observedAt,
        Robot robot,
        Pet pet
     ) {
     }

     public record Robot (
        String name,
        Double drawerLevelPercent
     ) {
     }

     public record Pet (
        String name,
        Double weight24HourMedianLb,
        Double weight7DayAverageLb,
        int readings24Hours,
        int readings7Days
     ) {
        public double averageVisitsPerDay7Days() {
            return readings7Days / 7.0;
        }
     }
}