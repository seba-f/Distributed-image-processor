<script setup>
import { ref, onMounted, onUnmounted } from 'vue';
import {
  NConfigProvider,
  darkTheme,
  NCard,
  NButton,
  NUpload,
  NUploadDragger,
  NIcon,
  NSlider,
  NGrid,
  NGridItem,
  NSpin
} from 'naive-ui';
import { FileUploadFilled } from '@vicons/material';
import axios from 'axios';
import {v4 as uuidv4} from 'uuid';

const API_URL='http://localhost:8080/C01/api/upload';
const WEBSOCKET_URL='ws://localhost:8080/C01/ws/notifications'

const JOB_DONE='DONE'
const JOB_PROC='PROCESSING'

const zoomValues = [-5, -4, -3, -2, 1, 2, 3, 4, 5]
const sliderIndex = ref(zoomValues.indexOf(1))
const zoomLabels = Object.fromEntries(zoomValues.map((v, idx) => [idx, v === 1 ? '' : `${v}X`]));

const fileList = ref([]);
const previewUrl = ref(null);
const rawFile = ref(null);
const currentJob=ref(null);
const jobs=ref([]);
const webSocket=ref(null);

onMounted(()=>{
  webSocket.value=new WebSocket(WEBSOCKET_URL);
  //open confirmation
  webSocket.value.onopen = () => console.log('Websocket connected.');

  //notification handling
  webSocket.value.onmessage = (event) => {
    const message= JSON.parse(event.data);
    console.log('Notification received: ', message);

    const job=jobs.value.find(j=>j.jobId===message.jobId);
    if(job){
      job.downloadUrl=message.downloadUrl;
      job.status=JOB_DONE;
    }
  };

  webSocket.value.onclose = () => console.log('Websocket closed.');
})

onUnmounted(()=>{
  if(webSocket.value) webSocket.value.close();
})

function downloadJob(url){
  console.log(`Downloading job: ${url}`);
}

function handleChange({ file: inputFile }) {
  rawFile.value = inputFile.file
  previewUrl.value = URL.createObjectURL(inputFile.file)
}

function handleRemove() {
  previewUrl.value && URL.revokeObjectURL(previewUrl.value)
  previewUrl.value = null
  rawFile.value = null
  fileList.value = []
}

async function handleSubmit() {
  const jobId=uuidv4();
  currentJob.value={
    jobId,
    fileName: rawFile.value.name,
    zoom: zoomValues[sliderIndex.value],
    status: JOB_PROC,
    downloadUrl: null
  }
  jobs.value.push(currentJob.value);
  const submitData = new FormData();
  submitData.append("zoom", zoomValues[sliderIndex.value]);
  submitData.append("image", rawFile.value);
  submitData.append("jobId", jobId);

  for (const pair of submitData.entries()) {
    console.log(pair[0], pair[1]);
  }
  handleRemove();
  try {
    const uploadResponse = await axios.post(API_URL, submitData,
      { headers: { 'Content-Type': 'multipart/form-data' } }
    );
    if(uploadResponse) {
      currentJob.value.status=JOB_DONE;
      currentJob.value.downloadUrl=uploadResponse.data.downloadUrl;
    };
  } catch (e) {
    console.log(e);
  }
}

const themeOverrides = {
  common: {
    bodyColor: '#110B11',
    primaryColor: '#A5D0A8',
    secondaryColor: '#8CADA7',
    cardColor: '#2f7339',
  }
};
</script>

<template>
  <n-config-provider :theme="darkTheme" :theme-overrides="themeOverrides">
    <div class="app-container">
      <n-card size="huge" class="main-card">
        <h1 class="title">IMAGE ZOOMER</h1>

        <!-- Upload Area / Preview -->
        <n-upload v-model:file-list="fileList" accept="image/bmp" :max="1" :default-upload="false"
          :show-file-list="false" @change="handleChange">
          <n-upload-dragger v-if="!previewUrl" class="upload-dragger">
            <n-icon size="48">
              <FileUploadFilled />
            </n-icon>
            <div class="upload-instruction">Drag & drop or click to upload BMP</div>
          </n-upload-dragger>
        </n-upload>

        <div v-if="previewUrl" class="preview">
          <img :src="previewUrl" class="preview-img" />
          <n-button size="small" type="error" class="remove-btn" @click="handleRemove">
            Remove
          </n-button>
        </div>

        <!-- slider -->
        <div class="slider-block">
          <label class="slider-label">Zoom Factor</label>
          <n-slider v-model:value="sliderIndex" :marks="zoomLabels" :tooltip="false" :step="1" :min="0"
            :max="zoomValues.length - 1" />
        </div>

        <!-- Action Buttons -->
        <n-button type="primary" @click="handleSubmit" :disabled="zoomValues[sliderIndex] === 1 || !previewUrl"
              class="submit-btn">Submit</n-button>
      </n-card>
      
      <!-- Sidebar -->
      <n-card size="medium" class="sidebar-card">
        <h2 class="sidebar-title">Processed Images</h2>
        <div v-for="job in jobs" :key="job.jobId" class="job-row">
          <span class="job-name">{{ job.fileName }} ({{ job.zoom }}X)</span>
          <n-spin v-if="job.status === JOB_PROC" size="small" />
          <n-button v-else type="success" size="small" @click="() => downloadJob(job.downloadUrl)">Download</n-button>
        </div>
      </n-card>
    </div>
  </n-config-provider>
</template>

<style scoped>
.app-container {
  display: flex;
  justify-content: center;
  gap: 1rem;
  padding: 2rem;
  box-sizing: border-box;
  align-items: stretch;
}

.main-card {
  width: 38rem;
  max-width: 90vw;
  display: flex;
  flex-direction: column;
  gap: 2rem;
  box-sizing: border-box;
}

.title {
  color: #cef5ce;
  text-align: center;
  margin: 0;
  padding-block: 5%;
}
.sidebar-title {
  text-align: center;
  color: white;
  margin: 0;
}

.upload-dragger {
  min-height: 18vh;
  display: flex;
  flex-direction: column;
  gap: 0.75rem;
  padding-block: 5%;
  margin-block: 5%;
  align-items: center;
  justify-content: center;
}

.upload-instruction {
  color: var(--n-text-color);
}

.preview {
  min-height: 18vh;
  position: relative;
  background: #0f0f0f;
  border-radius: 0.375rem;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
}
.preview-img {
  max-width: 100%;
  max-height: 100%;
  object-fit: contain;
  display: block;
}

.remove-btn {
  position: absolute;
  top: 0.5rem;
  right: 0.5rem;
}

.slider-block {
  display: flex;
  flex-direction: column;
  gap: 0.5rem;
}
.slider-label {
  color: white;
  font-weight: bold;
}

.submit-btn {
  width: 100%;
}

.sidebar-card {
  width: 19rem;
  max-width: 32vw;
  display: flex;
  flex-direction: column;
  gap: 1rem;
  box-sizing: border-box;
  align-self: stretch;
}

.job-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 0.5rem;
}
.job-name {
  padding-block: 2%;
  color: var(--n-text-color);
}

@media (max-width: 50rem) {
  .app-container {
    flex-direction: column;
    align-items: stretch;
  }
  .main-card, .sidebar-card {
    width: 100%;
  }
}
</style>
