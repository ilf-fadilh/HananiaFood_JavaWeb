package com.hananiafood.dao;

import java.util.List;
import java.util.Optional;

/**
 * Kontrak generic dasar untuk operasi CRUD pada layer Data Access Object (DAO).
 *
 * @param <T>  tipe entity domain
 * @param <ID> tipe primary key entity
 */
public interface BaseDAO<T, ID> {

    Optional<T> findById(ID id);

    List<T> findAll();

    ID save(T entity);

    boolean update(T entity);

    boolean deleteById(ID id);
}
