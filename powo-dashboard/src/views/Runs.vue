<template>
  <v-container>
    <v-card>
      <v-card-title>
        <h2>Runs</h2>
        <v-spacer/>
        <v-btn color="primary" :disabled="!isAuthenticated || isRunning" @click="runAll()">
          <v-icon left>play_arrow</v-icon>Harvest all
        </v-btn>
        <v-btn color="secondary" :disabled="!isAuthenticated || isRunning" @click="reindex()">
          <v-icon left>refresh</v-icon>Reindex taxa
        </v-btn>
        <v-btn icon @click="loadRuns()">
          <v-icon>refresh</v-icon>
        </v-btn>
      </v-card-title>
      <v-data-table
        :headers="headers"
        :items="runs"
        :rows-per-page-items="[25, 50, {text: 'All', value: -1}]"
        disable-initial-sort>
        <template slot="items" slot-scope="props">
          <tr :class="rowColor(props.item)">
            <td class="py-3">{{ props.item.job }}</td>
            <td class="py-3">{{ props.item.resource || '' }}</td>
            <td class="py-3">{{ props.item.status }}</td>
            <td class="py-3">{{ formatDate(props.item.startTime) }}</td>
            <td class="py-3">{{ formatDuration(props.item.duration) }}</td>
            <td class="py-3">{{ props.item.exitCode }}</td>
          </tr>
        </template>
        <v-alert slot="no-results" :value="true" color="info" icon="info">
          No runs yet
        </v-alert>
      </v-data-table>
    </v-card>
  </v-container>
</template>

<script>
import { mapGetters } from 'vuex'
export default {
  name: 'Runs',

  beforeRouteEnter (to, from, next) {
    next(vm => vm.loadRuns())
  },

  data () {
    return {
      poller: null,
      interval: 5000,
      headers: [
        { text: 'Job', value: 'job' },
        { text: 'Resource', value: 'resource' },
        { text: 'Status', value: 'status' },
        { text: 'Started', value: 'startTime' },
        { text: 'Duration', value: 'duration', sortable: false },
        { text: 'Exit code', value: 'exitCode' }
      ]
    }
  },

  mounted () {
    this.poller = setInterval(() => this.loadRuns(), this.interval)
  },

  destroyed () {
    clearInterval(this.poller)
  },

  computed: {
    runs () {
      return this.$store.state.runs
    },
    ...mapGetters(['isAuthenticated', 'isRunning'])
  },

  methods: {
    loadRuns () {
      return this.$store.dispatch('loadRuns')
    },

    runAll () {
      this.$store.dispatch('runAll')
    },

    reindex () {
      this.$store.dispatch('reindex')
    },

    formatDate (date) {
      return date ? new Date(date).toLocaleString() : ''
    },

    formatDuration (duration) {
      if (!duration) return ''
      var date = new Date(duration)
      if (isNaN(date.getTime())) return ''
      return date.toISOString().substr(11, 8)
    },

    rowColor (run) {
      if (run.status === 'FAILED' || run.exitCode === 'FAILED') return 'red--text'
      if (run.status === 'COMPLETED') return 'teal--text darken-4'
      return 'green--text'
    }
  }
}
</script>
