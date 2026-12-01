package com.flowtrack.db;

import java.sql.Connection;
import java.sql.SQLException;

// Work done with one connection. Unlike java.util.function.Function it may throw SQLException.
@FunctionalInterface
public interface SqlFunction<T> {

    T apply(Connection connection) throws SQLException;
}
