package com.bloodlink.dao;

import com.bloodlink.model.Entity;
import java.util.List;
import java.util.Optional;

/** Generic Create / Read / Update / Delete contract implemented by every DAO. */
public interface CrudDao<T extends Entity> {

    T create(T entity);

    Optional<T> findById(int id);

    List<T> findAll();

    void update(T entity);

    void delete(int id);
}
