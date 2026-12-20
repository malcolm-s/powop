import axios from 'axios'
import _ from 'lodash'

const url = process.env.VUE_APP_HARVESTER_URL
const api = axios.create({
  baseURL: url
})

const organisations = function() {
  return api.get('organisation')
}

const organisation = function(identifier) {
  return api.get('organisation/' + identifier)
}

const createOrganisation = function(organisation, credentials) {
  return api.post('organisation', organisation, credentials)
}

const updateOrganisation = function(organisation, credentials) {
  return api.post('organisation/' + organisation.identifier, organisation, credentials)
}

const deleteOrganisation = function(identifier, credentials) {
  return api.delete('organisation/' + identifier, {}, credentials)
}

const createResource = function(resource, credentials) {
  return api.post('resource', resource, credentials)
}

const updateResource = function(resource, credentials) {
  return api.post('resource/' + resource.identifier, resource, credentials)
}

const deleteResource = function(identifier, credentials) {
  return api.delete('resource/' + identifier, {}, credentials)
}

const runResource = function(identifier, credentials) {
  return api.post('resource/' + identifier + '/run', {}, credentials)
}

const runAll = function(credentials) {
  return api.post('job/run', {}, credentials)
}

const reindex = function(credentials) {
  return api.post('job/reindex', {}, credentials)
}

const runs = function() {
  return api.get('job/runs')
}

const running = function() {
  return api.get('job/running')
}

const checkCredentials = function(cred) {
  return api.post('login', {}, cred)
}

const exportConfiguration = function() {
  window.location = url + 'data'
}

const importConfiguration = function(file, credentials) {
  var conf = _.merge({headers: {'Content-Type': 'application/json'}}, credentials)
  return api.post('data', file, conf)
}

export default {
  organisations,
  organisation,
  createOrganisation,
  updateOrganisation,
  deleteOrganisation,
  createResource,
  updateResource,
  deleteResource,
  runResource,
  runAll,
  reindex,
  runs,
  running,
  checkCredentials,
  exportConfiguration,
  importConfiguration
}
