package com.futzin.application;

import java.lang.System.Logger.Level;

final class Announcements {

    private static final System.Logger LOG = System.getLogger(Announcements.class.getName());

    private Announcements() {
    }

    /** Uma falha no aviso não desfaz o que já foi gravado. */
    static void safely(Runnable announcement) {
        try {
            announcement.run();
        } catch (RuntimeException failure) {
            LOG.log(Level.WARNING, "Falha ao avisar os jogadores", failure);
        }
    }
}
