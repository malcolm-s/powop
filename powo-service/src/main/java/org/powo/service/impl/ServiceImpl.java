/*
 * This is eMonocot, a global online biodiversity information resource.
 *
 * Copyright © 2011–2015 The Board of Trustees of the Royal Botanic Gardens, Kew and The University of Oxford
 *
 * eMonocot is free software: you can redistribute it and/or modify it under the terms of the
 * GNU Affero General Public License as published by the Free Software Foundation, either version 3
 * of the License, or (at your option) any later version.
 *
 * eMonocot is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even
 * the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * The complete text of the GNU Affero General Public License is in the source repository as the file
 * ‘COPYING’.  It is also available from <http://www.gnu.org/licenses/>.
 */
package org.powo.service.impl;

import java.util.ArrayList;
import java.util.List;

import org.powo.api.Service;
import org.powo.model.Base;
import org.powo.model.exception.NotFoundException;
import org.powo.pager.DefaultPageImpl;
import org.powo.pager.Page;
import org.powo.persistence.repository.BaseRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;

/**
 * @author ben
 *
 * @param <T>
 *            the type of object provided by this service
 * @param <R>
 *            the repository used by this service
 */
public abstract class ServiceImpl<T extends Base, R extends BaseRepository<T>> implements Service<T> {

	protected final R repository;

	private final Class<T> type;

	protected ServiceImpl(R repository, Class<T> type) {
		this.repository = repository;
		this.type = type;
	}

	@Transactional(readOnly = true)
	public T load(String identifier) {
		var t = find(identifier);
		if (t == null) {
			throw new NotFoundException(type, identifier);
		}
		return t;
	}

	@Transactional(readOnly = true)
	public T load(Long id) {
		var t = find(id);
		if (t == null) {
			throw new NotFoundException(type, id);
		}
		return t;
	}

	@Transactional
	public void deleteById(final Long id) {
		repository.deleteById(id);
	}

	@Transactional
	public void delete(final String identifier) {
		repository.delete(load(identifier));
	}

	@Transactional(readOnly = true)
	public T find(String identifier) {
		return repository.findByIdentifier(identifier).orElse(null);
	}

	@Transactional(readOnly = true)
	public T find(Long id) {
		return repository.findById(id).orElse(null);
	}

	@Transactional
	public T save(T t) {
		return repository.save(t);
	}

	@Transactional(readOnly = true)
	public Page<T> list(final Integer page, final Integer size) {
		var numberOfResults = repository.count();
		if (numberOfResults == 0) {
			return new DefaultPageImpl<>(new ArrayList<>(), 0, 0);
		}

		var pageNumber = page == null ? 0 : page;
		List<T> results;
		if (size == null) {
			results = repository.findAll();
		} else {
			results = repository.findAll(PageRequest.of(pageNumber, size)).getContent();
		}
		return new DefaultPageImpl<>(results, pageNumber, size == null ? results.size() : size);
	}

	@Transactional(readOnly = true)
	public List<T> list() {
		return repository.findAll();
	}

	@Transactional(readOnly = true)
	public long count() {
		return repository.count();
	}
}
