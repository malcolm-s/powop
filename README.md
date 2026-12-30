Plants of the World Online
===

Plants of the World Online Portal is a global, online, biodiversity information resource. This repository contains the code for the data model, harvester and web portal.

The POWO code powers:
* [**Plants of the World Online**](http://powo.science.kew.org)
* [**World Flora Online** (in development)](http://worldfloraonline.org/)

Developing
---

The easiest way to run the POWO app is using `docker-compose`. In order to do this you need to run the following to build images for the different modules:

```
mvn install
```

Once this is done you can run the following to start the application

```
docker-compose up
```

### Initial setup

Once you have the application up and running you will need to load some data to interact with. To do this:

1. Go to `http://localhost:10081/admin/resources` and log in with username `admin` and password `password`
2. Go to `http://localhost:10081/admin/config` and import the `powo-harvest/local-development-data-configuration.json` file
3. Go to `http://localhost:10081/admin/runs` and click `Harvest all` [Note: if you want images in search results, first follow the Images instructions below]

This loads a subset of the full data onto your development machine. It can take several hours to complete.

### Making changes

If any module dependencies have been updated (e.g. after running `git pull`) rebuild your local modules using:

```
mvn install
```

After making changes to a specific module you can rebuild just that module using the following commands (using the relevant Maven module e.g. `powo-portal`):

```
mvn prepare-package -pl powo-portal
mvn package -pl powo-static
```

Then you can restart that service using the following command (using the relevant service name defined in `docker-compose.yaml` e.g. `portal`):

```
docker-compose up portal
```

You can run services that change infrequently in the background to simplify this process and make startup easier:

```
docker-compose up -d db harvester solr geoserver geodb
```

Then restarting only the services you need:

```
docker-compose up portal ingress
```


#### Making changes to the frontend

First, start all the docker services with `docker-compose up -d`.

If you make changes to the frontend handlebars templates you will need to rebuild `powo-portal`:

```
mvn package -pl powo-portal -Ddockerfile.skip
```

If you are working mainly on the frontend JS or CSS, you can use the following command to start automatic asset recompilation and browser reload:

```
# If yarn not installed globally
npm i -g yarn

# Then start automatic asset compilation
cd powo-portal/src/main/frontend
yarn dev

# Connect to a different backend, for developing an alternative POWO site
yarn dev --backend-port=20080
```

### Run the portal without Docker (preview)

For a local preview you can run the portal directly with MariaDB and Solr. This does not need Docker or the prebuilt images. The script downloads the tools into `/tmp/powo-preview`, starts MariaDB and Solr, and starts the portal with the acceptance fixture data:

```
bin/preview.sh
```

The portal runs on http://localhost:3000. Use `bin/preview.sh --build` to rebuild the portal and frontend assets first, `bin/preview.sh --restart` to restart the portal, and `bin/preview.sh --stop` to stop the services.

### Browser acceptance tests

`powo-acceptance` contains Playwright browser tests written in Java. They test the running stack through the ingress and do not run in the normal Maven build. CI starts MariaDB, Solr, the harvester JAR, the portal JAR and nginx, then runs:

```
mvn -Pacceptance -pl powo-acceptance verify
```

To run the tests locally against the docker-compose stack (ingress on port 10081), install Chromium once and then run the tests:

```
mvn -Pacceptance -pl powo-acceptance exec:java \
  -Dexec.mainClass=com.microsoft.playwright.CLI -Dexec.args="install chromium"
mvn -Pacceptance -pl powo-acceptance verify
```

The portal tests need the data in `powo-acceptance/src/test/resources/portal-fixture.sql` loaded into the database. The tests use `http://127.0.0.1:10081` by default. To use another address, pass `-Dacceptance.baseUrl=http://host:port` to Maven.

### Issues with services hanging

If the `portal` and `harvester` services are hanging and failing to startup, it can be an issue with an unreleased lock on a Liquibase managed table. This can happen when services are stopped and don't properly release the locks. To fix this you can run:

```
docker exec <your_db_container_id> mysql --user=powo --password=powo powo -e "UPDATE DATABASECHANGELOGLOCK SET LOCKED=0, LOCKGRANTED=null, LOCKEDBY=null where ID=1;"
```

This will reset the lock on the db, after that you can stop and restart your containers and they should be OK.


### Images

In order for the app to load images correctly, it needs a CDN key. The steps to do this locally are:

1. Get the CDN key from the POWO team
2. Create a file called `.env` in the root of the project
3. Add the following line, replacing `your_cdn_key` with the actual key:

```
CDN_KEY=your_cdn_key
```

Deployment
===

Deployment for POWO is managed via the [powo-infrastructure](https://gitlab.ad.kew.org/development/powop-infrastructure) repository. Please refer to that for all deployment documentation.
