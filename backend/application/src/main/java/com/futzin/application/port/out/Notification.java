package com.futzin.application.port.out;

/**
 * @param path caminho do front aberto ao tocar na notificação
 */
public record Notification(String title, String body, String path) {
}
