<template>
  <div class="about-page">
    <section class="content-section">
      <div class="container narrow">
        <a-typography-title :level="1" class="page-title">{{ t('about.title') }}</a-typography-title>
        <a-typography-paragraph class="lead">{{ t('about.lead') }}</a-typography-paragraph>
        <a-typography-paragraph>{{ t('about.intro') }}</a-typography-paragraph>
        <a-typography-title :level="4" class="contact-title">{{ t('about.contact') }}</a-typography-title>
        <a-typography-paragraph>{{ t('about.address') }}</a-typography-paragraph>
        <a-typography-paragraph>{{ t('about.phone') }}</a-typography-paragraph>
        <a-typography-paragraph>{{ t('about.email') }}</a-typography-paragraph>
      </div>
    </section>
  </div>
</template>

<script setup>
import { useI18n } from 'vue-i18n'
const { t } = useI18n()
</script>

<style scoped>
.content-section { padding: 2rem 0; min-height: 50vh; }
.narrow { max-width: 720px; margin: 0 auto; }
.page-title { color: var(--ant-color-primary) !important; margin-bottom: 1rem !important; }
.lead { font-size: 1.1rem; margin-bottom: 1.5rem !important; }
.contact-title { color: var(--ant-color-primary) !important; margin-top: 1.5rem !important; margin-bottom: 0.5rem !important; }
</style>
