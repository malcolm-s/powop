#!/usr/bin/env bash
#
# Run the portal for local preview without Docker.
#
# This downloads a JDK, Maven, MariaDB and Solr into a temporary folder,
# initialises a MariaDB database with the acceptance fixture data, starts
# Solr with the powo core configuration, and starts the portal on PORT.
#
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
RUN="${POWO_PREVIEW_DIR:-/tmp/powo-preview}"
TOOLS="${POWO_TOOLS_DIR:-$RUN/tools}"
PORT="${PORT:-3000}"
SOLR_PORT="${SOLR_PORT:-18983}"
DB_PORT="${DB_PORT:-13306}"
SITE_VARIANT="${SITE_VARIANT:-PowoSite}"

BUILD=false
RESTART=false
STOP=false

usage() {
  cat <<'EOF'
Start the portal for local preview without Docker.

Usage: bin/preview.sh [options]

Options:
  --build      build the portal JAR and frontend assets first
  --restart    restart the portal if it is already running
  --stop       stop the portal, Solr and MariaDB
  -h, --help   show this help

Environment:
  PORT               portal port (default 3000)
  SITE_VARIANT       site to run, e.g. PowoSite or ColPlantASite (default PowoSite)
  POWO_PREVIEW_DIR   runtime folder (default /tmp/powo-preview)
  POWO_TOOLS_DIR     tools folder (default POWO_PREVIEW_DIR/tools)
EOF
}

for arg in "$@"; do
  case "$arg" in
    --build) BUILD=true ;;
    --restart) RESTART=true ;;
    --stop) STOP=true ;;
    -h|--help) usage; exit 0 ;;
    *) echo "Unknown option: $arg" >&2; usage >&2; exit 2 ;;
  esac
done

mkdir -p "$RUN" "$TOOLS"

JDK="$TOOLS/jdk"
MAVEN="$TOOLS/maven"
MARIADB="$TOOLS/mariadb"
SOLR="$TOOLS/solr"
SYSLIBS="$TOOLS/syslibs"
MARIADB_DATA="$RUN/mariadb-data"
MARIADB_CNF="$RUN/my.cnf"
MARIADB_PID="$RUN/mariadb.pid"
SOLR_HOME="$RUN/solr-home"
PORTAL_PID="$RUN/portal.pid"
SQL_RUNNER="$RUN/SqlRunner.java"
JDBC_JAR="$(find "$HOME/.m2/repository/org/mariadb/jdbc/mariadb-java-client" -name 'mariadb-java-client-*.jar' 2>/dev/null | head -1 || true)"

download() {
  if [ ! -s "$2" ]; then
    echo "Downloading $1"
    curl -fsSL --retry 3 --retry-delay 2 -o "$2" "$1"
  fi
}

unpack() {
  mkdir -p "$2"
  if [ ! -e "$2/.unpacked" ]; then
    tar -xzf "$1" -C "$2" --strip-components=1
    touch "$2/.unpacked"
  fi
}

