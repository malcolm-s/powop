import Vue from 'vue'
import Vuex from 'vuex'
import _ from 'lodash'
import api from './lib/Api'

Vue.use(Vuex)

function errorStatus(error) {
  return error && error.response ? error.response.status : undefined
}

export default new Vuex.Store({
  state: {
    organisations: [],
    runs: [],
    running: false,
    messages: [],
    credentials: {}
  },

  mutations: {
    initialize (state, initial) {
      state.organisations = initial
    },

    createOrganisation (state, organisation) {
      state.organisations.push(organisation)
    },

    updateOrganisation (state, organisation) {
      var index = _.findIndex(state.organisations, {'identifier': organisation.identifier})
      if (index > -1) {
        state.organisations.splice(index, 1, organisation)
      }
    },

    deleteOrganisation (state, organisation) {
      var index = _.findIndex(state.organisations, {'identifier': organisation.identifier})
      if (index > -1) {
        state.organisations.splice(index, 1)
      }
    },

    createResource (state, resource) {
      var organisation = this.getters.organisation(resource.organisation)
      if (organisation) {
       organisation.resources.push(resource)
      }
    },

    updateResource (state, resource) {
      var organisation = this.getters.organisation(resource.organisation)
      if (!organisation) return
      var index = _.findIndex(organisation.resources, {'identifier': resource.identifier})
      if (index > -1) {
        organisation.resources.splice(index, 1, resource)
      }
    },

    deleteResource (state, resource) {
      var organisation = this.getters.organisation(resource.organisation)
      if (!organisation) return
      var index = _.findIndex(organisation.resources, {'identifier': resource.identifier})
      if (index > -1) {
        organisation.resources.splice(index, 1)
      }
    },

    loadRuns (state, runs) {
      state.runs = runs
    },

    setRunning (state, running) {
      state.running = running
    },

    addMessage (state, message) {
      state.messages.push(_.merge(message, {
        visible: true,
        timeout: 5000,
        top: true
      }))
    },

    successMessage (state, message) {
      state.messages.push({
        visible: true,
        timeout: 5000,
        top: true,
        text: message,
        color: 'success'
      })
    },

    errorMessage (state, message) {
      state.messages.push({
        visible: true,
        timeout: 5000,
        top: true,
        text: message,
        color: 'error'
      })
    },

    setCredentials (state, credentials) {
      state.credentials = credentials
    }
  },

  actions: {
    initialize (context) {
      return api.organisations()
        .then(function(result) {
          context.commit('initialize', result.data)
          return result
        })
    },

    getOrganisation (context, identifier) {
      return api.organisation(identifier)
        .then(function(result) {
          context.commit('updateOrganisation', result.data)
          return result
        })
    },

    createOrganisation (context, organisation) {
      return api.createOrganisation(organisation, context.state.credentials)
        .then(function(result) {
          context.commit('createOrganisation', result.data)
          context.commit('successMessage', 'Created ' + organisation.title)
          return result
        })
        .catch(function(error) {
          if(errorStatus(error) === 401) {
            context.commit('errorMessage', 'Unauthorised. Please check your username and password.')
          } else {
            context.commit('errorMessage', 'Error creating ' + organisation.title + '. ' + error.message)
            throw error
          }
        })
    },

    updateOrganisation (context, organisation) {
      return api.updateOrganisation(organisation, context.state.credentials)
        .then(function(result) {
          context.commit('updateOrganisation', result.data)
          context.commit('successMessage', 'Updated ' + organisation.title)
          return result
        })
        .catch(function(error) {
          if(errorStatus(error) === 401) {
            context.commit('errorMessage', 'Unauthorised. Please check your username and password.')
          } else {
            context.commit('errorMessage', 'Error updating ' + organisation.title + '. ' + error.message)
            throw error
          }
        })
    },

    deleteOrganisation (context, organisation) {
      return api.deleteOrganisation(organisation.identifier, context.state.credentials)
        .then(function(result) {
          context.commit('deleteOrganisation', organisation)
          context.commit('successMessage', 'Deleted ' + organisation.title)
          return result
        })
        .catch(function(error) {
          if(errorStatus(error) === 401) {
            context.commit('errorMessage', 'Unauthorised. Please check your username and password.')
          } else {
            context.commit('errorMessage', 'Error deleting ' + organisation.title + '. ' + error.message)
          }
        })
    },

    createResource (context, resource) {
      return api.createResource(resource, context.state.credentials)
        .then(function(result) {
          context.commit('createResource', result.data)
          context.commit('successMessage', 'Created ' + resource.title)
          return result
        })
        .catch(function(error) {
          if(errorStatus(error) === 401) {
            context.commit('errorMessage', 'Unauthorised. Please check your username and password.')
          } else {
            context.commit('errorMessage', 'Error creating ' + resource.title + '. ' + error.message)
            throw error
          }
        })
    },

    updateResource (context, resource) {
      return api.updateResource(resource, context.state.credentials)
        .then(function(result) {
          context.commit('updateResource', result.data)
          context.commit('successMessage', 'Updated ' + resource.title)
          return result
        })
        .catch(function(error) {
          if(errorStatus(error) === 401) {
            context.commit('errorMessage', 'Unauthorised. Please check your username and password.')
          } else {
            context.commit('errorMessage', 'Error updating ' + resource.title + '. ' + error.message)
            throw error
          }
        })
    },

    deleteResource (context, resource) {
      return api.deleteResource(resource.identifier, context.state.credentials)
        .then(function(result) {
          context.commit('deleteResource', resource)
          context.commit('successMessage', 'Deleted ' + resource.title)
          return result
        })
        .catch(function(error) {
          if(errorStatus(error) === 401) {
            context.commit('errorMessage', 'Unauthorised. Please check your username and password.')
          } else {
            context.commit('errorMessage', 'Error deleting ' + resource.title + '. ' + error.message)
            throw error
          }
        })
    },

    loadRuns (context) {
      return Promise.all([api.runs(), api.running()])
        .then(function(results) {
          context.commit('loadRuns', results[0].data)
          context.commit('setRunning', results[1].data)
          return results
        })
    },

    runResource (context, resource) {
      return api.runResource(resource.identifier, context.state.credentials)
        .then(function() {
          context.commit('successMessage', 'Started harvesting ' + resource.title)
          return context.dispatch('loadRuns')
        })
        .catch(function(error) {
          if(errorStatus(error) === 401) {
            context.commit('errorMessage', 'Unauthorised. Please check your username and password.')
          } else if(errorStatus(error) === 409) {
            context.commit('errorMessage', 'A harvest is already running.')
          } else {
            context.commit('errorMessage', 'Error running ' + resource.title + '. ' + error.message)
          }
        })
    },

    runAll (context) {
      return api.runAll(context.state.credentials)
        .then(function() {
          context.commit('successMessage', 'Started harvesting all resources')
          return context.dispatch('loadRuns')
        })
        .catch(function(error) {
          if(errorStatus(error) === 401) {
            context.commit('errorMessage', 'Unauthorised. Please check your username and password.')
          } else if(errorStatus(error) === 409) {
            context.commit('errorMessage', 'A harvest is already running.')
          } else {
            context.commit('errorMessage', 'Error starting harvest. ' + error.message)
          }
        })
    },

    reindex (context) {
      return api.reindex(context.state.credentials)
        .then(function() {
          context.commit('successMessage', 'Started reindexing taxa')
          return context.dispatch('loadRuns')
        })
        .catch(function(error) {
          if(errorStatus(error) === 401) {
            context.commit('errorMessage', 'Unauthorised. Please check your username and password.')
          } else if(errorStatus(error) === 409) {
            context.commit('errorMessage', 'A harvest is already running.')
          } else {
            context.commit('errorMessage', 'Error starting reindex. ' + error.message)
          }
        })
    },

    setCredentials (context, cred) {
      return api.checkCredentials(cred)
      .then(function() {
        context.commit('setCredentials', cred)
        context.commit('successMessage', 'Login Successful')
      })
      .catch(function(error) {
        if(errorStatus(error) === 401) {
          context.commit('errorMessage', 'Login unsuccessful. Please check your username and password.')
        } else {
          context.commit('errorMessage', 'Something went wrong with your login attempt. Please try again, or contact powop_support@kew.org if this error persists')
        }
      })
    },

    unsetCredentials(context) {
      context.commit('setCredentials', {})
      context.commit('successMessage', 'You are now logged out')
    },

    importConfiguration(context, file) {
      return api.importConfiguration(file, context.state.credentials)
      .then(function(result) {
        if(result.data.error) {
          context.commit('errorMessage', result.data.error)
        } else {
          context.commit('initialize', result.data.organisations)
        }
      })
      .catch(function(error) {
        if(errorStatus(error) === 401) {
          context.commit('errorMessage', 'Login unsuccessful. Please check your username and password.')
        } else {
          context.commit('errorMessage', 'Error loading configuration: ' + error)
        }
      })
    }
  },

  getters: {
    organisation: (state) => (identifier) => {
      return _.find(state.organisations, org => org.identifier === identifier)
    },

    isRunning: (state) => state.running,

    visibleMessages: (state) => {
      return _.filter(state.messages, 'visible')
    },

    isAuthenticated: (state) => {
      return !_.isEmpty(state.credentials)
    }
  }
})
