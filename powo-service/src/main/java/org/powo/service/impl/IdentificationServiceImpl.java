package org.powo.service.impl;

import org.powo.api.IdentificationService;
import org.powo.model.Identification;
import org.powo.persistence.dao.IdentificationDao;
import org.springframework.stereotype.Service;

@Service
public class IdentificationServiceImpl extends ServiceImpl<Identification, IdentificationDao> implements IdentificationService {

	public IdentificationServiceImpl(IdentificationDao identificationDao) {
		super(identificationDao);
	}
}
