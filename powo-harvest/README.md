# POWO Harvest

This module holds the logic that takes data from a set of Darwin Core Archives and ingests it into POWO - referred to as harvesting.

## Core jobs

At it's core the harvesting involves running Spring Batch jobs - `DarwinCoreArchiveHarvesting` and `Reindex`.

### `DarwinCoreArchiveHarvesting` job

The `DarwinCoreArchiveHarvesting` job downloads an archive specified in the job parameters, extracts it, and then harvests the data. What is harvested depends on:

1. What files the DWCA contains (e.g. an archive may not contain any distributions)
2. What the job parameters are (e.g. the job can specify to import only the names and not the taxonomy)

> Configuration for the job can be found in [DarwinCoreArchiveHarvestingJobConfiguration](./src/main/java/org/powo/harvest/jobconfig/DarwinCoreArchiveHarvestingJobConfiguration.java).

### `Reindex` job

The `Reindex` job uses the data from the database to populate a Solr index.

> Configuration for the job can be found in [ReindexJobConfiguration](./src/main/java/org/powo/harvest/jobconfig/ReindexJobConfiguration.java).

## Managing jobs

A resource is the only harvest unit. Each resource stores its organisation, archive URL and harvest options. A full run builds the order from the resources: names first, then taxonomy, then content only, then a reindex. Operators use the server-rendered admin pages at `/harvester/admin`. The ingress redirects `/admin` to this path. The runs page is at `/harvester/admin/runs`.

Harvest data is stored under `/data/powop` by default. Set `POWOP_DATA_DIR` to use a different directory.

See [Data Model](./doc/DataModel.md) for the model, order rules and API.

## Performance

See [Performance](./doc/Performance.md) for details about keeping the Harvester running fast.
