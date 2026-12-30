# Darwin Core import pipeline rework

Draft design note. Nothing in this file is implemented yet.

## Why change it

The Darwin Core import works, but it is hard to change, hard to reason about and slow on large references.

- `DarwinCoreArchiveHarvestingJobConfiguration` is about 976 lines. It repeats the same reader, tokenizer, line mapper, field mapper and step beans for ten content types.
- The processors and field mappers use deep inheritance. Processors also act as listeners to reset their chunk maps. Spring Batch does not need this.
- `DarwinCoreArchiveHarvestingJob` and `StepRunner` replace the normal Spring Batch job flow. The order of steps and the skip rules live in Java code.
- Reference import is very slow and uses a lot of memory. `Performance.md` already notes that taxon objects are not released.
- Derived data is split in three places. `CalculateDerivedProperties` exists but is not part of a full run. Top images are calculated in the portal and again while indexing. Reindex is a separate job at the end.
- `HarvestRunService` keeps a serial queue in memory. It has no concept of pipeline stages, so parallel work is hard to add.

## Goals

1. Make the import job small and easy to read.
2. Remove inheritance from readers, mappers, processors and writers. Use small classes and composition.
3. Fix the reference import memory and speed problem.
4. Separate import, database-derived data and search indexing into clear stages.
5. Make it easy to add a post-import job, starting with top images.
6. Allow later parallel work without another rewrite.
7. Keep Spring Batch, the batch tables, the API, the admin pages and the job names where possible.

## Target pipeline

| Stage | Work | Writes to | When |
|---|---|---|---|
| 1. Import resources | One job per resource. Imports names, taxonomy links and content files. | Database | In order: names, taxonomy, content only. |
| 2. Build derived data | Global jobs after all imports. For example derived taxon fields and top images. | Database | Once, after stage 1. |
| 3. Index search data | Reindex taxa, optimise the index and build suggesters. | Solr | Once, after stage 2. |

A `PipelineRun` object should build this plan from stage definitions. The admin page and API can still start one resource, the full pipeline or only the reindex. A full run includes stage 2 and stage 3. A single resource run stops after stage 1 unless the operator asks for more.

The failure policy must be explicit. Today the next job starts after a finished job, and a failed job is handled inside the launcher. Decision: if a resource job fails, the run stops. The runner does not start the next resource.

## A smaller Spring Batch job

Use the standard Spring Batch job and flow builders. Delete the custom `AbstractJob` and `StepRunner` where standard flow control can do the same work.

- The `NOT_MODIFIED` download result becomes a flow transition to the cleanup step.
- The taxon handling mode becomes one decider: names step, taxonomy step or skip.
- File steps come from a registry of `ImportFileDefinition` records. One definition holds the key, the record type, the execution-context prefix, the file metadata names, the mapper and the processor. A factory creates the reader, line mapper, mapper, processor, writer and step.
- The extension step skip rules can be handled in one of two ways:
  - Recommended: the step always exists, and its reader returns no rows when the file is absent or the mode is skip. The job flow stays linear and easy to read. Skipped steps show as completed with zero reads.
  - Other choice: a decider before each step leaves skipped steps out of the history. This is more exact, but the flow graph becomes larger and harder to read.
- Execution-context keys use the definition prefix, so typos between the metadata reader and the step beans go away.
- A new content type needs one definition, one mapper and one processor. It does not need ten beans and edits in the custom job class.

Keep the job name `DarwinCoreArchiveHarvesting` and the existing step names. Batch history and the admin pages use them.

## Read, map, process, write without inheritance

### Read and map

Use one generic reader setup for every Darwin Core file. It reads a row into a small neutral row object: field names, default values and values as strings. A per-record mapper turns that row into a record value. The mapper is a plain class or function with no base class.

Shared terms such as licence, created and modified are mapped by a helper that is called explicitly. Taxon ID parsing is also a helper. Each mapper keeps its switch on terms, because that switch is the clear list of supported fields.

### Process

Use one small processor class per record type. Each class has a `process` method and uses shared collaborator objects:

- `TaxonResolver` finds taxon IDs without loading a full taxon graph where not needed.
- `ResourceContext` holds the source organisation, resource and line number.
- `RecordUpserter` handles lookup, authority check, unmodified check, create, update and validation.
- `AuthorityLinker` writes taxon-to-organisation links in one place.

No processor extends another processor. No processor also acts as a chunk listener. A small step listener handles line counting and clears per-chunk state.

### Write

Use two shared writer types:

- An entity writer for normal rows. It persists new entities and updates existing ones, then clears the persistence context after each chunk.
- A link writer for many-to-many rows such as `Taxon_Reference` and `taxon_organisation`. It writes pairs of IDs with JDBC batching.

Processors return a small result: the entity plus any link rows. Writers do not merge large object graphs.

## Reference import fix

This should be the first delivery because it gives the largest win and does not need the full rework.

Likely causes, to confirm with a heap dump and a profiler:

- `NonOwnedProcessor` loads a full `Taxon` for every reference row and calls `addAuthorityToTaxonAndRelatedTaxa`. That touches the accepted name, parent and authority collections.
- It then reads `Reference.taxa`, a lazy many-to-many set, and adds the taxon. `Reference.taxa` has `CascadeType.PERSIST` and `CascadeType.MERGE`.
- `JpaItemWriter` merges each item. Merging a reference walks its whole taxon set. A common reference can belong to a very large number of taxa.
- The reference step uses chunks of 10,000 rows. Taxa and references stay in the persistence context until the chunk ends.
- `ReferenceRepository.findByBibliographicCitation` queries `Reference.bibliographicCitation`. That column is `longtext` and has no index. Only `Reference.identifier` has a unique index. A lookup without an identifier can scan the table.

