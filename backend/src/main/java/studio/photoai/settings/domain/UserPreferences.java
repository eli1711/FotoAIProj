package studio.photoai.settings.domain;

public record UserPreferences(Theme theme, PerformanceProfile performanceProfile) {
    public enum Theme { DARK, LIGHT, SYSTEM }
    public enum PerformanceProfile { ECONOMICAL, BALANCED, HIGH_QUALITY }
    public static UserPreferences defaults() { return new UserPreferences(Theme.DARK, PerformanceProfile.ECONOMICAL); }
}

