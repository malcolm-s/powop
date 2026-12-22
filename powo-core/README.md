# POWO Model

This module holds the core data model for the POWO project including entity mappings and service definitions.

## Data

The main entity model revolves around `Taxon` which maps to a taxon in a Darwin Core Archive. All data loaded from DWCA is linked to a taxon.

An `Organisation` contributes data to a `Taxon` via the `Resource` it uploads. This data is ingested in the harvesting process that is run by the `powo-harvest` module.

The `Resource` also stores the required information to ingest it, including:
- the organisation it is from
- the URL location of the archive
- options that choose which content it imports

Job parameters are derived from these options when a job starts. See [Harvest Data Model](../powo-harvest/doc/DataModel.md) for details.

See [Data Mapping](./doc/DataMapping.md) for fine detailed information about what Darwin Core terms map to entity fields.
