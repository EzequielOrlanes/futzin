package com.futzin.application.port.out;

import com.futzin.domain.session.SessionCode;

@FunctionalInterface
public interface CodeGenerator {

    SessionCode generate();
}
