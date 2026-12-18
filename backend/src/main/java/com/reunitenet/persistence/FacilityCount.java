package com.reunitenet.persistence;

/**
 * Spring Data "interface projection": the query below returns only these two columns, and Spring
 * hands each row back as an object implementing this interface (getter names match the aliases).
 */
public interface FacilityCount {
    String getFacilityId();
    long getSurvivors();
}
