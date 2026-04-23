<script setup lang="ts">
// Home page
</script>

<template>
  <div class="home-container">
    <div class="hero-section">
      <h1 class="hero-title">随时随地掌握新技能</h1>
      <p class="hero-subtitle">
        网络培训平台提供数千门由一线专家讲授的课程，涵盖全科医学、公共卫生、<br/>
        护理技能等多个领域，助你实现职业目标。
      </p>
    </div>
  </div>
</template>

<style scoped>
.home-container {
  height: calc(100vh - 60px);
  background: linear-gradient(180deg, #e0f7fa 0%, #ffffff 100%);
  display: flex;
  justify-content: center;
  align-items: flex-start;
  padding-top: 15vh;
}

.hero-section {
  text-align: center;
  max-width: 900px;
}

.hero-title {
  font-size: 48px;
  color: #111827;
  font-weight: 500;
  margin-bottom: 40px;
  letter-spacing: 2px;
}

.hero-subtitle {
  font-size: 20px;
  color: #1f2937;
  line-height: 1.8;
  font-weight: 400;
}
</style>