ensure_tools() {
  if [ ! -x "$JDK/bin/java" ]; then
    download "https://api.adoptium.net/v3/binary/latest/17/ga/linux/x64/jdk/hotspot/normal/eclipse" "$RUN/jdk.tar.gz"
    unpack "$RUN/jdk.tar.gz" "$JDK"
  fi
  if [ ! -x "$MAVEN/bin/mvn" ]; then
    download "https://archive.apache.org/dist/maven/maven-3/3.9.9/binaries/apache-maven-3.9.9-bin.tar.gz" "$RUN/maven.tar.gz"
    unpack "$RUN/maven.tar.gz" "$MAVEN"
  fi
  if [ ! -x "$MARIADB/bin/mariadbd" ]; then
    download "https://archive.mariadb.org/mariadb-10.11.6/bintar-linux-systemd-x86_64/mariadb-10.11.6-linux-systemd-x86_64.tar.gz" "$RUN/mariadb.tar.gz"
    unpack "$RUN/mariadb.tar.gz" "$MARIADB"
  fi
  if [ ! -x "$SOLR/bin/solr" ]; then
    download "https://archive.apache.org/dist/lucene/solr/8.11.2/solr-8.11.2.tgz" "$RUN/solr.tgz"
    unpack "$RUN/solr.tgz" "$SOLR"
  fi
  # PhantomJS (used by gulp to rasterise SVG images) needs these libraries
  # when the machine does not have the fontconfig packages installed.
  if [ ! -f "$SYSLIBS/usr/lib/x86_64-linux-gnu/libfontconfig.so.1" ]; then
    mkdir -p "$RUN/debs" "$SYSLIBS"
    (
      cd "$RUN/debs"
      curl -fsSL --retry 3 -O "http://archive.ubuntu.com/ubuntu/pool/main/f/fontconfig/libfontconfig1_2.15.0-1.1ubuntu2_amd64.deb"
      curl -fsSL --retry 3 -O "http://security.ubuntu.com/ubuntu/pool/main/f/freetype/libfreetype6_2.13.2+dfsg-1ubuntu0.2_amd64.deb"
      curl -fsSL --retry 3 -O "http://security.ubuntu.com/ubuntu/pool/main/libp/libpng1.6/libpng16-16t64_1.6.43-5ubuntu0.7_amd64.deb"
      for deb in ./*.deb; do dpkg-deb -x "$deb" "$SYSLIBS"; done
    )
  fi
  if [ ! -f "$SYSLIBS/fonts.conf" ]; then
    cat > "$SYSLIBS/fonts.conf" <<EOF
<?xml version="1.0"?>
<!DOCTYPE fontconfig SYSTEM "urn:fontconfig:fonts.dtd">
<fontconfig>
  <dir>/usr/share/fonts</dir>
  <cachedir>$RUN/fontconfig-cache</cachedir>
</fontconfig>
EOF
    mkdir -p "$RUN/fontconfig-cache"
  fi
}

build_env() {
  export JAVA_HOME="$JDK"
  export PATH="$JDK/bin:$MAVEN/bin:$PATH"
  export LD_LIBRARY_PATH="$SYSLIBS/usr/lib/x86_64-linux-gnu${LD_LIBRARY_PATH:+:$LD_LIBRARY_PATH}"
  export OPENSSL_CONF=/dev/null
  export FONTCONFIG_FILE="$SYSLIBS/fonts.conf"
  export YARN_INSTALL_ARGS="install --pure-lockfile --network-timeout 600000"
}

ensure_build() {
  if [ "$BUILD" = true ] || [ ! -f "$ROOT/powo-portal/target/powo-portal.jar" ]; then
    echo "Building powo-portal and frontend assets"
    build_env
    (cd "$ROOT" && mvn -B -pl powo-portal -am package -DskipTests -Dspotbugs.skip=true -Ddockerfile.skip=true -Ddockerfile.push.skip=true > "$RUN/mvn.log" 2>&1) || {
      echo "Build failed. See $RUN/mvn.log" >&2
      tail -20 "$RUN/mvn.log" >&2
      exit 1
    }
  fi
  JDBC_JAR="$(find "$HOME/.m2/repository/org/mariadb/jdbc/mariadb-java-client" -name 'mariadb-java-client-*.jar' 2>/dev/null | head -1 || true)"
  if [ -z "$JDBC_JAR" ]; then
    build_env
    (cd "$ROOT" && mvn -B -q dependency:get -Dartifact=org.mariadb.jdbc:mariadb-java-client:3.5.11 > "$RUN/mvn-dependency.log" 2>&1)
    JDBC_JAR="$(find "$HOME/.m2/repository/org/mariadb/jdbc/mariadb-java-client" -name 'mariadb-java-client-*.jar' 2>/dev/null | head -1 || true)"
  fi
  if [ -z "$JDBC_JAR" ]; then
    echo "Could not find the MariaDB JDBC driver in $HOME/.m2" >&2
    exit 1
  fi
}

write_sql_runner() {
  cat > "$SQL_RUNNER" <<'EOF'
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;

public class SqlRunner {
  public static void main(String[] args) throws Exception {
    var port = System.getenv().getOrDefault("DB_PORT", "13306");
    var setup = args.length > 0 && "--setup".equals(args[0]);
    var db = setup ? "mysql" : "powo";
    var url = "jdbc:mariadb://127.0.0.1:" + port + "/" + db + "?allowMultiQueries=true";
    try (var connection = DriverManager.getConnection(url, setup ? "root" : "powo", setup ? "" : "powo");
         var statement = connection.createStatement()) {
      if (setup) {
        statement.execute("CREATE DATABASE IF NOT EXISTS powo CHARACTER SET utf8mb3");
        statement.execute("CREATE USER IF NOT EXISTS 'powo'@'%' IDENTIFIED BY 'powo'");
        statement.execute("GRANT ALL ON powo.* TO 'powo'@'%'");
        statement.execute("FLUSH PRIVILEGES");
      } else {
        statement.execute(Files.readString(Path.of(args[0])));
      }
    }
  }
}
EOF
}

db_port_open() {
  (exec 3<>"/dev/tcp/127.0.0.1/$DB_PORT") 2>/dev/null
}

stop_portal() {
  if [ -f "$PORTAL_PID" ]; then
    local pid="$(cat "$PORTAL_PID")"
    kill "$pid" 2>/dev/null || true
    for _ in $(seq 1 30); do
      kill -0 "$pid" 2>/dev/null || break
      sleep 1
    done
    rm -f "$PORTAL_PID"
  fi
}

stop_services() {
  stop_portal()
  if [ -x "$SOLR/bin/solr" ] && curl -fsS -m 2 "http://127.0.0.1:$SOLR_PORT/solr/powop/select?q=*:*&wt=json" >/dev/null 2>&1; then
    JAVA_HOME="$JDK" PATH="$JDK/bin:$PATH" SOLR_ULIMIT_CHECKS=false "$SOLR/bin/solr" stop -p "$SOLR_PORT" >/dev/null 2>&1 || true
  fi
  if [ -f "$MARIADB_PID" ]; then
    kill "$(cat "$MARIADB_PID")" 2>/dev/null || true
    rm -f "$MARIADB_PID"
  fi
  for _ in $(seq 1 20); do
    if ! db_port_open && ! curl -fsS -m 1 "http://127.0.0.1:$PORT/ping" >/dev/null 2>&1; then
      break
    fi
    sleep 1
  done
  echo "Stopped preview services."
}

start_mariadb() {
  if ! db_port_open; then
    if [ ! -d "$MARIADB_DATA/mysql" ]; then
      echo "Initialising MariaDB data"
      "$MARIADB/scripts/mariadb-install-db" --no-defaults --basedir="$MARIADB" --datadir="$MARIADB_DATA" \
        --lower-case-table-names=1 --auth-root-authentication-method=normal --skip-test-db > "$RUN/mariadb-install.log" 2>&1
    fi
    cat > "$MARIADB_CNF" <<EOF
[mysqld]
basedir=$MARIADB
datadir=$MARIADB_DATA
socket=$RUN/mariadb.sock
pid-file=$MARIADB_PID
port=$DB_PORT
bind-address=127.0.0.1
lower_case_table_names=1
character-set-server=utf8mb3
collation-server=utf8mb3_general_ci
default-storage-engine=myisam
max_allowed_packet=32M
log-error=$RUN/mariadb.log
EOF
    nohup "$MARIADB/bin/mariadbd" --defaults-file="$MARIADB_CNF" > "$RUN/mariadb-stdout.log" 2>&1 &
    for _ in $(seq 1 60); do
      db_port_open && break
      sleep 1
    done
  fi
  if ! db_port_open; then
    echo "MariaDB did not start. See $RUN/mariadb.log" >&2
    exit 1
  fi
  for _ in $(seq 1 30); do
    if DB_PORT="$DB_PORT" "$JDK/bin/java" -cp "$JDBC_JAR" "$SQL_RUNNER" --setup > "$RUN/setup.log" 2>&1; then
      break
    fi
    sleep 1
  done
  if ! DB_PORT="$DB_PORT" "$JDK/bin/java" -cp "$JDBC_JAR" "$SQL_RUNNER" --setup > "$RUN/setup.log" 2>&1; then
    echo "Could not create the powo database. See $RUN/setup.log" >&2
    exit 1
  fi
}

start_solr() {
  if ! curl -fsS -m 2 "http://127.0.0.1:$SOLR_PORT/solr/powop/select?q=*:*&wt=json" >/dev/null 2>&1; then
    if [ ! -f "$SOLR_HOME/powop/conf/managed-schema" ] && [ ! -f "$SOLR_HOME/powop/conf/schema.xml" ]; then
      mkdir -p "$SOLR_HOME/powop/lib"
      cp "$SOLR/server/solr/solr.xml" "$SOLR_HOME/"
      cp -r "$ROOT/powo-solr/powop/conf" "$SOLR_HOME/powop/"
      cp "$ROOT/powo-solr/powop/core.properties" "$SOLR_HOME/powop/"
      cp "$ROOT/powo-solr/lib/jts-1.14.jar" "$SOLR_HOME/powop/lib/"
    fi
    echo "Starting Solr on port $SOLR_PORT"
    JAVA_HOME="$JDK" PATH="$JDK/bin:$PATH" SOLR_ULIMIT_CHECKS=false \
      "$SOLR/bin/solr" start -p "$SOLR_PORT" -s "$SOLR_HOME" -m 512m > "$RUN/solr-start.log" 2>&1
    for _ in $(seq 1 90); do
      curl -fsS -m 2 "http://127.0.0.1:$SOLR_PORT/solr/powop/select?q=*:*&wt=json" >/dev/null 2>&1 && break
      sleep 2
    done
  fi
  if ! curl -fsS -m 2 "http://127.0.0.1:$SOLR_PORT/solr/powop/select?q=*:*&wt=json" >/dev/null 2>&1; then
    echo "Solr did not start. See $RUN/solr-start.log" >&2
    exit 1
  fi
  curl -fsS -X POST "http://127.0.0.1:$SOLR_PORT/solr/powop/update?commit=true" \
    -H "Content-Type: application/json" -d '{"delete":{"query":"*:*"}}' > /dev/null
  curl -fsS -X POST "http://127.0.0.1:$SOLR_PORT/solr/powop/update?commit=true" \
    -H "Content-Type: application/json" --data-binary @"$ROOT/powo-acceptance/src/test/resources/solr-browse.json" > /dev/null
}

load_fixture() {
  DB_PORT="$DB_PORT" "$JDK/bin/java" -cp "$JDBC_JAR" "$SQL_RUNNER" \
    "$ROOT/powo-acceptance/src/test/resources/portal-fixture.sql"
}

start_portal() {
  if [ "$RESTART" = true ]; then
    stop_portal
  elif curl -fsS -m 2 "http://127.0.0.1:$PORT/ping" >/dev/null 2>&1; then
    echo "Portal is already running on port $PORT (use --restart to restart it)."
    load_fixture
    echo "Preview ready: http://127.0.0.1:$PORT"
    return
  fi
  echo "Starting portal on port $PORT as $SITE_VARIANT"
  nohup env \
    JAVA_HOME="$JDK" PATH="$JDK/bin:$PATH" \
    PORTAL_STATIC_DIR="$ROOT/powo-portal/src/main/frontend/dist" \
    DEVELOPMENT_MODE=true \
    JDBC_DRIVER_URL="jdbc:mariadb://127.0.0.1:$DB_PORT/powo" \
    JDBC_DRIVER_USERNAME=powo \
    JDBC_DRIVER_PASSWORD=powo \
    SOLR_URL="http://127.0.0.1:$SOLR_PORT/solr/powop" \
    SOLR_INDEXING_ENABLED=false \
    SERVER_PORT="$PORT" \
    SITE_VARIANT="$SITE_VARIANT" \
    "$JDK/bin/java" -Djava.awt.headless=true -Xmx1500m -jar "$ROOT/powo-portal/target/powo-portal.jar" \
    > "$RUN/portal.log" 2>&1 &
  echo $! > "$PORTAL_PID"
  for _ in $(seq 1 90); do
    curl -fsS -m 2 "http://127.0.0.1:$PORT/ping" >/dev/null 2>&1 && break
    if ! kill -0 "$(cat "$PORTAL_PID")" 2>/dev/null; then
      break
    fi
    sleep 2
  done
  if ! curl -fsS -m 2 "http://127.0.0.1:$PORT/ping" >/dev/null 2>&1; then
    echo "Portal did not start. See $RUN/portal.log" >&2
    tail -30 "$RUN/portal.log" >&2
    exit 1
  fi
  load_fixture
  echo "Preview ready: http://127.0.0.1:$PORT"
}

if [ "$STOP" = true ]; then
  stop_services
  exit 0
fi

ensure_tools
ensure_build
write_sql_runner
start_mariadb
start_solr
start_portal
