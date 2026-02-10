package com.weather.report.repositories;

import java.util.List;
import com.weather.report.persistence.PersistenceManager;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;

public class CRUDRepository<T, ID> {

  protected Class<T> entityClass;

  public CRUDRepository(Class<T> entityClass) {
    this.entityClass = entityClass;
  }

  protected EntityManager getEntityManager() {
    return PersistenceManager.getEntityManager();
  }

  protected String getEntityName() {
    Entity ea = entityClass.getAnnotation(jakarta.persistence.Entity.class);
    if (ea == null)
      throw new IllegalArgumentException("Class " + this.entityClass.getName() + " must be annotated as @Entity");
    if (ea.name().isEmpty())
      return this.entityClass.getSimpleName();
    return ea.name();
  }

  public T create(T entity) {
    EntityManager em = getEntityManager();
    EntityTransaction tx = em.getTransaction();
    try {
      tx.begin();
      T merged = em.merge(entity);
      tx.commit();
      return merged;
    } catch (Exception e) {
      if (tx != null && tx.isActive()) tx.rollback();
      throw e;
    } finally {
      if (em != null && em.isOpen()) em.close();
    }
  }

  public T read(ID id) {
    EntityManager em = getEntityManager();
    try {
      if (id == null) return null;
      return em.find(entityClass, id);
    } finally {
      if (em != null && em.isOpen()) em.close();
    }
  }

  public List<T> read() {
    EntityManager em = getEntityManager();
    try {
      String jpql = "SELECT e FROM " + getEntityName() + " e";
      return em.createQuery(jpql, entityClass).getResultList();
    } finally {
      if (em != null && em.isOpen()) em.close();
    }
  }

  public T update(T entity) {
    EntityManager em = getEntityManager();
    EntityTransaction tx = em.getTransaction();
    try {
      tx.begin();
      T merged = em.merge(entity);
      tx.commit();
      return merged;
    } catch (Exception e) {
      if (tx != null && tx.isActive()) tx.rollback();
      throw e;
    } finally {
      if (em != null && em.isOpen()) em.close();
    }
  }

  public T delete(ID id) {
    EntityManager em = getEntityManager();
    EntityTransaction tx = em.getTransaction();
    try {
      tx.begin();
      T entity = em.find(entityClass, id);
      if (entity != null) {
        em.remove(entity);
      }
      tx.commit();
      return entity;
    } catch (Exception e) {
      if (tx != null && tx.isActive()) tx.rollback();
      throw e;
    } finally {
      if (em != null && em.isOpen()) em.close();
    }
  }
}


