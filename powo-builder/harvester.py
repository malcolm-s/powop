import datetime
import requests
import time
import os

import logging as log

API_PREFIX = os.getenv('API_PREFIX', 'http://localhost:10080')
API_URL = os.getenv('API_URL', '/harvester/api/1')
API_USERNAME = os.getenv('API_USERNAME', 'admin')
API_PASSWORD = os.getenv('API_PASSWORD', 'password')
ENV = os.getenv('ENVIRONMENT', 'test')
STRICT_ERROR_CHECKING = os.getenv('STRICT_ERROR_CHECKING', False)
DATA_CONFIG_PATH = os.getenv('DATA_CONFIG_PATH')

def _api(method):
    return API_PREFIX + API_URL + method

def _get_data_file():
    if DATA_CONFIG_PATH:
        r = requests.get(DATA_CONFIG_PATH)
        r.raise_for_status()
        return r.json()
    else:
        raise RuntimeError("DATA_CONFIG_PATH must be set")

def load_data_config():
    config = _get_data_file()
    headers = {'Content-Type': 'application/json; charset=utf-8'}
    r = requests.post(_api('/data'), json=config, headers=headers, auth=(API_USERNAME, API_PASSWORD))
    r.raise_for_status()
    log.info("Data configuration loaded")
    return r.json()

def get_data_config():
    r = requests.get(_api('/data'))
    r.raise_for_status()
    return r.json()

def get_runs(limit):
    r = requests.get(_api('/job/runs'), params={'limit': limit})
    r.raise_for_status()
    return r.json()

def run_all():
    runs = get_runs(1)
    baseline = runs[0]['id'] if runs else 0
    r = requests.post(_api('/job/run'), auth=(API_USERNAME, API_PASSWORD))
    r.raise_for_status()
    log.info("Running all resources")
    return baseline

def harvest_running():
    r = requests.get(_api('/job/running'))
    r.raise_for_status()
    return r.json()

def load_data():
    load_data_config()
    baseline = run_all()
    return wait_until_data_loaded(baseline, timeout=datetime.timedelta(hours=48))

def check_job_statuses(baseline):
    runs = [run for run in get_runs(1000) if run.get('id', 0) > baseline]
    if not runs:
        log.error("No harvest jobs were started")
        return False

    failed = [run for run in runs if run.get('status') in ('FAILED', 'ABANDONED', 'STOPPED')]
    if failed:
        descriptions = [run.get('resource') or run.get('job') or str(run.get('id')) for run in failed]
        msg = "Harvester jobs had errors: [%s]" % ', '.join(descriptions)
        if STRICT_ERROR_CHECKING:
            log.critical(msg)
            raise RuntimeError(msg)
        log.error(msg)
    return True

def wait_until_data_loaded(baseline, timeout=None):
    wait = 60
    start = datetime.datetime.now()
    while harvest_running():
        log.info("Waiting for harvest to complete")
        time.sleep(wait)

        delta = datetime.datetime.now() - start
        if timeout is not None and delta > timeout:
            log.error("Not ready after %ds. Timed out" % delta.seconds)
            return False

    if not check_job_statuses(baseline):
        return False

    log.info("Harvest complete")
    return True
