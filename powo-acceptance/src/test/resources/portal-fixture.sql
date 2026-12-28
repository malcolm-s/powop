-- Minimal data for the portal acceptance tests. Safe to load more than once.
delete from Taxon where identifier in (
  'urn:lsid:ipni.org:names:164286-1',
  'urn:lsid:ipni.org:names:491231-1',
  'urn:lsid:ipni.org:names:802077-1',
  'urn:lsid:ipni.org:names:family:fabaceae',
  'urn:lsid:ipni.org:names:family:passifloraceae',
  'urn:lsid:ipni.org:names:family:plantaginaceae',
  'urn:lsid:ipni.org:names:family:poaceae',
  'urn:lsid:ipni.org:names:family:synonymaceae',
  'urn:lsid:ipni.org:names:genus:delonix',
  'urn:lsid:ipni.org:names:genus:digitalis',
  'urn:lsid:ipni.org:names:genus:passiflora'
);
delete from Organisation where id = 100;

insert into Organisation (id, identifier, uri, title, abbreviation, publisherEmail, commentsEmailedTo, insertCommentsIntoScratchpad) values (100, 'kew', 'http://www.kew.org', 'Royal Botanic Gardens, Kew', 'K', 'powo@kew.org', 'powo@kew.org', false);

insert into Taxon (id, identifier, scientificName, scientificNameAuthorship, genus, specificEpithet, taxonRank, family, kingdom, taxonomicStatus, authority_id, license) values
  (100, 'urn:lsid:ipni.org:names:164286-1', 'Passiflora lindeniana', 'Triana & Planch.', 'Passiflora', 'lindeniana', 'SPECIES', 'Passifloraceae', 'Plantae', 'Accepted', 100, 'http://creativecommons.org/licenses/by/4.0/'),
  (101, 'urn:lsid:ipni.org:names:491231-1', 'Delonix regia', '(Bojer ex Hook.) Raf.', 'Delonix', 'regia', 'SPECIES', 'Fabaceae', 'Plantae', 'Accepted', 100, 'http://creativecommons.org/licenses/by/4.0/'),
  (102, 'urn:lsid:ipni.org:names:802077-1', 'Digitalis purpurea', 'L.', 'Digitalis', 'purpurea', 'SPECIES', 'Plantaginaceae', 'Plantae', 'Accepted', 100, 'http://creativecommons.org/licenses/by/4.0/');

insert into Taxon (id, identifier, scientificName, taxonRank, family, genus, kingdom, taxonomicStatus, authority_id, license) values
  (200, 'urn:lsid:ipni.org:names:family:fabaceae', 'Fabaceae', 'FAMILY', 'Fabaceae', null, 'Plantae', 'Accepted', 100, 'http://creativecommons.org/licenses/by/4.0/'),
  (201, 'urn:lsid:ipni.org:names:family:passifloraceae', 'Passifloraceae', 'FAMILY', 'Passifloraceae', null, 'Plantae', 'Accepted', 100, 'http://creativecommons.org/licenses/by/4.0/'),
  (202, 'urn:lsid:ipni.org:names:family:plantaginaceae', 'Plantaginaceae', 'FAMILY', 'Plantaginaceae', null, 'Plantae', 'Accepted', 100, 'http://creativecommons.org/licenses/by/4.0/'),
  (203, 'urn:lsid:ipni.org:names:family:poaceae', 'Poaceae', 'FAMILY', 'Poaceae', null, 'Plantae', 'Accepted', 100, 'http://creativecommons.org/licenses/by/4.0/'),
  (204, 'urn:lsid:ipni.org:names:family:synonymaceae', 'Synonymaceae', 'FAMILY', 'Synonymaceae', null, 'Plantae', 'Synonym', 100, 'http://creativecommons.org/licenses/by/4.0/'),
  (210, 'urn:lsid:ipni.org:names:genus:delonix', 'Delonix', 'GENUS', 'Fabaceae', 'Delonix', 'Plantae', 'Accepted', 100, 'http://creativecommons.org/licenses/by/4.0/'),
  (211, 'urn:lsid:ipni.org:names:genus:digitalis', 'Digitalis', 'GENUS', 'Plantaginaceae', 'Digitalis', 'Plantae', 'Accepted', 100, 'http://creativecommons.org/licenses/by/4.0/'),
  (212, 'urn:lsid:ipni.org:names:genus:passiflora', 'Passiflora', 'GENUS', 'Passifloraceae', 'Passiflora', 'Plantae', 'Accepted', 100, 'http://creativecommons.org/licenses/by/4.0/');
