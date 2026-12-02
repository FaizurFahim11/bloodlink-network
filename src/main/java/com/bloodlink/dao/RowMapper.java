package com.bloodlink.dao;

import java.sql.ResultSet;
import java.sql.SQLException;

@FunctionalInterface
public interface RowMapper<R> {
    R map(ResultSet rs) throws SQLException;
}
