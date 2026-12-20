<template>
  <v-dialog v-model="editing" max-width="800px">
    <v-card>
      <v-card-title><h1>{{ resource.newInstance ? 'New' : 'Edit' }} Resource</h1></v-card-title>
      <v-card-text>
        <v-container grid-list-md>
          <v-layout wrap>
            <v-flex xs12>
              <v-text-field label="Title" v-model="resource.title"></v-text-field>
            </v-flex>
            <v-flex xs12>
              <v-text-field label="URL" v-model="resource.uri"></v-text-field>
            </v-flex>
            <v-flex xs12>
              <v-text-field v-model="resource.imagePrefix" label="Image prefix"></v-text-field>
            </v-flex>
            <v-flex xs12>
              <v-radio-group v-model="resource.taxonMode" row class="pt-0">
                <v-radio label="Content only" value="NONE"></v-radio>
                <v-radio label="Import names" value="NAMES"></v-radio>
                <v-radio label="Import taxonomy" value="TAXONOMY"></v-radio>
              </v-radio-group>
            </v-flex>
            <v-flex xs12>
              <v-autocomplete label="Skipped content" chips deletable-chips multiple :items="contentTypes" v-model="resource.skippedContentTypes">
              </v-autocomplete>
            </v-flex>
            <v-flex>
              <v-btn color="success" @click="update()">Save <v-icon right dark>save</v-icon></v-btn>
              <v-btn color="warning" @click="editing = false">Cancel <v-icon right dark>cancel</v-icon></v-btn>
            </v-flex>
          </v-layout>
        </v-container>
      </v-card-text>
    </v-card>
  </v-dialog>
</template>

<script>
import _ from 'lodash'
export default {
  name: 'ResourceForm',
  data () {
    return {
      editing: false,
      resource: {
        newInstance: true,
        taxonMode: 'NONE',
        skippedContentTypes: []
      },

      contentTypes: [
        'Concept',
        'Description',
        'Distribution',
        'Identification',
        'Identifier',
        'Image',
        'MeasurementOrFact',
        'Reference',
        'TypeAndSpecimen',
        'VernacularName'
      ]
    }
  },

  methods: {
    update () {
      var action = this.resource.newInstance ? 'createResource' : 'updateResource'
      this.$store.dispatch(action, _.omit(this.resource, ['newInstance']))
        .then(this.editing = false)
    },

    show (resource) {
      this.resource = _.cloneDeep(resource)
      if (!this.resource.taxonMode) this.resource.taxonMode = 'NONE'
      if (!this.resource.skippedContentTypes) this.$set(this.resource, 'skippedContentTypes', [])
      this.editing = true
    },
  },

  watch: {
    'resource.title': function(title) {
      if (title && this.resource.newInstance) {
        this.$set(this.resource, 'identifier', title.replace(/\W+/g, '-'))
      }
    }
  }
}
</script>
