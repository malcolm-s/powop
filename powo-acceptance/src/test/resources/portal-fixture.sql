-- Minimal data for the portal acceptance tests. Safe to load more than once.
delete from Taxon where identifier in (
  'urn:lsid:ipni.org:names:164286-1',
  'urn:lsid:ipni.org:names:491231-1',
  'urn:lsid:ipni.org:names:802077-1'
);
delete from Organisation where id = 100;

insert into Organisation (id, identifier, uri, title, abbreviation, publisherEmail, commentsEmailedTo, insertCommentsIntoScratchpad) values (100, 'kew', 'http://www.kew.org', 'Royal Botanic Gardens, Kew', 'K', 'powo@kew.org', 'powo@kew.org', false);

insert into Taxon (id, identifier, scientificName, scientificNameAuthorship, genus, specificEpithet, taxonRank, family, kingdom, taxonomicStatus, authority_id, license) values
  (100, 'urn:lsid:ipni.org:names:164286-1', 'Passiflora lindeniana', 'Triana & Planch.', 'Passiflora', 'lindeniana', 'SPECIES', 'Passifloraceae', 'Plantae', 'Accepted', 100, 'http://creativecommons.org/licenses/by/4.0/'),
  (101, 'urn:lsid:ipni.org:names:491231-1', 'Delonix regia', '(Bojer ex Hook.) Raf.', 'Delonix', 'regia', 'SPECIES', 'Fabaceae', 'Plantae', 'Accepted', 100, 'http://creativecommons.org/licenses/by/4.0/'),
  (102, 'urn:lsid:ipni.org:names:802077-1', 'Digitalis purpurea', 'L.', 'Digitalis', 'purpurea', 'SPECIES', 'Plantaginaceae', 'Plantae', 'Accepted', 100, 'http://creativecommons.org/licenses/by/4.0/');
