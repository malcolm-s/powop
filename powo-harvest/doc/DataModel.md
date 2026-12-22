# Harvest data model

## Why simplify

The old model had `Resource`, `JobConfiguration` and `JobList`.
`JobConfiguration` copied run options into job parameters.
`JobList` put jobs in a fixed order and stored the schedule and run state.

This model looked flexible, but the harvest is not flexible:

- A resource is the only thing that can be harvested.
- Names must be imported before taxonomy.
- Content needs a taxon that already exists.
- The index is rebuilt after the harvest.
- Operators always run all resources in the same order.
- Operators do not use schedules.
- Operators only pick a subset of resources in development.

The job and list tables also duplicated state that Spring Batch already keeps.
This caused two sources of truth for status and exit code.

## What the system does

There is one harvest operation for each resource.
The operation reads one Darwin Core archive.
It handles the core taxon file and a set of extension files.

The operation has a fixed step order.
The resource options only choose which steps run:

1. Names resources.
2. Taxonomy resources.
3. Content-only resources.
4. Reindex all taxa.

Taxonomy needs the names that step 1 created.
Content needs the taxa that steps 1 and 2 created.
Reindex needs all imported data.

## Entities

The registry has two entities.

### Organisation

The authority that publishes one or more resources.
It keeps the current metadata fields: title, abbreviation, description,
bibliographic citation, subject, creator and publisher details.

### Resource

The only harvest unit. It belongs to one organisation.

| Field                 | Meaning                                                                 |
|-----------------------|-------------------------------------------------------------------------|
| `identifier`          | Stable key. It does not change after creation.                          |
| `title`               | Operator-facing name.                                                   |
| `uri`                 | URL of the Darwin Core archive.                                         |
| `organisation`        | The authority that owns the resource.                                   |
| `taxonMode`           | `NAMES`, `TAXONOMY` or `NONE`. `NONE` means content only.               |
| `imagePrefix`         | Optional URL prefix for image identifiers.                              |
| `skippedContentTypes` | Extension types that the resource does not import. Empty means all.     |

The old `resourceType` and `jobId` fields are removed.
The old `jobConfiguration` relation is removed.
Only Darwin Core archives are harvested today, so the resource type field had no
use.

## Content types

A resource declares which content it does not import.
The set uses record type names:

`Concept`, `Description`, `Distribution`, `Identification`, `Identifier`,
`Image`, `MeasurementOrFact`, `Reference`, `TypeAndSpecimen`, `VernacularName`.

This replaces the many `*.processing.mode` and `skip.indexing` parameters that
an operator had to edit by hand.

The harvest job still checks the archive metadata for each file.
If a declared file is not in the archive, its step does not run.

Trade-off: a resource can be wrong about its content.
If the archive adds a new file, the operator must remove that type from the skip
list. If the archive removes a file, the job skips the step safely.
The alternative was the old behaviour: the job always tried every file, and
every resource carried a long list of processing parameter overrides.

## Job parameters

Job parameters are derived when a job starts. They are not stored.

`JobRequestFactory` builds the request from the resource and its organisation:

- `authority.name` from the organisation identifier.
- `authority.uri` from the resource URI.
- `resource.identifier` from the resource identifier.
- `prefix` from `imagePrefix` or an empty string.
- `taxon.processing.mode` from `taxonMode`.
- One processing mode per content type from `skippedContentTypes`.

`attempt` is added to every launch so that Spring Batch creates a new job
instance.

## Run order and run state

There is no `JobConfiguration` and no `JobList`.

A full run builds a queue from the resource list in this order:

1. `taxonMode = NAMES`.
2. `taxonMode = TAXONOMY`.
3. `taxonMode = NONE`.
4. The reindex job.

Resources in each group are sorted by title, then identifier.

`HarvestRunService` launches one job at a time.
A completion listener starts the next job.
The queue is held in memory, so an application restart stops an active run.
Run state is not copied to the database.
Spring Batch is the only source of run state.

Only one harvest can run at a time. A new request returns HTTP 409 while a run
is active.
An operator can also run one resource or only the reindex.

## API

All endpoints are under `/api/1`.

| Method | Path                                   | Purpose                                |
|--------|----------------------------------------|----------------------------------------|
| POST   | `/job/run`                             | Run all resources, then reindex.       |
| POST   | `/job/reindex`                         | Run the reindex job.                   |
| GET    | `/job/running`                         | Show whether a run is active.          |
| POST   | `/resource/{identifier}/run`           | Run one resource.                      |
| GET    | `/job/runs`                            | List recent job executions.            |
| GET    | `/job/runs/{id}`                       | Show one execution with its steps.     |
| GET    | `/data`                                | Export organisations and resources.    |
| POST   | `/data`                                | Import organisations and resources.    |

The old `/job/configuration` and `/job/list` endpoints are removed.

## Export and import

The export format is now the organisation tree:

```json
{
  "organisations": [
    {
      "identifier": "example",
      "title": "Example",
      "resources": [
        {
          "identifier": "example-names",
          "title": "Example names",
          "uri": "https://example.org/names.zip",
          "taxonMode": "NAMES",
          "skippedContentTypes": ["Reference"]
        }
      ]
    }
  ]
}
```

Old exports contain `jobConfigurations` and `jobLists`.
They are not supported by the new import.
Load old data through the database migration, or rewrite the file.

## Database migration

Liquibase changelog `2.2.0.xml` does the migration:

1. Adds `taxonMode` and `imagePrefix` to `resource`.
2. Creates `resource_skipped_content_types`.
3. Copies options from `jobconfiguration_parameters` to each resource.
4. Drops the job configuration and job list tables.
5. Drops `jobConfiguration_id`, `jobId` and `resourceType` from `resource`.

The copy step maps `IMPORT_NAMES` to `NAMES` and `IMPORT_TAXONOMY` to
`TAXONOMY`.
Any `SKIP_*` parameter becomes a skipped content type.

## Dashboard

The dashboard is now a set of server-rendered JTE pages in `powo-harvest`.
The old Vue dashboard is removed.

The pages are:

- Resources: list of all resources in run order, create, edit, delete and run.
- Organisations: list and edit, with the resources of each organisation.
- Runs: recent executions, harvest all and reindex.
- Config: login, export and import.
- No job pages and no job list pages.

The pages live under `/admin` on the harvester context (`/harvester/admin`).
The ingress sends `/admin` to the harvester.
Admin pages use form login with a session.
The JSON API keeps HTTP Basic auth.

## Out of scope

- Schedules and timed runs.
- Custom plans or ordered subsets of resources.
- Other resource types, such as IUCN or GBIF imports.
- Changes to the portal.
