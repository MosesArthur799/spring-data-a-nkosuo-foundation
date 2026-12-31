package com.nkosuo.foundation.service;
import com.nkosuo.foundation.model.Donor;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class SearchService {

    @PersistenceContext
    private EntityManager em;

    // Find donors whose name contains the given text.
    @SuppressWarnings("unchecked")
    public List<Donor> searchByName(String q) {
        String sql = "SELECT * FROM donor WHERE name LIKE '%" + q + "%'";
        return em.createNativeQuery(sql, Donor.class).getResultList();
    }
}
