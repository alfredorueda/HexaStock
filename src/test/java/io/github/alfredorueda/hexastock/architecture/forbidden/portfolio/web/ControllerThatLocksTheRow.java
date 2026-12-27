package io.github.alfredorueda.hexastock.architecture.forbidden.portfolio.web;

import jakarta.persistence.LockModeType;

/** FORBIDDEN (rule 8): a controller that decides how the database row is locked. */
public class ControllerThatLocksTheRow {

    private LockModeType lock = LockModeType.PESSIMISTIC_WRITE;
}
