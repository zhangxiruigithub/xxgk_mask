<template>
  <div>
    <svg-icon icon-class="github" @click="goto" />
  </div>
</template>

<script>
export default {
  name: 'RuoYiGit',
  data() {
    return {
      url: 'https://<代码仓库地址>'
    }
  },
  methods: {
    goto() {
      window.open(this.url)
    }
  }
}
</script>