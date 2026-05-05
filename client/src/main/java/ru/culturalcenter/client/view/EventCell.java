package ru.culturalcenter.client.view;

import javafx.geometry.Insets;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.layout.VBox;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;

final class EventCell extends ListCell<Map<String, Object>> {

    private final VBox card      = new VBox(4);
    private final Label titleLbl = new Label();
    private final Label metaLbl  = new Label();
    private final Label priceLbl = new Label();
    private final Label freeLbl  = new Label();
    private final Label statusLbl = new Label();

    EventCell() {
        titleLbl.getStyleClass().add("cc-title");
        titleLbl.setStyle("-fx-font-size: 15px; -fx-font-weight: 700;");
        metaLbl.getStyleClass().add("cc-subtitle");
        metaLbl.setStyle("-fx-font-size: 12px;");
        priceLbl.setStyle("-fx-font-size: 13px; -fx-font-weight: 600;");
        freeLbl.setStyle("-fx-font-size: 12px;");
        statusLbl.setStyle("-fx-font-size: 11px; -fx-font-weight: 600;");

        card.getChildren().addAll(titleLbl, metaLbl, priceLbl, freeLbl, statusLbl);
        card.setPadding(new Insets(8, 12, 8, 12));
        setGraphic(card);
    }

    @Override
    protected void updateItem(Map<String, Object> item, boolean empty) {
        super.updateItem(item, empty);
        if (empty || item == null) {
            setText(null);
            setGraphic(null);
            return;
        }

        String title    = str(item, "title");
        String type     = str(item, "type");
        String start    = str(item, "startDateTime");
        String duration = str(item, "durationMinutes");
        String price    = str(item, "price");
        String status   = str(item, "status");

        int free = 0;
        try {
            int max = asInt(item.get("maxCapacity"));
            int cur = asInt(item.get("currentBookings"));
            free = Math.max(0, max - cur);
        } catch (RuntimeException ignored) { }

        titleLbl.setText(title);
        metaLbl.setText(type + "  |  " + formatDateTime(start) + "  |  " + duration + " мин");
        priceLbl.setText("Цена: " + price + " руб.");
        freeLbl.setText("Свободных мест: " + free);
        statusLbl.setText("Статус: " + statusLabel(status));

        boolean active = "ACTIVE".equalsIgnoreCase(status);
        statusLbl.setStyle("-fx-font-size: 11px; -fx-font-weight: 600; -fx-text-fill: "
                + (active ? "#2e7d32" : "#b71c1c") + ";");

        setText(null);
        setGraphic(card);
    }

    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    private static String formatDateTime(String s) {
        if (s == null || s.isBlank()) return s;
        try {
            return LocalDateTime.parse(s).format(DT_FMT);
        } catch (Exception e) {
            return s;
        }
    }

    private static String statusLabel(String s) {
        return switch (s == null ? "" : s.toUpperCase()) {
            case "ACTIVE"    -> "Активно";
            case "INACTIVE"  -> "Неактивно";
            case "CANCELLED" -> "Отменено";
            case "COMPLETED" -> "Завершено";
            default          -> s;
        };
    }

    private static String str(Map<String, Object> m, String key) {
        Object v = m.get(key);
        return v != null ? String.valueOf(v) : "";
    }

    private static int asInt(Object v) {
        if (v == null) throw new RuntimeException();
        if (v instanceof Number n) return n.intValue();
        return Integer.parseInt(String.valueOf(v));
    }
}
