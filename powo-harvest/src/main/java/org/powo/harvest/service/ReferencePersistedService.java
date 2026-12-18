package org.powo.harvest.service;

import org.hibernate.SessionFactory;
import org.powo.model.Reference;
import org.springframework.stereotype.Repository;

@Repository
public class ReferencePersistedService extends PersistedService<Reference> {
    
    public ReferencePersistedService(SessionFactory sessionFactory) {
        super(Reference.class, sessionFactory);
    }

}
