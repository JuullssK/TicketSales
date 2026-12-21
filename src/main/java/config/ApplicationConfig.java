package config;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public record ApplicationConfig(String environment, int availableTickets, int maxTicketsPerOrder) {
    public static ApplicationConfig load() throws IOException {
        String selected = System.getProperty("app.config");
        if (selected == null || selected.isBlank()) {
            throw new IllegalArgumentException("Не задан путь к настройкам. Используйте -Dapp.config");
        }
        try {
            return load(Path.of(selected));
        } catch (java.nio.file.InvalidPathException exception) {
            throw new IllegalArgumentException("Неверный путь к файлу настроек");
        }
    }

    public static ApplicationConfig load(Path path) throws IOException {
        Properties properties = new Properties();
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            properties.load(reader);
        } catch (java.nio.file.NoSuchFileException exception) {
            throw new IOException("Файл настроек не найден — " + path);
        } catch (IOException exception) {
            throw new IOException("Не удалось прочитать файл настроек — " + path);
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Неверный формат файла настроек — " + path);
        }
        String environment = required(properties, "app.environment");
        if (!environment.equals("dev") && !environment.equals("test")) {
            throw new IllegalArgumentException("Параметр app.environment должен иметь значение dev или test");
        }
        int available = number(properties, "tickets.available");
        int maximum = number(properties, "tickets.max.per.order");
        if (available < 0) {
            throw new IllegalArgumentException("Количество билетов tickets.available должно быть не меньше нуля");
        }
        if (maximum <= 0) {
            throw new IllegalArgumentException("Лимит заказа tickets.max.per.order должен быть больше нуля");
        }
        return new ApplicationConfig(environment, available, maximum);
    }

    private static String required(Properties properties, String key) {
        String value = properties.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Отсутствует обязательный параметр " + key);
        }
        return value.trim();
    }

    private static int number(Properties properties, String key) {
        try {
            return Integer.parseInt(required(properties, key));
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Параметр должен быть целым числом — " + key);
        }
    }
}