Target design:

1. Do not load or merge the taxon graph for reference rows. Map a row to a reference value plus a taxon identifier.
2. Write `Reference` rows with the normal entity writer. Never cascade a merge through `taxa`.
3. Resolve taxon IDs with a light query or cache. Write `(referenceId, taxonId)` pairs to `Taxon_Reference` with a duplicate-safe batch insert.
4. Move authority linking out of each extension row. Do it once per resource taxon set, also with duplicate-safe join rows. This removes taxon row updates from content steps and helps later parallelism.
5. Use smaller, configurable chunks for reference and other link-heavy files.
6. Check whether citation lookup is really needed on large files. If it is, add an indexed hash column for the citation instead of scanning `longtext`.

Other non-owned types (`Image`, `TypeAndSpecimen`, `Concept`) use the same link pattern, so the link writer should be shared.

Measure before and after on a large archive. A useful test seeds one reference linked to many taxa and checks both wall time and heap use.

## Post-import work

### Derived taxon fields

`CalculateDerivedProperties` already exists. Add it to stage 2 of a full run. Decide whether it updates all taxa or only taxa touched by the run. A full rebuild is simpler; a touched-taxa run needs a list or marker.

### Top images

Move top image selection out of the request path. Add one handler that defines the rule: which taxa need top images, the order and the limit. Then add a stage 2 job that computes the result once and stores it.

Preferred storage: a `taxon_top_image` table with taxon, image and position columns. A separate table keeps the rule clear and lets the order be stored. The portal and `TaxonSolrInputDocument` then read stored images instead of calling `ImageService.getTopImages` on every request or indexing pass.

The job must run after all content imports, because images can come from any resource. Each full run can rebuild the table. The portal keeps the current query only as a fallback for local development, if needed.

Decision: keep the current rule. Top images apply only to family and genus taxa.

## Orchestration and concurrency

Replace the ad-hoc queue with a `PipelineRun` that contains ordered stages and jobs. Keep run state in memory at first, because the batch tables already hold job history. Moving run state to the database can be a later step if restarts must resume a run.

Concurrency can then be enabled in two places:

- Between resources in the same stage. The existing job launcher already has a thread pool. Add a configurable worker limit per stage. Names still run before taxonomy, and taxonomy before content. Resources in the same phase may still share taxa or references, so start with one worker and measure database contention.
- Inside one resource, after the core taxon step. Extension files mostly write different tables and join tables. They can run as parallel Spring Batch flows once they do not update taxon rows. Moving authority linking to its own step and using duplicate-safe link writes makes those steps independent. Use Spring Batch flow splits and its task executor, not threads inside processors.

Keep both parallel options off by default. Turn them on after the import is clean and measured.

## Options

### Option A: Minimal refactor

Fix reference import, remove inheritance where it causes pain, and generate repeated beans from a registry. Keep the custom job class and the current queue.

- Good: small change, low risk, faster to deliver.
- Weak: custom job flow and stage separation remain. Parallel work still needs another change.

### Option B: Staged rework (recommended)

Do the rework in four independent deliveries:

1. Replace generic bean repetition and inheritance with definitions, plain processors and standard Spring Batch flow. Keep the same outputs, job name and step names. Let processors return a record plus link rows, and add shared writer interfaces. This prepares the ground for the reference fix.
2. Fix reference import with the record and link writers. Measure memory and time.
3. Add the pipeline stages, include derived fields, and add stored top images. Portal and Solr read the stored values.
4. Add optional parallel execution for resource phases and extension flows behind settings.

- Good: each delivery is useful and testable, no big-bang rewrite, meets all goals.
- Weak: touches most of the job area over several changes.

### Why the reference fix comes second

The reference fix touches the shared base classes, mainly `NonOwnedProcessor`. Four record types use that class today. A fix in the current code would change this base class, and then the inheritance cleanup would move or replace the same code. This is extra work and extra risk.

After delivery 1, the reference processor is a small class of its own. The link writer already exists for many-to-many rows. The reference fix then changes only the reference path and the shared link writer.

The cost of this order is that large reference imports stay slow during delivery 1. A small temporary change, such as a smaller reference chunk, can reduce pressure if needed. It is not a real fix. Keep delivery 1 small and keep the parity tests green.

### Option C: New pipeline service

Build a separate job and pipeline engine outside Spring Batch.

- Good: full control over schedules and concurrency.
- Weak: duplicates batch history, retries and job state. Too much cost for the current need.

## Checks and tests

- Keep the sample archive integration tests and add a parity check: before and after the rework, import the same archives and compare row counts and key field values in the imported tables.
- Add a reference test with one reference shared by many taxa. It should assert the link rows and catch graph loading with a heap or query-count check.
- Add tests for skipped and missing files, `NOT_MODIFIED`, restart after failure and the taxon mode branch.
- Add top image tests: compute and store a result, read it from the portal, and check that the Solr document uses the same images.
- Test parallel runs only after the sequential path is stable. Check for duplicate link rows and deadlocks.
- Measure on a large archive before turning on parallel workers.

## Decisions

1. Top images keep the current rule: family and genus taxa only.
2. If a resource job fails, the run stops.
3. Parallelism comes after the import is clean. The design keeps room for it, but no parallel work starts yet.
4. The order is: remove inheritance and define the new job structure first, fix reference import second, add pipeline stages and top images third, try concurrency last.
